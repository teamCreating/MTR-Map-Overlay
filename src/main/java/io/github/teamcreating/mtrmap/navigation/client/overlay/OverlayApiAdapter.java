package io.github.teamcreating.mtrmap.navigation.client.overlay;

import io.github.teamcreating.mtrmap.api.MtrMapApi;
import io.github.teamcreating.mtrmap.api.MtrMapApi.*;
import io.github.teamcreating.mtrmap.navigation.client.OverlayBridge;
import io.github.teamcreating.mtrmap.navigation.client.OverlayBridge.HighlightStatus;
import io.github.teamcreating.mtrmap.navigation.client.OverlayBridge.HostBridge;
import io.github.teamcreating.mtrmap.navigation.client.OverlayBridge.Plan;
import io.github.teamcreating.mtrmap.navigation.client.OverlayBridge.WorldPoint;
import io.github.teamcreating.mtrmap.navigation.client.overlay.OverlayRouteResolver.Geometry;
import io.github.teamcreating.mtrmap.navigation.client.overlay.OverlayRouteResolver.LegGeometry;
import io.github.teamcreating.mtrmap.navigation.core.JourneyTracker;
import io.github.teamcreating.mtrmap.navigation.core.Model;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Translates planner selections into revision-scoped Overlay views. */
public final class OverlayApiAdapter implements OverlayBridge.ApiRuntime {
    private static final String OWNER_PLANNER = "mtrnav:planner";
    private static final String OWNER_JOURNEY = "mtrnav:journey";
    private static final double COMPLETED_OPACITY = 0.35;
    private static final double UNUSED_OPACITY = 0.15;
    private static final double ACTIVE_WIDTH_SCALE = 2.2;
    private static final double COMPLETED_WIDTH_SCALE = 1.35;
    private static final int VIEW_RETRY_TICKS = 20;
    private static final int MAX_VIEW_RETRY_TICKS = 160;
    private static final int MAX_VIEW_RETRIES = 5;

    record LegSpec(
            String routeId,
            String fromStationId,
            String toStationId,
            String fromPlatformId,
            String toPlatformId,
            int fromStopIndex,
            int toStopIndex
    ) {}

    private record HighlightSpec(String id, String dimension, List<LegSpec> legs, int completedCount) {
        public HighlightSpec {
            legs = List.copyOf(legs);
            completedCount = Math.clamp(completedCount, 0, legs.size());
        }
    }

    private record Snapshot(Client client, Catalog catalog, OverlayRouteResolver resolver) {
        boolean matches(Client nextClient, Catalog next) {
            return client == nextClient && catalog.world().equals(next.world())
                    && catalog.revision() == next.revision() && catalog.baseStaticRevision() == next.baseStaticRevision();
        }
    }

    private record Selection(String id, List<LegSpec> legs) {}
    private record ViewUpdate(List<LegGeometry> legs, int completedCount) {}

    private final Supplier<Optional<Client>> clientSupplier;
    private final HostBridge host;
    private Client registeredClient;
    private Registration navRegistration;
    private boolean registrationFailed;

    private Snapshot snapshot;
    private long snapshotTick;
    private long tick;
    private ViewSession focusSession;
    private Selection selection;
    private ViewUpdate lastUpdate;
    private ViewUpdate failedUpdate;
    private CompletableFuture<Status> pendingView;
    private long viewRetryAt;
    private int viewRetryAttempts;
    private HighlightStatus highlightStatus = HighlightStatus.INACTIVE;
    private String lastDiagnostic = "";

    private Catalog lastOverlayCatalog;
    private Model.Catalog lastNavCatalog;
    private Plan curvePlan;
    private Geometry curveGeometry;

    public OverlayApiAdapter(HostBridge host) {
        this(MtrMapApi::findClient, host);
    }

    public OverlayApiAdapter(Supplier<Optional<Client>> clientSupplier, HostBridge host) {
        this.clientSupplier = Objects.requireNonNull(clientSupplier);
        this.host = Objects.requireNonNull(host);
    }

    public static String toOverlayDimension(String navDimension) {
        if (navDimension == null || navDimension.isBlank()) return "";
        return navDimension.contains(":") ? navDimension : navDimension.replaceFirst("/", ":");
    }

    public static String toNavDimension(String overlayDimension) {
        if (overlayDimension == null || overlayDimension.isBlank()) return "";
        return overlayDimension.replaceFirst(":", "/");
    }

    private static HighlightSpec fromTracking(JourneyTracker.State state) {
        if (state == null || state.journey() == null) return null;
        var journey = state.journey();
        int completed = state.phase() == JourneyTracker.Phase.COMPLETE ? journey.legs().size() : state.legIndex();
        return new HighlightSpec("trip:" + journey.id(), journey.dimension(), journeyLegs(journey), completed);
    }

