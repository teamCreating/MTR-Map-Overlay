package io.github.teamcreating.mtrmap.navigation;

import io.github.teamcreating.mtrmap.api.MtrMapApi.*;
import io.github.teamcreating.mtrmap.navigation.client.OverlayBridge;
import io.github.teamcreating.mtrmap.navigation.client.OverlayBridge.HighlightStatus;
import io.github.teamcreating.mtrmap.navigation.client.OverlayBridge.Plan;
import io.github.teamcreating.mtrmap.navigation.client.overlay.OverlayApiAdapter;
import io.github.teamcreating.mtrmap.navigation.core.ConnectionPlan;
import io.github.teamcreating.mtrmap.navigation.core.JourneyTracker;
import io.github.teamcreating.mtrmap.navigation.core.Model;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/** Pure-Java contract tests for the isolated MTR Map Overlay 1.6.0 (MtrMapApi 1.0.0) adapter. */
final class OverlayApiAdapterTest {

    private static final String DIMENSION = "minecraft/overworld";

    private record PendingResolution(CompletableFuture<Resolution> future, Resolution result) {
        void finish() { future.complete(result); }
    }

    private static final class FakeOverlayClient implements Client {
        final WorldRef world;
        Catalog catalog;
        Map<String, Track> tracksById = new HashMap<>();
        boolean rejectFourArgRegister;
        int registerCalls;
        int resolveCalls;
        int replaceCalls;
        int openViewCalls;
        int closeViewCalls;
        Status nextReplaceStatus = Status.READY;
        Predicate<NavigationTarget> registeredPredicate;
        Consumer<NavigationTarget> registeredHandler;
        ViewRequest lastViewRequest;
        ViewSession visibleSession;
        boolean deferResolve, deferReplace;
        int trackCalls, worldCalls, catalogCalls;
        final List<PendingResolution> pendingResolutions = new ArrayList<>();
        final List<CompletableFuture<Status>> pendingReplacements = new ArrayList<>();

        FakeOverlayClient(WorldRef world, Catalog catalog) {
            this.world = world;
            this.catalog = catalog;
        }

        @Override
        public Optional<WorldRef> world(String dimensionId) {
            worldCalls++;
            return world != null && world.dimensionId().equals(dimensionId) ? Optional.of(world) : Optional.empty();
        }

        @Override
        public Catalog catalog(WorldRef ref) {
            catalogCalls++;
            return catalog != null && catalog.world().equals(ref)
                    ? catalog
                    : new Catalog(ref, 0, 0, Status.STALE, List.of(), List.of(), List.of());
        }

        @Override
        public List<Track> tracks(WorldRef ref, Set<String> railIds) {
            trackCalls++;
            var out = new ArrayList<Track>();
            for (String id : railIds) {
                if (tracksById.containsKey(id)) out.add(tracksById.get(id));
            }
            return out;
        }

        @Override
        public CompletionStage<Resolution> resolve(WorldRef ref, long revision, List<RouteSection> sections) {
            resolveCalls++;
            var result = resolveNow(revision, sections);
            if (!deferResolve) return result;
            var future = new CompletableFuture<Resolution>();
            pendingResolutions.add(new PendingResolution(future, result.join()));
            return future;
        }

        private CompletableFuture<Resolution> resolveNow(long revision, List<RouteSection> sections) {
            if (catalog.status() != Status.READY || catalog.revision() != revision) {
                return CompletableFuture.completedFuture(new Resolution(Status.STALE, catalog.revision(), List.of(), List.of()));
            }
            var spans = new ArrayList<SelectedSpan>();
            for (var section : sections) {
                var route = catalog.routes().stream().filter(r -> r.id().equals(section.routeId())).findFirst().orElse(null);
                if (route == null) return CompletableFuture.completedFuture(new Resolution(Status.INVALID, revision, List.of(), List.of()));
                var variants = route.paths().stream()
                        .filter(p -> section.pathVariant().isEmpty() || section.pathVariant().get().equals(p.id()))
                        .toList();
                if (variants.size() > 1) {
                    return CompletableFuture.completedFuture(new Resolution(Status.AMBIGUOUS, revision, List.of(),
                            variants.stream().map(PathVariant::id).toList()));
                }
                if (variants.isEmpty()) return CompletableFuture.completedFuture(new Resolution(Status.UNAVAILABLE, revision, List.of(), List.of()));
                for (var leg : variants.getFirst().legs()) {
                    if (leg.fromStop() >= section.fromStop() && leg.toStop() <= section.toStop()) {
                        for (var rail : leg.rails()) spans.add(new SelectedSpan(route.id(), rail));
                    }
                }
            }
            return CompletableFuture.completedFuture(new Resolution(Status.READY, revision, spans, List.of()));
        }

