package io.github.teamcreating.mtrmap.navigation.client.overlay;

import io.github.teamcreating.mtrmap.api.MtrMapApi.*;
import io.github.teamcreating.mtrmap.navigation.client.OverlayBridge.WorldPoint;
import io.github.teamcreating.mtrmap.navigation.client.overlay.OverlayApiAdapter.LegSpec;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Client-thread cache for one Overlay catalog revision. Both views use the same verified sections. */
final class OverlayRouteResolver {
    private static final int MAX_TRACK_QUERY = 4096;
    private static final int MAX_CACHED_ROUTES = 8;
    private static final int MAX_CACHED_SECTIONS = 128;
    private static final int RETRY_TICKS = 20;
    private static final int MAX_RETRY_TICKS = 160;
    private static final int MAX_RESOLVE_RETRIES = 5;
    private static final int MAX_TRACK_RETRIES = 5;
    private static final int RESOLUTION_TIMEOUT_TICKS = 160;

    record LegGeometry(List<SelectedSpan> spans, List<WorldPoint> curve) {
        static final LegGeometry MISSING = new LegGeometry(List.of(), List.of());
    }

    record Geometry(List<LegGeometry> legs, boolean waiting, List<List<WorldPoint>> curves) {
        Geometry(List<LegGeometry> legs, boolean waiting) {
            this(List.copyOf(legs), waiting, legs.stream().map(LegGeometry::curve).toList());
        }
    }

    private record Candidate(String id, List<RailSpan> rails) {}

    private final Client client;
    private final Catalog catalog;
    private final Map<String, Route> routes = new HashMap<>();
    private final LinkedHashMap<List<LegSpec>, RouteGeometry> cache = new LinkedHashMap<>(16, .75f, true);
    private final LinkedHashMap<LegSpec, Section> sectionCache = new LinkedHashMap<>(32, .75f, true);

    OverlayRouteResolver(Client client, Catalog catalog) {
        this.client = client;
        this.catalog = catalog;
        catalog.routes().forEach(route -> routes.put(route.id(), route));
    }

    Geometry geometry(List<LegSpec> legs, long tick) {
        var request = cache.get(legs);
        if (request == null) {
            request = new RouteGeometry(legs);
            cache.put(List.copyOf(legs), request);
            if (cache.size() > MAX_CACHED_ROUTES) cache.pollFirstEntry();
        }
        return request.update(tick);
    }

    private Section section(LegSpec leg) {
        var section = sectionCache.computeIfAbsent(leg, key -> new Section(findSection(key)));
        if (sectionCache.size() > MAX_CACHED_SECTIONS) sectionCache.pollFirstEntry();
        return section;
    }

    private final class RouteGeometry {
        private final List<Section> sections;
        private Geometry geometry;

        RouteGeometry(List<LegSpec> legs) {
            sections = legs.stream().map(OverlayRouteResolver.this::section).toList();
        }

        Geometry update(long tick) {
            if (geometry != null && !geometry.waiting()) return geometry;
            var missing = new LinkedHashSet<String>();
            for (var section : sections) {
                section.updateResolution(tick);
                if (section.needsTracks(tick)) section.collectMissingTracks(missing);
            }
            if (!missing.isEmpty()) {
                var tracks = fetchTracks(missing);
                for (var section : sections) {
                    if (section.needsTracks(tick)) section.installTracks(tracks, tick);
                }
            }

            var legs = new ArrayList<LegGeometry>(sections.size());
            boolean waiting = false;
            for (var section : sections) {
                legs.add(section.geometry == null ? LegGeometry.MISSING : section.geometry);
                waiting |= section.geometry == null;
            }
            if (geometry == null || geometry.waiting() != waiting || !geometry.legs().equals(legs)) {
                geometry = new Geometry(legs, waiting);
            }
            return geometry;
        }
    }

    private final class Section {
        private final RouteSection request;
        private CompletableFuture<Resolution> pending;
        private List<SelectedSpan> spans;
        private Map<String, Track> tracks;
        private LegGeometry geometry;
        private long retryAt;
        private long expiresAt;
        private int resolveRetries;
        private int trackRetries;

