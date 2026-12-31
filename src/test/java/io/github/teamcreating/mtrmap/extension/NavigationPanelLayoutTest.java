package io.github.teamcreating.mtrmap.extension;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static io.github.teamcreating.mtrmap.extension.OverlayHostLayout.*;

class NavigationPanelLayoutTest {
    @Test void preferLastUsedMapThenStableDefaultThenTerrain() {
        var maps = java.util.EnumSet.of(Host.XAERO, Host.JOURNEYMAP);
        assertEquals(Host.JOURNEYMAP, NavigationPanelLayout.preferredHost(Host.JOURNEYMAP, maps));
        assertEquals(Host.XAERO, NavigationPanelLayout.preferredHost(Host.ANTIQUE, maps));
        assertEquals(Host.XAERO, NavigationPanelLayout.preferredHost(null, maps));
        assertNull(NavigationPanelLayout.preferredHost(Host.XAERO, java.util.Set.of()));
    }

    @Test void staysInsideHostAndDoesNotInterceptOutsideClicks() {
        for (Host host : Host.values()) for (Dock dock : Dock.values()) {
            for (int width : new int[] {320, 450, 960}) {
                var layout = compute(host, dock, width, width * 9 / 16, 92, 110, 180, 63, 60);
                Rect safe = layout.safePanelBounds();
                for (boolean board : new boolean[]{true, false}) {
                    Rect panel = NavigationPanelLayout.fit(safe, false, board);
                    assertEquals(safe.x(), panel.x());
                    assertTrue(panel.right() <= safe.right() && panel.bottom() <= safe.bottom());
                    assertTrue(panel.contains(panel.x(), panel.y()));
                    assertFalse(panel.contains(panel.right(), panel.y()));
                    assertFalse(panel.contains(panel.x(), panel.bottom()));
                    Rect collapsed = NavigationPanelLayout.fit(safe, true, board);
                    assertTrue(collapsed.h() <= 20 && collapsed.w() <= 128);
                    assertFalse(collapsed.contains(panel.x(), panel.y()+22));
                }
            }
        }
    }
}
