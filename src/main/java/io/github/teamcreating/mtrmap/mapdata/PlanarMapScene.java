package io.github.teamcreating.mtrmap.mapdata;

import java.util.ArrayList;
import java.util.AbstractList;
import java.util.List;
import java.util.Map;
import java.util.RandomAccess;

/** Pure X/Z map layers: railway backing, route colours/details, then cars. */
public final class PlanarMapScene {
    public record Quad(double x1, double z1, double x2, double z2,
            double x3, double z3, double x4, double z4, int color, int alpha, MapCar car, boolean feather) {
        public Quad(double x1, double z1, double x2, double z2, double x3, double z3, double x4, double z4,
                int color, int alpha, MapCar car) {
            this(x1, z1, x2, z2, x3, z3, x4, z4, color, alpha, car, false);
        }

        public int vertexAlpha(int vertex) { return feather && vertex < 2 ? 0 : alpha; }
        public boolean contains(double x, double z) {
            final double a = cross(x1, z1, x2, z2, x, z);
            final double b = cross(x2, z2, x3, z3, x, z);
            final double c = cross(x3, z3, x4, z4, x, z);
            final double d = cross(x4, z4, x1, z1, x, z);
            return !((a > 1.0E-8 || b > 1.0E-8 || c > 1.0E-8 || d > 1.0E-8)
                    && (a < -1.0E-8 || b < -1.0E-8 || c < -1.0E-8 || d < -1.0E-8));
        }

        private static double cross(double ax, double az, double bx, double bz, double x, double z) {
            return (bx - ax) * (z - az) - (bz - az) * (x - ax);
        }
    }

    private final List<Quad> staticQuads;
    private final List<Quad> carQuads = new ArrayList<>();
    private final List<Quad> carTargets = new ArrayList<>();
    private final List<Quad> quads;

    private PlanarMapScene(List<Quad> staticQuads) {
        this.staticQuads = staticQuads;
        this.quads = new Layers(staticQuads, carQuads);
    }

    public List<Quad> quads() {
        return quads;
    }

    /** Immutable geometry shared across frames; no copying into the dynamic scene. */
    public List<Quad> staticQuads() {
        return staticQuads;
    }

    public int carQuadCount() {
        return carQuads.size();
    }

    private static final class Layers extends AbstractList<Quad> implements RandomAccess {
        private final List<Quad> first;
        private final List<Quad> second;

        private Layers(List<Quad> first, List<Quad> second) {
            this.first = first;
            this.second = second;
        }

        @Override
        public Quad get(int index) {
            return index < first.size() ? first.get(index) : second.get(index - first.size());
        }

        @Override
        public int size() {
            return first.size() + second.size();
        }
    }

    /** Only visible car bodies participate, in reverse paint order. */
    public MapCar pick(double x, double z) {
        for (int i = carTargets.size() - 1; i >= 0; i--) {
            final Quad quad = carTargets.get(i);
            if (quad.contains(x, z)) return quad.car;
        }
        return null;
    }

    public static PlanarMapScene build(List<MapTrack> tracks,
            Map<String, List<TrackRoutePalette.Entry>> palette,
            Map<String, TrackPatternLayout.Placement> patterns, List<MapCar> cars,
            boolean showTracks, boolean showRoutes, double scale,
            double minX, double minZ, double maxX, double maxZ) {
        return withCars(buildStatic(tracks, palette, patterns, showTracks, showRoutes,
                scale, minX, minZ, maxX, maxZ), cars, scale, minX, minZ, maxX, maxZ);
    }

    public static List<Quad> buildStatic(List<MapTrack> tracks,
            Map<String, List<TrackRoutePalette.Entry>> palette,
            Map<String, TrackPatternLayout.Placement> patterns, boolean showTracks, boolean showRoutes,
            double scale, double minX, double minZ, double maxX, double maxZ) {
        return buildStatic(tracks, palette, patterns, showTracks, showRoutes, scale, minX, minZ, maxX, maxZ,
                PlanarMapCache.Style.DEFAULT, track -> track.forScale(scale));
    }