        Section(RouteSection request) {
            this.request = request;
            if (request == null) geometry = LegGeometry.MISSING;
        }

        void updateResolution(long tick) {
            if (geometry != null || spans != null) return;
            if (pending == null) {
                if (tick < retryAt) return;
                pending = client.resolve(catalog.world(), catalog.revision(), List.of(request)).toCompletableFuture();
                expiresAt = tick + RESOLUTION_TIMEOUT_TICKS;
            }
            if (!pending.isDone() && tick < expiresAt) return;
            Resolution result = completedResolution();
            pending = null;
            if (result == null || result.catalogRevision() != catalog.revision()
                    || result.status() == Status.STALE || result.status() == Status.LOADING || result.status() == Status.ERROR) {
                if (++resolveRetries > MAX_RESOLVE_RETRIES) {
                    geometry = LegGeometry.MISSING;
                } else {
                    retryAt = tick + retryDelay(resolveRetries);
                }
            } else if (result.status() == Status.READY && !result.spans().isEmpty()) {
                spans = result.spans();
                tracks = new HashMap<>();
                retryAt = 0;
            } else {
                geometry = LegGeometry.MISSING;
            }
        }

        private Resolution completedResolution() {
            return pending.isCompletedExceptionally() || pending.isCancelled() ? null : pending.getNow(null);
        }

        boolean needsTracks(long tick) {
            return geometry == null && spans != null && tick >= retryAt;
        }

        void collectMissingTracks(Set<String> missing) {
            for (var span : spans) {
                String railId = span.rail().railId();
                if (!tracks.containsKey(railId)) missing.add(railId);
            }
        }

        void installTracks(Map<String, Track> available, long tick) {
            boolean complete = true;
            int before = tracks.size();
            for (var span : spans) {
                String railId = span.rail().railId();
                // Keep only this section's tracks while waiting for its remaining geometry.
                var track = available.get(railId);
                if (track != null) tracks.put(railId, track);
                complete &= tracks.containsKey(railId);
            }
            if (complete) {
                geometry = new LegGeometry(spans, stitchCurve(spans, tracks));
                tracks = null;
            } else {
                if (tracks.size() > before) trackRetries = 0;
                if (++trackRetries > MAX_TRACK_RETRIES) {
                    geometry = LegGeometry.MISSING;
                    tracks = null;
                } else {
                    retryAt = tick + retryDelay(trackRetries);
                }
            }
        }

        private static int retryDelay(int attempt) {
            return Math.min(MAX_RETRY_TICKS, RETRY_TICKS << Math.min(Math.max(0, attempt - 1), 3));
        }
    }

    private Map<String, Track> fetchTracks(Set<String> missing) {
        var available = new HashMap<String, Track>();
        var batch = new LinkedHashSet<String>();
        for (String id : missing) {
            batch.add(id);
            if (batch.size() == MAX_TRACK_QUERY) {
                fetchBatch(batch, available);
                batch = new LinkedHashSet<>();
            }
        }
        if (!batch.isEmpty()) fetchBatch(batch, available);
        return available;
    }

    private void fetchBatch(Set<String> ids, Map<String, Track> available) {
        for (var track : client.tracks(catalog.world(), ids)) {
            if (ids.contains(track.id()) && Double.isFinite(track.nativeLength()) && track.nativeLength() > 0) {
                available.put(track.id(), track);
            }
        }
    }

    private RouteSection findSection(LegSpec leg) {
        Route route = routes.get(leg.routeId());
        if (!verifiedEndpoints(route, leg)) return null;
        Candidate selected = null;
        for (var variant : route.paths()) {
            var rails = railsInRange(variant, leg.fromStopIndex(), leg.toStopIndex());
            if (rails.isEmpty()) continue;
            if (selected != null && !selected.rails().equals(rails)) return null;
            if (selected == null) selected = new Candidate(variant.id(), rails);
        }
        return selected == null ? null : new RouteSection(
                route.id(), leg.fromStopIndex(), leg.toStopIndex(), Optional.of(selected.id()));
    }