    private static HighlightSpec fromJourneyPreview(Model.Journey journey) {
        return journey == null ? null : new HighlightSpec(
                "preview:" + journey.id(), journey.dimension(), journeyLegs(journey), 0);
    }

    private static HighlightSpec fromPreview(Plan plan) {
        if (plan == null) return null;
        if (plan.journey() != null) return fromJourneyPreview(plan.journey());
        return new HighlightSpec("ref:" + plan.reference().signature(), plan.dimension(), planLegs(plan), 0);
    }

    private static List<LegSpec> journeyLegs(Model.Journey journey) {
        return journey.legs().stream().map(leg -> new LegSpec(leg.routeId(), leg.fromStationId(), leg.toStationId(),
                leg.fromPlatformId(), leg.toPlatformId(), leg.fromStopIndex(), leg.toStopIndex())).toList();
    }

    private static List<LegSpec> planLegs(Plan plan) {
        if (plan.journey() != null) return journeyLegs(plan.journey());
        return plan.reference().legs().stream().map(leg -> new LegSpec(leg.routeId(), leg.fromStationId(), leg.toStationId(),
                leg.fromPlatformId(), leg.toPlatformId(), leg.fromStopIndex(), leg.toStopIndex())).toList();
    }

    @Override
    public boolean isClientPresent() {
        return clientSupplier.get().isPresent();
    }

    @Override
    public boolean isWorldReady(String navDimension) {
        if (navDimension == null || navDimension.isBlank()) return false;
        if (snapshot != null && snapshotTick == tick
                && toNavDimension(snapshot.catalog().world().dimensionId()).equals(navDimension)) {
            return true;
        }
        try {
            var client = clientSupplier.get().orElse(null);
            Catalog catalog = client == null ? null : readCatalog(client, navDimension);
            return catalog != null && catalog.status() == Status.READY;
        } catch (RuntimeException | LinkageError ignored) {
            return false;
        }
    }

    @Override
    public HighlightStatus highlightStatus() {
        return highlightStatus;
    }

    @Override
    public void syncState(String dimension, JourneyTracker.State tracking, Plan preview, Plan geometryPlan, boolean needsCatalog) {
        HighlightSpec spec = tracking == null ? fromPreview(preview) : fromTracking(tracking);
        tick++;
        try {
            if (needsCatalog || spec != null || geometryPlan != null) {
                refreshSnapshot(dimension);
            } else if (snapshot != null && !toNavDimension(snapshot.catalog().world().dimensionId()).equals(dimension)) {
                discardSnapshot();
            }
            updateView(dimension, spec);
            updateCurves(dimension, geometryPlan);
        } catch (RuntimeException | LinkageError error) {
            discardSnapshot();
            highlightStatus = spec == null ? HighlightStatus.INACTIVE : HighlightStatus.UNAVAILABLE;
            diag("map update failed: " + error);
        }
    }

    private void refreshSnapshot(String dimension) {
        var client = clientSupplier.get().orElse(null);
        Catalog catalog = client == null || dimension.isBlank() ? null : readCatalog(client, dimension);
        if (catalog == null || catalog.status() != Status.READY) {
            if (snapshot != null) discardSnapshot();
        } else {
            if (snapshot == null || !snapshot.matches(client, catalog)) {
                discardSnapshot();
                snapshot = new Snapshot(client, catalog, new OverlayRouteResolver(client, catalog));
            }
            snapshotTick = tick;
        }
    }

    private static Catalog readCatalog(Client client, String dimension) {
        return client.world(toOverlayDimension(dimension)).map(client::catalog).orElse(null);
    }

    private void updateCurves(String dimension, Plan plan) {
        curvePlan = plan;
        curveGeometry = snapshot == null || plan == null || !dimension.equals(plan.dimension())
                ? null : snapshot.resolver().geometry(planLegs(plan), tick);
    }

    @Override
    public List<List<WorldPoint>> curves(Plan plan) {
        return curveGeometry != null && plan.equals(curvePlan) ? curveGeometry.curves() : List.of();
    }

    @Override
    public void ensureNavigationRegistered() {
        var clientOpt = clientSupplier.get();
        if (clientOpt.isEmpty()) return;
        Client client = clientOpt.get();
        if (navRegistration != null && registeredClient == client) return;
        if (registrationFailed && registeredClient == client) return;

        closeRegistrationQuietly();
        registeredClient = client;
        String displayName = displayName();

        try {
            navRegistration = client.registerNavigation(OWNER_PLANNER, displayName, this::isTargetNavigable, this::handleNavigateTarget);
            registrationFailed = false;
        } catch (RuntimeException | LinkageError e) {
            registrationFailed = true;
            host.logWarn("[MTR Navigation] Failed to register navigation provider with MTR Map Overlay", e);
        }
    }