        @Override
        public ViewSession openView(String owner, String displayName, Purpose purpose, int priority) {
            openViewCalls++;
            return new ViewSession() {
                private boolean closed;

                @Override
                public CompletionStage<Status> replace(ViewRequest request) {
                    replaceCalls++;
                    if (!deferReplace) return CompletableFuture.completedFuture(apply(request, nextReplaceStatus));
                    var future = new CompletableFuture<Status>();
                    pendingReplacements.add(future);
                    return future.thenApply(status -> apply(request, status));
                }

                private Status apply(ViewRequest request, Status status) {
                    if (closed) return Status.CLOSED;
                    if (status == Status.READY) {
                        visibleSession = this;
                        lastViewRequest = request;
                    }
                    return status;
                }

                @Override
                public void clear() {
                    if (visibleSession == this) {
                        visibleSession = null;
                        lastViewRequest = null;
                    }
                }

                @Override
                public void close() {
                    if (closed) return;
                    closed = true;
                    closeViewCalls++;
                    clear();
                }
            };
        }

        @Override
        public BoardSubscription watchStation(WorldRef world, String stationId, Consumer<Board> listener) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Registration registerNavigation(String owner, String displayName, Consumer<NavigationTarget> handler) {
            registerCalls++;
            registeredPredicate = t -> true;
            registeredHandler = handler;
            return () -> { registeredPredicate = null; registeredHandler = null; };
        }

        @Override
        public Registration registerNavigation(String owner, String displayName, Predicate<NavigationTarget> available, Consumer<NavigationTarget> handler) {
            if (rejectFourArgRegister) throw new UnsupportedOperationException("Legacy 1.5.3 overlay");
            registerCalls++;
            registeredPredicate = available;
            registeredHandler = handler;
            return () -> { registeredPredicate = null; registeredHandler = null; };
        }
    }

    private static final class TestHost implements OverlayBridge.HostBridge {
        String dim = "minecraft/overworld";
        Model.Catalog navCatalog;
        String lastOpenedDim;
        String lastOpenedStation;

        @Override public String currentDimension() { return dim; }
        @Override public Model.Catalog currentCatalog() { return navCatalog; }
        @Override public String displayName() { return "MTR：站间物语"; }
        @Override public void openPlanTarget(String navDimension, String stationId) {
            lastOpenedDim = navDimension;
            lastOpenedStation = stationId;
        }
        @Override public void logWarn(String message, Throwable error) { }
    }