    private static boolean verifiedEndpoints(Route route, LegSpec leg) {
        if (route == null || leg.fromStopIndex() < 0 || leg.fromStopIndex() >= leg.toStopIndex()
                || leg.toStopIndex() >= route.stops().size()) return false;
        Stop from = route.stops().get(leg.fromStopIndex());
        Stop to = route.stops().get(leg.toStopIndex());
        return from.ordinal() == leg.fromStopIndex() && to.ordinal() == leg.toStopIndex()
                && matchesStop(from, leg.fromStationId(), leg.fromPlatformId())
                && matchesStop(to, leg.toStationId(), leg.toPlatformId());
    }

    private static boolean matchesStop(Stop stop, String stationId, String platformId) {
        if (stop.platformId() == null || stop.platformId().isBlank()) return false;
        if (stationId != null && !stationId.isBlank() && !stationId.equals(stop.stationId())) return false;
        if (platformId != null && !platformId.isBlank() && !platformId.startsWith("map:")) {
            return platformId.equals(stop.platformId());
        }
        return stationId != null && !stationId.isBlank();
    }

    private static List<RailSpan> railsInRange(PathVariant variant, int from, int to) {
        var rails = new ArrayList<RailSpan>();
        int expected = from;
        for (var leg : variant.legs()) {
            if (leg.fromStop() < from || leg.fromStop() >= to) continue;
            if (leg.fromStop() != expected || leg.toStop() != expected + 1 || leg.rails().isEmpty()) return List.of();
            rails.addAll(leg.rails());
            expected++;
        }
        return expected == to ? rails : List.of();
    }

    private static List<WorldPoint> stitchCurve(List<SelectedSpan> spans, Map<String, Track> tracks) {
        var points = new ArrayList<WorldPoint>();
        for (var span : spans) {
            Track track = tracks.get(span.rail().railId());
            var slice = sliceTrack(track.points(), span.rail().from(), span.rail().to());
            if (slice.size() < 2) return List.of();
            if (!points.isEmpty() && distance(points.getLast(), slice.getFirst()) > 1.0) return List.of();
            for (var point : slice) {
                if (points.isEmpty() || distance(points.getLast(), point) > 0.01) points.add(point);
            }
        }
        return List.copyOf(points);
    }

    private static double distance(WorldPoint a, WorldPoint b) {
        return Math.hypot(a.x() - b.x(), a.z() - b.z());
    }

    private static List<WorldPoint> sliceTrack(List<Point> points, double from, double to) {
        int size = points.size();
        if (size < 2 || !Double.isFinite(from) || !Double.isFinite(to)) return List.of();
        double clampedFrom = Math.clamp(from, 0.0, 1.0);
        double clampedTo = Math.clamp(to, 0.0, 1.0);
        double[] distances = new double[size];
        for (int i = 1; i < size; i++) {
            Point a = points.get(i - 1), b = points.get(i);
            double dy = Double.isFinite(a.y()) && Double.isFinite(b.y()) ? b.y() - a.y() : 0;
            distances[i] = distances[i - 1] + Math.hypot(Math.hypot(b.x() - a.x(), b.z() - a.z()), dy);
        }
        double total = distances[size - 1];
        if (!Double.isFinite(total) || total <= 0) return List.of();
        double start = Math.min(clampedFrom, clampedTo) * total;
        double end = Math.max(clampedFrom, clampedTo) * total;
        var slice = new ArrayList<WorldPoint>();
        slice.add(sample(points, distances, start));
        for (int i = 1; i < size - 1; i++) {
            if (distances[i] > start && distances[i] < end) {
                Point point = points.get(i);
                slice.add(new WorldPoint(point.x(), point.z()));
            }
        }
        slice.add(sample(points, distances, end));
        if (clampedFrom > clampedTo) Collections.reverse(slice);
        return slice;
    }

    private static WorldPoint sample(List<Point> points, double[] distances, double at) {
        for (int i = 1; i < points.size(); i++) {
            double length = distances[i] - distances[i - 1];
            if (at > distances[i] || length <= 0) continue;
            double fraction = (at - distances[i - 1]) / length;
            Point a = points.get(i - 1), b = points.get(i);
            return new WorldPoint(a.x() + fraction * (b.x() - a.x()), a.z() + fraction * (b.z() - a.z()));
        }
        Point last = points.getLast();
        return new WorldPoint(last.x(), last.z());
    }
}