    boolean isTargetNavigable(NavigationTarget target) {
        if (target == null || target.world() == null || target.stationId() == null || target.stationId().isBlank()) {
            return false;
        }
        String targetDim = toNavDimension(target.world().dimensionId());
        String currentDim = host.currentDimension();
        if (currentDim == null || currentDim.isBlank() || !currentDim.equals(targetDim)) {
            return false;
        }
        Model.Catalog navCatalog = host.currentCatalog();
        if (navCatalog != null && navCatalog.dimension().equals(targetDim) && !navCatalog.stations().isEmpty()) {
            return navCatalog.station(target.stationId()) != null;
        }
        return true;
    }

    void handleNavigateTarget(NavigationTarget target) {
        if (!isTargetNavigable(target)) return;
        host.openPlanTarget(toNavDimension(target.world().dimensionId()), target.stationId());
    }

    private void updateView(String dimension, HighlightSpec spec) {
        if (spec == null || spec.legs().isEmpty() || !dimension.equals(spec.dimension())) {
            closeView();
            selection = null;
            failedUpdate = null;
            viewRetryAttempts = 0;
            highlightStatus = HighlightStatus.INACTIVE;
            return;
        }
        var next = new Selection(spec.id(), spec.legs());
        if (!next.equals(selection)) {
            closeView();
            selection = next;
            failedUpdate = null;
            viewRetryAttempts = 0;
        }
        if (snapshot == null) {
            highlightStatus = HighlightStatus.INACTIVE;
            return;
        }

        var geometry = snapshot.resolver().geometry(spec.legs(), tick);
        if (geometry.legs().stream().allMatch(leg -> leg.spans().isEmpty())) {
            closeView();
            failedUpdate = null;
            viewRetryAttempts = 0;
            highlightStatus = geometry.waiting() ? HighlightStatus.WAITING : HighlightStatus.UNAVAILABLE;
            return;
        }

        var update = new ViewUpdate(geometry.legs(), spec.completedCount());
        if (!update.equals(lastUpdate)) {
            if (failedUpdate != null && !update.equals(failedUpdate)) {
                failedUpdate = null;
                viewRetryAttempts = 0;
                viewRetryAt = 0;
            }
            // A pending replace owns its handle. Closing it prevents a late write from winning.
            if (pendingView != null) closeView();
            if (tick < viewRetryAt) return;
            if (focusSession == null) focusSession = snapshot.client().openView(OWNER_JOURNEY, displayName(), Purpose.FOCUS, 0);

            lastUpdate = update;
            pendingView = focusSession.replace(buildViewRequest(snapshot.catalog(), update)).toCompletableFuture();
        }
        if (pendingView == null) return;
        if (!pendingView.isDone()) {
            highlightStatus = HighlightStatus.WAITING;
            return;
        }
        Status status = pendingView.isCompletedExceptionally() || pendingView.isCancelled()
                ? Status.ERROR : pendingView.getNow(Status.ERROR);
        pendingView = null;
        if (status == Status.READY) {
            failedUpdate = null;
            viewRetryAttempts = 0;
            boolean partial = geometry.legs().stream().anyMatch(leg -> leg.spans().isEmpty());
            highlightStatus = partial ? HighlightStatus.PARTIAL : HighlightStatus.READY;
        } else {
            closeView();
            highlightStatus = HighlightStatus.UNAVAILABLE;
            if (!update.equals(failedUpdate)) {
                failedUpdate = update;
                viewRetryAttempts = 0;
            }
            if (++viewRetryAttempts > MAX_VIEW_RETRIES) {
                viewRetryAt = Long.MAX_VALUE;
            } else {
                int delay = viewRetryAttempts == 1 && (status == Status.CLOSED || status == Status.STALE)
                        ? 1
                        : Math.min(MAX_VIEW_RETRY_TICKS, VIEW_RETRY_TICKS << Math.min(viewRetryAttempts - 1, 3));
                viewRetryAt = tick + delay;
            }
            diag("view replace returned " + status);
        }
    }

    private static ViewRequest buildViewRequest(Catalog catalog, ViewUpdate update) {
        var active = new Style(Optional.empty(), 1.0, ACTIVE_WIDTH_SCALE, Pattern.INHERIT);
        var completed = new Style(Optional.empty(), COMPLETED_OPACITY, COMPLETED_WIDTH_SCALE, Pattern.INHERIT);
        var spans = new ArrayList<SelectedSpan>();
        var styles = new ArrayList<SpanStyle>();
        var legs = update.legs();
        for (int i = 0; i < legs.size(); i++) {
            Style style = i < update.completedCount() ? completed : active;
            for (var span : legs.get(i).spans()) {
                spans.add(span);
                // Remaining intervals are appended last, and win on overlapping rails.
                styles.add(new SpanStyle(span, style));
            }
        }
        return new ViewRequest(catalog.world(), catalog.revision(), spans, Set.of(), Unmatched.DIM,
                Map.of(), true, Set.of(), styles, UNUSED_OPACITY);
    }