    private static FakeOverlayClient sampleClient() {
        var world = new WorldRef(UUID.randomUUID(), "minecraft:overworld");
        var stations = List.of(
                new Station("a1", "滨海北", new Point(0, 64, 0), List.of("pa1")),
                new Station("b2", "南苑", new Point(100, 64, 0), List.of("pb1", "pb2")),
                new Station("c3", "甘地", new Point(200, 64, 100), List.of("pc1"))
        );
        var platforms = List.of(
                new Platform("pa1", "a1", "1", new Point(0, 64, 0)),
                new Platform("pb1", "b2", "1", new Point(100, 64, 0)),
                new Platform("pb2", "b2", "2", new Point(100, 64, 4)),
                new Platform("pc1", "c3", "1", new Point(200, 64, 100))
        );
        // Both depots use the same exact interval.
        var r1 = new Route("r1", "C2", "C2", 0x4FA3D9, "NORMAL",
                List.of(new Stop(0, "pa1", "a1", "南苑"), new Stop(1, "pb1", "b2", "南苑")),
                List.of(
                        new PathVariant("depot1:0", List.of(new Leg(0, 1, List.of(new RailSpan("rail-1", 0.5, 1.0))))),
                        new PathVariant("depot2:0", List.of(new Leg(0, 1, List.of(new RailSpan("rail-1", 0.5, 1.0)))))
                ));
        var r2 = new Route("r2", "2号线", "2", 0xE8A13C, "HIGH_SPEED",
                List.of(new Stop(0, "pb2", "b2", "甘地"), new Stop(1, "pc1", "c3", "甘地")),
                List.of(new PathVariant("depot3:0", List.of(new Leg(0, 1, List.of(new RailSpan("rail-2", 1.0, 0.25)))))));
        var cat = new Catalog(world, 42L, 10L, Status.READY, stations, platforms, List.of(r1, r2));
        var client = new FakeOverlayClient(world, cat);
        client.tracksById.put("rail-1", new Track("rail-1", List.of(
                new Point(0, 64, 0), new Point(50, 64, 20), new Point(100, 64, 0)), 108.0));
        client.tracksById.put("rail-2", new Track("rail-2", List.of(
                new Point(200, 64, 100), new Point(150, 64, 50), new Point(100, 64, 4)), 140.0));
        return client;
    }

    private static Model.Journey twoLegJourney() {
        var leg1 = new Model.RideLeg(new Model.RunKey("run1", 0, 0, 0), "v1", "r1",
                "a1", "b2", "pa1", "pb1", 0, 1, "南苑", 1000L, 2000L, true, List.of());
        var leg2 = new Model.RideLeg(new Model.RunKey("run2", 0, 1, 0), "v2", "r2",
                "b2", "c3", "pb2", "pc1", 0, 1, "甘地", 3000L, 4000L, true, List.of());
        return new Model.Journey("j-1", "minecraft/overworld", 1L, "a1", "c3",
                0L, 4000L, 1, List.of(leg1, leg2), List.of(), 0L);
    }

