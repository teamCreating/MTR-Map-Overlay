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
                Rect panel = NavigationPanelLayout.fit(safe, false);
                assertEquals(safe.x(), panel.x());
                assertTrue(panel.right() <= safe.right() && panel.bottom() <= safe.bottom());
                assertTrue(panel.contains(panel.x(), panel.y()));
                assertFalse(panel.contains(panel.right(), panel.y()));
                assertFalse(panel.contains(panel.x(), panel.bottom()));
                Rect collapsed = NavigationPanelLayout.fit(safe, true);
                assertTrue(collapsed.h() <= 24 && collapsed.w() <= 144);
                assertFalse(collapsed.contains(panel.x(), panel.y()+24));
            }
        }
    }

    @Test void preserveNativeTextSizeAndDockAcrossCollapse() {
        Rect safe = new Rect(26, 44, 668, 382);
        var expanded = NavigationPanelLayout.fit(safe, false);
        assertEquals(new Rect(26, 44, 320, 354), expanded);
        assertEquals(1f, NavigationPanelLayout.contentScale(expanded));
        var collapsed = NavigationPanelLayout.fit(safe, true);
        assertEquals(expanded.x(), collapsed.x());
        assertEquals(expanded.y(), collapsed.y());
        assertEquals(1f, NavigationPanelLayout.contentScale(new Rect(8, 8, 240, 234)));
    }

    @Test void smallHostLeavesRoomForMapAndFitsAllControls() {
        Rect safe = new Rect(26, 44, 320, 198);
        var panel = NavigationPanelLayout.fit(safe, false);
        assertTrue(panel.w() < safe.w());
        assertEquals(1f, NavigationPanelLayout.contentScale(new Rect(26, 44, 240, 232)));
        assertEquals(196, NavigationPanelLayout.fit(new Rect(26, 44, 268, 172), false).w());
        float scale = NavigationPanelLayout.contentScale(panel);
        assertTrue(scale > 0 && scale <= 1);
        assertTrue(panel.w() / scale >= 240);
        assertTrue((panel.h() - NavigationPanelLayout.HEADER - NavigationPanelLayout.FOOTER) / scale >= 176);
    }

    @Test void dragKeepsGrabPointAndClampsAtEveryEdge() {
        Rect safe = new Rect(26, 44, 668, 382);
        var position = new NavigationPanelLayout.Position();
        position.grab(position.bounds(safe, false), 90.5, 54.5);
        position.move(safe, false, 210.5, 74.5);
        assertEquals(new Rect(146, 64, 320, 354), position.bounds(safe, false));
        position.move(safe, false, 900, 900);
        var right = position.bounds(safe, false);
        assertEquals(safe.right(), right.right());
        assertEquals(safe.bottom(), right.bottom());
        assertEquals(-346, NavigationPanelLayout.mapInset(right, 720));
        position.move(safe, false, -200, -200);
        position.release();
        position.move(safe, false, 310, 98);
        assertEquals(NavigationPanelLayout.fit(safe, false), position.bounds(safe, false));
        assertEquals(346, NavigationPanelLayout.mapInset(position.bounds(safe, false), 720));
    }

    @Test void foldedDragAndResizeKeepButtonsReachable() {
        Rect safe = new Rect(8, 8, 678, 434);
        var position = new NavigationPanelLayout.Position();
        position.grab(position.bounds(safe, true), 28, 20);
        position.move(safe, true, 700, 450);
        position.release();
        assertEquals(safe.bottom(), position.bounds(safe, true).bottom());
        for (Rect host : new Rect[] {safe, new Rect(26, 44, 268, 172), new Rect(3, 4, 178, 182)}) {
            var expanded = position.bounds(host, false);
            assertTrue(expanded.right() <= host.right() && expanded.bottom() <= host.bottom());
            assertTrue(expanded.x() >= host.x() && expanded.y() >= host.y());
        }
    }
    @Test void narrowXaeroKeepsVerticalMapControlsOutOfDragArea() {
        var host = compute(Host.XAERO, Dock.TOP_RIGHT, 450, 300, 92, 110, 180, 63, 60);
        assertFalse(host.dockHorizontal());
        assertFalse(NavigationPanelLayout.viewport(host).intersects(host.dockArea()));
    }
}