    /**
     * Reads Overlay's official Catalog snapshot and converts it into a Navigation {@link Model.Catalog}.
     * Returns {@code null} when Overlay catalog is not READY so callers may fall back cleanly.
     */
    @Override
    public Model.Catalog catalog(String navDimension) {
        var clientOpt = clientSupplier.get();
        if (clientOpt.isEmpty() || navDimension == null || navDimension.isBlank()) return null;
        Client client = clientOpt.get();
        try {
            Catalog overlayCat = readCatalog(client, navDimension);
            if (overlayCat == null || overlayCat.status() != Status.READY || overlayCat.stations().isEmpty()) return null;
            if (overlayCat == lastOverlayCatalog && lastNavCatalog != null && lastNavCatalog.dimension().equals(navDimension)) {
                return lastNavCatalog;
            }
            var stations = new ArrayList<Model.Station>(overlayCat.stations().size());
            for (var s : overlayCat.stations()) {
                stations.add(new Model.Station(
                        s.id(), s.name(),
                        Math.round(s.position().x()), Math.round(s.position().y()), Math.round(s.position().z()),
                        List.of()));
            }
            stations.sort(Comparator.comparing(Model.Station::id));

            var platforms = new ArrayList<Model.Platform>(overlayCat.platforms().size());
            for (var p : overlayCat.platforms()) {
                platforms.add(new Model.Platform(
                        p.id(), p.stationId(), p.name(),
                        Math.round(p.position().x()), Math.round(p.position().y()), Math.round(p.position().z())));
            }

            var routes = new ArrayList<Model.Route>(overlayCat.routes().size());
            for (var r : overlayCat.routes()) {
                var stopPlatforms = new ArrayList<String>(r.stops().size());
                for (var stop : r.stops()) {
                    stopPlatforms.add(Objects.requireNonNullElse(stop.platformId(), ""));
                }
                boolean circular = stopPlatforms.size() >= 2 && !stopPlatforms.getFirst().isEmpty()
                        && stopPlatforms.getFirst().equals(stopPlatforms.getLast());
                routes.add(new Model.Route(r.id(), r.name(), r.color(), stopPlatforms, circular, parseRouteType(r.type())));
            }

            lastOverlayCatalog = overlayCat;
            lastNavCatalog = new Model.Catalog(navDimension, overlayCat.revision(), stations, platforms, routes);
            return lastNavCatalog;
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    @Override
    public void resetSession() {
        discardSnapshot();
        lastOverlayCatalog = null;
        lastNavCatalog = null;
        lastDiagnostic = "";
    }

    private void discardSnapshot() {
        closeView();
        snapshot = null;
        snapshotTick = 0;
        selection = null;
        failedUpdate = null;
        viewRetryAttempts = 0;
        curvePlan = null;
        curveGeometry = null;
        highlightStatus = HighlightStatus.INACTIVE;
    }

    private String displayName() {
        String name = host.displayName();
        if (name == null || name.isBlank()) return "MTR Navigation";
        return name.substring(0, Math.min(name.length(), 80));
    }

    private void diag(String message) {
        if (!message.equals(lastDiagnostic)) {
            lastDiagnostic = message;
            host.logInfo("[MTR Navigation] Overlay API: " + message);
        }
    }

    private void closeView() {
        if (focusSession != null) {
            try {
                focusSession.close();
            } catch (RuntimeException | LinkageError error) {
                diag("view close failed: " + error);
            }
        }
        focusSession = null;
        lastUpdate = null;
        pendingView = null;
        viewRetryAt = 0;
    }

    private void closeRegistrationQuietly() {
        if (navRegistration != null) {
            try {
                navRegistration.close();
            } catch (RuntimeException | LinkageError error) {
                diag("provider unregister failed: " + error);
            }
            navRegistration = null;
        }
    }

    private static Model.RouteType parseRouteType(String raw) {
        if (raw == null || raw.isBlank()) return Model.RouteType.UNKNOWN;
        return switch (raw.toUpperCase(Locale.ROOT)) {
            case "NORMAL" -> Model.RouteType.NORMAL;
            case "LIGHT_RAIL" -> Model.RouteType.LIGHT_RAIL;
            case "HIGH_SPEED" -> Model.RouteType.HIGH_SPEED;
            default -> Model.RouteType.UNKNOWN;
        };
    }
}
