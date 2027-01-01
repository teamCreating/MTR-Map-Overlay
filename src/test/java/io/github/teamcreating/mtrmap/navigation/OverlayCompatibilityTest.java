package io.github.teamcreating.mtrmap.navigation;

import io.github.teamcreating.mtrmap.api.MtrMapApi.*;
import io.github.teamcreating.mtrmap.extension.NavigationRegistry;
import io.github.teamcreating.mtrnav.api.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OverlayCompatibilityTest {
    @Test void plannerAndThirdPartyRegistrationsAreIndependent() throws Exception {
        var calls = new AtomicInteger();
        var registry = new NavigationRegistry((id, e) -> fail(e));
        var provider = registry.register("mtrnav:planner", "Navigation", t -> true, t -> calls.incrementAndGet());
        var peer = registry.register("example:planner", "Peer", t -> false, t -> fail());
        assertEquals(2, registry.all().size());
        assertTrue(registry.available(null).isEmpty());
        provider.close();
        assertEquals("example:planner", registry.all().getFirst().owner());
        peer.close();
        assertTrue(registry.all().isEmpty());
        assertEquals(0, calls.get());
    }

    @Test void legacyListenerCanUnsubscribe() throws Exception {
        var notices = new AtomicInteger();
        var selection = new JourneySelection(1, "minecraft/overworld", 2, "trip", List.of(
                new JourneySelection.Segment("1", "a", "b", 0, 1, "outbound")));
        try {
            try (var listener = NavigationApi.listen((change, value) -> notices.incrementAndGet())) {
                NavigationApi.select(selection);
                assertEquals(selection, NavigationApi.current().orElseThrow());
            }
            NavigationApi.cancel();
            assertEquals(1, notices.get());
        } finally {
            NavigationApi.cancel();
        }
    }
}