    @Test
    void registersNavigationProviderOnlyWithTargetAvailability() {
        var client = sampleClient();
        var host = new TestHost();
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), host);

        adapter.ensureNavigationRegistered();
        adapter.ensureNavigationRegistered();
        assertEquals(1, client.registerCalls, "Provider must register once");

        // When navCatalog is still null (user hasn't opened N yet), same-dimension targets are navigable
        assertTrue(client.registeredPredicate.test(new NavigationTarget(client.world, "a1")));
        assertFalse(client.registeredPredicate.test(new NavigationTarget(new WorldRef(client.world.serverEpoch(), "minecraft:the_nether"), "a1")));

        // Once navCatalog loads, unknown station IDs are rejected cleanly
        host.navCatalog = adapter.catalog("minecraft/overworld");
        assertNotNull(host.navCatalog);
        assertEquals(3, host.navCatalog.stations().size());
        assertEquals(4, host.navCatalog.platforms().size());
        assertEquals(2, host.navCatalog.routes().size());
        assertTrue(client.registeredPredicate.test(new NavigationTarget(client.world, "c3")));
        assertFalse(client.registeredPredicate.test(new NavigationTarget(client.world, "unknown")));

        // Clicking Navigate invokes host deep-link with normalized dimension
        client.registeredHandler.accept(new NavigationTarget(client.world, "c3"));
        assertEquals("minecraft/overworld", host.lastOpenedDim);
        assertEquals("c3", host.lastOpenedStation);

        // A provider registration failure must not trigger a second unfiltered registration.
        var legacyClient = sampleClient();
        legacyClient.rejectFourArgRegister = true;
        var legacyAdapter = new OverlayApiAdapter(() -> Optional.of(legacyClient), host);
        legacyAdapter.ensureNavigationRegistered();
        assertEquals(0, legacyClient.registerCalls);
        assertNull(legacyClient.registeredHandler);
    }

    @Test
    void sharesResolvedSectionsAndOnlyReplacesWhenProgressChanges() {
        var client = sampleClient();
        var host = new TestHost();
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), host);
        var journey = twoLegJourney();

        // Leg 0 WAITING: both legs remaining (opacity 1.0), 0 completed
        var state0 = new JourneyTracker.State(journey, 0, JourneyTracker.Phase.WAITING, "", true);
        adapter.syncState(DIMENSION, state0, null, new Plan(DIMENSION, journey, null), true);
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
        assertEquals(1, client.replaceCalls);
        assertNotNull(client.lastViewRequest);
        assertEquals(2, client.lastViewRequest.spans().size(), "Both legs (including 2-depot r1) must resolve");
        assertEquals(0.15, client.lastViewRequest.unmatchedOpacity(), 1e-6);
        assertTrue(client.lastViewRequest.spanStyles().stream().allMatch(s -> s.style().opacity() == 1.0 && s.style().widthScale() > 2.0));

        assertEquals(2, client.resolveCalls);
        assertEquals(1, client.trackCalls);
        Plan selected = new Plan(DIMENSION, journey, null);
        int worldCalls = client.worldCalls, catalogCalls = client.catalogCalls;
        assertEquals(2, adapter.curves(selected).size());
        assertEquals(2, adapter.curves(selected).size());
        assertEquals(worldCalls, client.worldCalls);
        assertEquals(catalogCalls, client.catalogCalls);

        // Candidate geometry and a change from waiting to boarding reuse the resolved sections.
        var boarding = new JourneyTracker.State(journey, 0, JourneyTracker.Phase.RIDING, "", true);
        adapter.syncState(DIMENSION, boarding, null, selected, true);
        int resolvesBefore = client.resolveCalls;
        adapter.syncState(DIMENSION, state0, null, new Plan(DIMENSION, journey, null), true);
        assertEquals(1, client.replaceCalls);
        assertEquals(resolvesBefore, client.resolveCalls);

        // Advance to leg 1 RIDING: leg 0 completed (0.35), leg 1 remaining (1.0)
        var state1 = new JourneyTracker.State(journey, 1, JourneyTracker.Phase.RIDING, "", true);
        adapter.syncState(DIMENSION, state1, null, null, true);
        assertEquals(2, client.replaceCalls);
        assertEquals(resolvesBefore, client.resolveCalls);
        assertEquals(1, client.lastViewRequest.spanStyles().stream().filter(s -> Math.abs(s.style().opacity() - 0.35) < 1e-6).count());
        assertEquals(1, client.lastViewRequest.spanStyles().stream().filter(s -> Math.abs(s.style().opacity() - 1.0) < 1e-6).count());

        // Cancel trip -> closes ViewSession and clears highlightActive
        adapter.syncState(DIMENSION, null, null, null, false);
        assertEquals(HighlightStatus.INACTIVE, adapter.highlightStatus());
        assertEquals(1, client.closeViewCalls);
    }

    @Test
    void rejectsSyntheticMapPlaceholderIdsAndResolvesRealCurvedTrackGeometry() {
        var client = sampleClient();
        var host = new TestHost();
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), host);

        // Synthetic map: placeholder platform IDs can still verify when exact routeId + stop ordinals + station IDs match Overlay's catalog,
        // while mismatched station IDs are strictly rejected.
        var mismatchedSyntheticLeg = new Model.RideLeg(new Model.RunKey("r", 0, 0, 0), "", "r1",
                "a1", "wrong-station", "map:r1:0", "map:r1:1", 0, 1, "南苑", 1000L, 2000L, false, List.of());
        var mismatchedJourney = new Model.Journey("j-syn-bad", "minecraft/overworld", 1L, "a1", "wrong-station",
                0L, 2000L, 0, List.of(mismatchedSyntheticLeg), List.of(), 0L);
        adapter.syncState(DIMENSION, null, new Plan(DIMENSION, mismatchedJourney, null), null, true);
        assertEquals(HighlightStatus.UNAVAILABLE, adapter.highlightStatus(), "Mismatched station IDs must never highlight");
        assertEquals(0, client.replaceCalls);

        var validSyntheticLeg = new Model.RideLeg(new Model.RunKey("r", 0, 0, 0), "", "r1",
                "a1", "b2", "map:r1:0", "map:r1:1", 0, 1, "南苑", 1000L, 2000L, false, List.of());
        var validSyntheticJourney = new Model.Journey("j-syn-ok", "minecraft/overworld", 1L, "a1", "b2",
                0L, 2000L, 0, List.of(validSyntheticLeg), List.of(), 0L);
        adapter.syncState(DIMENSION, null, new Plan(DIMENSION, validSyntheticJourney, null), null, true);
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
        assertEquals(1, client.replaceCalls);

        // Real curved tracks: rail-1 (from 0.5 -> 1.0) and reversed rail-2 (from 1.0 -> 0.25)
        var journeyPlan = new Plan(DIMENSION, twoLegJourney(), null);
        adapter.syncState(DIMENSION, null, journeyPlan, journeyPlan, true);
        var curves = adapter.curves(journeyPlan);
        assertEquals(2, curves.size());
        assertTrue(curves.get(0).size() >= 2);
        assertEquals(100.0, curves.get(0).getLast().x(), 1e-3);
        assertTrue(curves.get(1).size() >= 2);
        // Reversed rail-2 starts near (100, 4) (fraction 1.0) and heads towards (200, 100) (fraction 0.25)
        assertEquals(100.0, curves.get(1).getFirst().x(), 1e-3);
        assertTrue(curves.get(1).getLast().x() > 160.0);

        // Reference plan preview also produces valid curved tracks
        var refPlan = new ConnectionPlan("a1", "c3", List.of(
                new ConnectionPlan.Leg("r1", "a1", "b2", "pa1", "pb1", 0, 1, "南苑", List.of()),
                new ConnectionPlan.Leg("r2", "b2", "c3", "pb2", "pc1", 0, 1, "甘地", List.of())
        ));
        var reference = new Plan(DIMENSION, null, refPlan);
        adapter.syncState(DIMENSION, null, reference, reference, true);
        assertEquals(2, adapter.curves(reference).size());
        assertTrue(adapter.isClientPresent());

        // Guided reference journey converts cleanly without inventing timestamps and drives Overlay progress highlighting
        var navCat = adapter.catalog("minecraft/overworld");
        var guided = refPlan.toGuidedJourney(navCat);
        assertTrue(ConnectionPlan.isGuidedJourney(guided));
        assertEquals(0L, guided.arrival());
        assertEquals(0L, guided.queryTime());
        assertTrue(guided.legs().stream().allMatch(l -> l.departure() == 0L && l.arrival() == 0L));

        var tracker = new JourneyTracker(guided);
        var s0 = tracker.correct("");
        adapter.syncState(DIMENSION, s0, null, null, true);
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
        assertEquals(2, client.lastViewRequest.spans().size());

        var s1 = tracker.correct("next");
        adapter.syncState(DIMENSION, s1, null, null, true);
        assertEquals(1, client.lastViewRequest.spanStyles().stream().filter(s -> Math.abs(s.style().opacity() - 0.35) < 1e-6).count());
        assertEquals(1, client.lastViewRequest.spanStyles().stream().filter(s -> Math.abs(s.style().opacity() - 1.0) < 1e-6).count());
    }
    @Test
    void divergentDepotPathsLeaveOnlyVerifiedLegsInEitherOrder() {
        var plan = new Plan(DIMENSION, twoLegJourney(), null);
        for (boolean reversed : List.of(true, false)) {
            var client = sampleClient();
            var route = client.catalog.routes().getFirst();
            var divergent = new PathVariant("depot-alternate", List.of(
                    new Leg(0, 1, List.of(new RailSpan("alternate", 0, 1)))));
            var original = route.paths().getFirst();
            var paths = reversed ? List.of(divergent, original) : List.of(original, divergent);
            client.catalog = new Catalog(client.world, 42, 10, Status.READY, client.catalog.stations(),
                    client.catalog.platforms(), List.of(new Route(route.id(), route.name(), route.number(),
                    route.color(), route.type(), route.stops(), paths), client.catalog.routes().getLast()));
            var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
            adapter.syncState(DIMENSION, null, plan, plan, true);
            assertEquals(HighlightStatus.PARTIAL, adapter.highlightStatus());
            assertTrue(client.lastViewRequest.wholeRoutes().isEmpty());
            assertEquals(List.of("r2"), client.lastViewRequest.spans().stream().map(SelectedSpan::routeId).toList());
            assertTrue(adapter.curves(plan).getFirst().isEmpty());
        }
    }

    @Test
    void rejectedReplacementClearsAnAlreadyAppliedView() {
        var client = sampleClient();
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        var journey = twoLegJourney();
        adapter.syncState(DIMENSION, new JourneyTracker.State(journey, 0, JourneyTracker.Phase.WAITING, "", true),
                null, null, true);
        assertNotNull(client.lastViewRequest);
        client.nextReplaceStatus = Status.UNAVAILABLE;
        adapter.syncState(DIMENSION, new JourneyTracker.State(journey, 1, JourneyTracker.Phase.RIDING, "", true),
                null, null, true);
        assertNull(client.lastViewRequest);
        assertEquals(HighlightStatus.UNAVAILABLE, adapter.highlightStatus());
    }

    @Test
    void delayedResolutionIsConsumedOnceAndSupersededViewCannotPublish() {
        var client = sampleClient();
        client.deferResolve = client.deferReplace = true;
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        var plan = new Plan(DIMENSION, twoLegJourney(), null);

        adapter.syncState(DIMENSION, null, plan, plan, true);
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(2, client.pendingResolutions.size());
        assertEquals(0, client.replaceCalls);
        client.pendingResolutions.forEach(PendingResolution::finish);
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(1, client.replaceCalls);
        assertEquals(HighlightStatus.WAITING, adapter.highlightStatus());

        var journey = plan.journey();
        var boarding = new JourneyTracker.State(journey, 0, JourneyTracker.Phase.RIDING, "", true);
        adapter.syncState(DIMENSION, boarding, null, plan, true);
        assertEquals(2, client.replaceCalls);
        client.pendingReplacements.getLast().complete(Status.READY);
        adapter.syncState(DIMENSION, boarding, null, plan, true);
        var currentView = client.lastViewRequest;
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
        client.pendingReplacements.getFirst().complete(Status.READY);
        assertSame(currentView, client.lastViewRequest);
        assertEquals(2, client.resolveCalls);
    }

    @Test
    void missingTrackRecoversWithoutCatalogRevisionAndInvalidEndpointsDoNotUseCachedCurve() {
        var client = sampleClient();
        var delayed = client.tracksById.remove("rail-1");
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        var plan = new Plan(DIMENSION, twoLegJourney(), null);
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(HighlightStatus.PARTIAL, adapter.highlightStatus());
        assertTrue(adapter.curves(plan).getFirst().isEmpty());
        client.tracksById.put(delayed.id(), delayed);
        for (int i = 0; i < 20; i++) adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
        assertFalse(adapter.curves(plan).getFirst().isEmpty());
        assertEquals(2, client.resolveCalls);
        assertEquals(2, client.trackCalls);

        var badPlan = new Plan(DIMENSION, null, new ConnectionPlan("a1", "b2", List.of(
                new ConnectionPlan.Leg("r1", "a1", "b2", "wrong-platform", "pb1", 0, 1, "", List.of()))));
        adapter.syncState(DIMENSION, null, badPlan, badPlan, true);
        assertEquals(HighlightStatus.UNAVAILABLE, adapter.highlightStatus());
        assertTrue(adapter.curves(badPlan).getFirst().isEmpty());
        assertNull(client.lastViewRequest);
    }
    @Test
    void preservesNativeStopOrdinalsAcrossEmptyPlatforms() {
        var client = sampleClient();
        var route = client.catalog.routes().getFirst();
        var stops = List.of(route.stops().getFirst(), new Stop(1, "", "", ""),
                new Stop(2, "pb1", "b2", ""));
        client.catalog = new Catalog(client.world, 42, 10, Status.READY, client.catalog.stations(),
                client.catalog.platforms(), List.of(new Route(route.id(), route.name(), route.number(),
                route.color(), route.type(), stops, List.of())));
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        assertEquals(List.of("pa1", "", "pb1"), adapter.catalog(DIMENSION).routes().getFirst().platforms());
    }

    @Test
    void discontinuousTrackSamplesFallBackToSchematicInsteadOfJoiningTheGap() {
        var client = sampleClient();
        var route = client.catalog.routes().getFirst();
        var rails = List.of(new RailSpan("rail-1", 0, 1), new RailSpan("disconnected", 0, 1));
        var path = new PathVariant("depot1:0", List.of(new Leg(0, 1, rails)));
        client.catalog = new Catalog(client.world, 42, 10, Status.READY, client.catalog.stations(),
                client.catalog.platforms(), List.of(new Route(route.id(), route.name(), route.number(),
                route.color(), route.type(), route.stops(), List.of(path))));
        client.tracksById.put("disconnected", new Track("disconnected",
                List.of(new Point(300, 64, 0), new Point(310, 64, 0)), 10));
        var plan = new Plan(DIMENSION, null, new ConnectionPlan("a1", "b2", List.of(
                new ConnectionPlan.Leg("r1", "a1", "b2", "pa1", "pb1", 0, 1, "", List.of()))));
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertTrue(adapter.curves(plan).getFirst().isEmpty());
    }
    @Test
    void alternativePlansReuseAnAlreadyResolvedLeg() {
        var client = sampleClient();
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        var twoLegPlan = new Plan(DIMENSION, twoLegJourney(), null);
        adapter.syncState(DIMENSION, null, twoLegPlan, twoLegPlan, true);
        assertEquals(2, client.resolveCalls);
        assertEquals(1, client.trackCalls);

        var sharedCurve = adapter.curves(twoLegPlan).getFirst();
        var oneLegPlan = firstLegPlan();
        adapter.syncState(DIMENSION, null, oneLegPlan, oneLegPlan, true);
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
        assertEquals(2, client.resolveCalls);
        assertEquals(1, client.trackCalls);
        assertSame(sharedCurve, adapter.curves(oneLegPlan).getFirst());
        assertEquals(List.of("r1"), client.lastViewRequest.spans().stream().map(SelectedSpan::routeId).toList());
    }

    @Test
    void pendingLegDoesNotBlockAnAlreadyResolvedSection() {
        var client = sampleClient();
        client.deferResolve = true;
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        var plan = new Plan(DIMENSION, twoLegJourney(), null);
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(HighlightStatus.WAITING, adapter.highlightStatus());

        client.pendingResolutions.getLast().finish();
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(HighlightStatus.PARTIAL, adapter.highlightStatus());
        assertEquals(List.of("r2"), client.lastViewRequest.spans().stream().map(SelectedSpan::routeId).toList());
        assertTrue(adapter.curves(plan).getFirst().isEmpty());
        assertFalse(adapter.curves(plan).getLast().isEmpty());

        client.pendingResolutions.getFirst().finish();
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
        assertEquals(2, client.lastViewRequest.spans().size());
        assertEquals(2, client.resolveCalls);
    }

    @Test
    void asynchronousFailureRetriesWithoutDiscardingOtherSections() {
        var client = sampleClient();
        client.deferResolve = true;
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        var plan = new Plan(DIMENSION, twoLegJourney(), null);
        adapter.syncState(DIMENSION, null, plan, plan, true);
        client.pendingResolutions.getFirst().future().completeExceptionally(new IllegalStateException("transient"));
        client.pendingResolutions.getLast().finish();
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(HighlightStatus.PARTIAL, adapter.highlightStatus());
        for (int i = 0; i < 19; i++) adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(2, client.resolveCalls);
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(3, client.resolveCalls);
        client.pendingResolutions.getLast().finish();
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
        assertEquals(2, client.lastViewRequest.spans().size());
    }

    @Test
    void timedOutAttemptCanBeRetriedAndCannotPublishItsLateResult() {
        var client = sampleClient();
        client.deferResolve = true;
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        var plan = firstLegPlan();
        adapter.syncState(DIMENSION, null, plan, null, true);
        var first = client.pendingResolutions.getFirst();
        for (int i = 0; i < 180; i++) adapter.syncState(DIMENSION, null, plan, null, true);
        assertEquals(2, client.resolveCalls);
        first.finish();
        adapter.syncState(DIMENSION, null, plan, null, true);
        assertEquals(HighlightStatus.WAITING, adapter.highlightStatus());
        assertNull(client.lastViewRequest);
        client.pendingResolutions.getLast().finish();
        adapter.syncState(DIMENSION, null, plan, null, true);
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
    }

    @Test
    void permanentlyMissingTrackStopsRetryingAndSettlesUnavailable() {
        var client = sampleClient();
        client.tracksById.remove("rail-1");
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        var plan = firstLegPlan();
        for (int i = 0; i < 600; i++) adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(HighlightStatus.UNAVAILABLE, adapter.highlightStatus());
        assertEquals(6, client.trackCalls);
        for (int i = 0; i < 200; i++) adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(6, client.trackCalls, "Settled missing track must stop polling");
    }

    @Test
    void persistentViewRejectionBacksOffAndStopsChurningSessions() {
        var client = sampleClient();
        client.nextReplaceStatus = Status.STALE;
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        var journey = twoLegJourney();
        var state0 = new JourneyTracker.State(journey, 0, JourneyTracker.Phase.WAITING, "", true);
        for (int i = 0; i < 600; i++) adapter.syncState(DIMENSION, state0, null, null, true);
        assertEquals(HighlightStatus.UNAVAILABLE, adapter.highlightStatus());
        assertEquals(6, client.openViewCalls);
        assertEquals(6, client.replaceCalls);
        assertEquals(6, client.closeViewCalls);

        // Advancing progress retries immediately and recovers once Overlay accepts the replacement.
        client.nextReplaceStatus = Status.READY;
        var state1 = new JourneyTracker.State(journey, 1, JourneyTracker.Phase.RIDING, "", true);
        adapter.syncState(DIMENSION, state1, null, null, true);
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
        assertEquals(7, client.openViewCalls);
        assertEquals(7, client.replaceCalls);
    }

    @Test
    void isWorldReadyWorksBeforeSyncAndLeavingPlanKeepsResolvedCache() {
        var client = sampleClient();
        var adapter = new OverlayApiAdapter(() -> Optional.of(client), new TestHost());
        assertTrue(adapter.isWorldReady(DIMENSION));
        assertFalse(adapter.isWorldReady("minecraft/the_nether"));

        var plan = new Plan(DIMENSION, twoLegJourney(), null);
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
        assertEquals(2, client.resolveCalls);
        assertEquals(1, client.trackCalls);

        // Leaving the planner closes the active highlight view but retains the same-dimension resolver cache.
        adapter.syncState(DIMENSION, null, null, null, false);
        assertEquals(HighlightStatus.INACTIVE, adapter.highlightStatus());
        assertEquals(1, client.closeViewCalls);
        assertTrue(adapter.isWorldReady(DIMENSION));

        // Returning to the planner reuses the already-resolved sections with zero extra resolve/track calls.
        adapter.syncState(DIMENSION, null, plan, plan, true);
        assertEquals(HighlightStatus.READY, adapter.highlightStatus());
        assertEquals(2, client.resolveCalls);
        assertEquals(1, client.trackCalls);
        assertEquals(2, adapter.curves(plan).size());
    }

    private static Plan firstLegPlan() {
        return new Plan(DIMENSION, null, new ConnectionPlan("a1", "b2", List.of(
                new ConnectionPlan.Leg("r1", "a1", "b2", "pa1", "pb1", 0, 1, "b2", List.of()))));
    }
}