    static List<Quad> buildStatic(List<MapTrack> tracks,
            Map<String, List<TrackRoutePalette.Entry>> palette,
            Map<String, TrackPatternLayout.Placement> patterns, boolean showTracks, boolean showRoutes,
            double scale, double minX, double minZ, double maxX, double maxZ,
            PlanarMapCache.Style style, java.util.function.UnaryOperator<MapTrack> tessellator) {
        boolean ink = style.paper();
        if (!Double.isFinite(scale) || scale <= 0) return List.of();
        final List<Quad> result = new ArrayList<>();
        // Native curves are tessellated only on static-cache rebuilds, after coarse
        // culling, using the current zoom. Poses never trigger curve evaluation.
        final double margin = 32 / scale + 16;
        final List<MapTrack> visible = tracks.stream()
                .filter(t -> t.intersects(minX - margin, minZ - margin, maxX + margin, maxZ + margin))
                .map(tessellator).toList();
        final Map<String, RouteRibbonProfile> profiles = showRoutes
                ? RouteRibbonProfile.build(tracks, palette, patterns, scale, showTracks) : Map.of();
        final RouteRibbonGeometry.QuadSink backing = new RouteRibbonGeometry.QuadSink() {
            @Override public void quad(double a, double b, double c, double d, double e, double f, double g, double h,
                    int color, int alpha) {
                addTo(result, a, b, c, d, e, f, g, h, ink ? AtlasInk.INK : color, alpha, null);
            }
            @Override public void feather(double a, double b, double c, double d, double e, double f, double g, double h,
                    int color, int alpha) {
                final Quad q = addTo(result, a, b, c, d, e, f, g, h, ink ? AtlasInk.INK : color, alpha, null);
                if (q != null) result.set(result.size() - 1, new Quad(a, b, c, d, e, f, g, h, ink ? AtlasInk.INK : color, alpha, null, true));
            }
        };
        // Finish every backing before drawing any route, including at crossings.
        for (MapTrack track : visible) {
            final List<TrackRoutePalette.Entry> bands = palette.getOrDefault(track.id, List.of());
            final double routeWidth = showRoutes ? RouteRibbonGeometry.halfWidth(bands, scale) : 0;
            if (showTracks || routeWidth > 0) {
                double width = RailRenderStyle.backingWidth(routeWidth, scale, showTracks);
                if (ink) {
                    width = Math.max(width, routeWidth + .45 / scale);
                    var placement = patterns.getOrDefault(track.id, TrackPatternLayout.Placement.DEFAULT);
                    RouteRibbonGeometry.drawStrip(track, placement, width + .65 / scale, scale, minX, minZ, maxX, maxZ,
                            (a, b, c, d, e, f, g, h, color, alpha) ->
                                    addTo(result, a, b, c, d, e, f, g, h, AtlasInk.PAPER, alpha, null));
                    if (showTracks && style == PlanarMapCache.Style.ANTIQUE) AtlasInk.sleepers(result, track, placement, width, scale, minX, minZ, maxX, maxZ);
                }
                RouteRibbonGeometry.drawStrip(track, patterns.getOrDefault(track.id, TrackPatternLayout.Placement.DEFAULT),
                        showRoutes ? profiles.get(track.id) : null, width, scale, minX, minZ, maxX, maxZ,
                        backing);
            }
        }
        if (showRoutes) {
            final List<Quad> details = new ArrayList<>();
            for (MapTrack track : visible) {
                RouteRibbonGeometry.drawLayered(track, palette.getOrDefault(track.id, List.of()),
                        patterns.getOrDefault(track.id, TrackPatternLayout.Placement.DEFAULT), profiles.get(track.id), scale,
                        minX, minZ, maxX, maxZ,
                        (a, b, c, d, e, f, g, h, color, alpha) ->
                                addTo(result, a, b, c, d, e, f, g, h, ink ? AtlasInk.pigment(color) : color, alpha, null),
                        (a, b, c, d, e, f, g, h, color, alpha) ->
                                addTo(details, a, b, c, d, e, f, g, h, ink ? AtlasInk.PAPER : color, alpha, null));
            }
            result.addAll(details);
        }
        return List.copyOf(result);
    }

    /** The supplied static geometry is an immutable buildStatic result. */
    public static PlanarMapScene withCars(List<Quad> staticQuads, List<MapCar> cars, double scale,
            double minX, double minZ, double maxX, double maxZ) {
        return withCars(staticQuads, cars, scale, minX, minZ, maxX, maxZ, PlanarMapCache.Style.DEFAULT);
    }

    static PlanarMapScene withCars(List<Quad> staticQuads, List<MapCar> cars, double scale,
            double minX, double minZ, double maxX, double maxZ, PlanarMapCache.Style style) {
        final PlanarMapScene scene = new PlanarMapScene(staticQuads);
        if (!Double.isFinite(scale) || scale <= 0) return scene;
        final double margin = TrainCarGeometry.MIN_HALF_WIDTH_BLOCKS;
        for (MapCar car : cars) {
            if (!car.valid() || !car.intersects(minX - margin, minZ - margin, maxX + margin, maxZ + margin)) continue;
            final Quad target = TrainCarGeometry.draw(car, scene.carQuads::add, style, scale);
            if (target != null) scene.carTargets.add(target);
        }
        return scene;
    }

    private static Quad addTo(List<Quad> target, double a, double b, double c, double d,
            double e, double f, double g, double h, int color, int alpha, MapCar car) {
        if (!Double.isFinite(a) || !Double.isFinite(b) || !Double.isFinite(c) || !Double.isFinite(d)
                || !Double.isFinite(e) || !Double.isFinite(f) || !Double.isFinite(g) || !Double.isFinite(h)) return null;
        final double area = (c - a) * (f - b) - (d - b) * (e - a)
                + (e - a) * (h - b) - (f - b) * (g - a);
        if (Math.abs(area) < 1.0E-9) return null;
        final Quad quad = new Quad(a, b, c, d, e, f, g, h, color, alpha, car);
        target.add(quad);
        return quad;
    }
}
