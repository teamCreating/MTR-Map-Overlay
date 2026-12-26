package io.github.teamcreating.mtrmap.extension;

import io.github.teamcreating.mtrmap.extension.OverlayHostLayout.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OverlayHostLayoutTest {
    @Test void atlasControlsAvoidMapReadoutAndBottomToolbar() {
        for (int width : new int[]{320, 427, 512, 640, 960}) {
            for (Dock dock : Dock.values()) {
                var layout = OverlayHostLayout.compute(Host.EMBER, dock, width, 240, 120, 140, 194, 68, 68);
                assertFalse(layout.dockArea().intersects(new Rect(width / 2 - 72, 0, 144, 32)));
                assertFalse(layout.dockArea().intersects(layout.focusPill()));
                assertFalse(layout.statusPill().intersects(new Rect(0, 216, width, 24)));
                assertTrue(layout.dockArea().right() <= width);
            }
        }
    }

    @Test
    void xaeroLayoutNeverCollidesWithHostControlsOrHowToGoMapDisplayAcrossResolutions() {
        int[][] viewports = {{427, 240}, {512, 309}, {640, 360}, {960, 540}};
        for (int[] vp : viewports) {
            int w = vp[0], h = vp[1];
            var layout = OverlayHostLayout.compute(Host.XAERO, Dock.TOP_RIGHT, w, h, 140, 150, 194, 68, 68);

            // Xaero gear (0..30, 0..30), Create toggle (3..29, 30..48), HowToGo Map display (34..148, 0..85)
            Rect xaeroGear = new Rect(0, 0, 30, 30);
            Rect createToggle = new Rect(3, 30, 26, 18);
            Rect howToGoDisplay = new Rect(34, 0, 114, 85);
            Rect xaeroCompass = new Rect(w - 42, 0, 42, 42);
            Rect xaeroBottomLeftMenu = new Rect(0, h - 22, 22, 22);
            Rect xaeroBottomZoom = new Rect(w / 2 - 34, h - 16, 68, 16);
            Rect xaeroRightRail = new Rect(w - 20, h - 160, 20, 160);

            assertFalse(layout.dockArea().intersects(xaeroGear), "dock hits gear at " + w + "x" + h);
            assertFalse(layout.dockArea().intersects(createToggle), "dock hits create at " + w + "x" + h);
            assertFalse(layout.dockArea().intersects(howToGoDisplay), "dock hits Map display at " + w + "x" + h);
            assertFalse(layout.dockArea().intersects(xaeroCompass), "dock hits compass at " + w + "x" + h);
            assertFalse(layout.dockArea().intersects(xaeroRightRail), "dock hits right rail at " + w + "x" + h);

            assertFalse(layout.statusPill().intersects(xaeroBottomLeftMenu), "status hits ≡ at " + w + "x" + h);
            assertFalse(layout.statusPill().intersects(xaeroBottomZoom), "status hits zoom at " + w + "x" + h);

            assertFalse(layout.focusPill().intersects(layout.dockArea()), "focus hits dock at " + w + "x" + h);
            assertFalse(layout.focusPill().intersects(xaeroCompass), "focus hits compass at " + w + "x" + h);
        }
    }

    @Test
    void journeymapLayoutClearsUiThemeBottomToolbarAndRightRail() {
        int[][] viewports = {{427, 240}, {640, 360}, {960, 540}};
        for (int[] vp : viewports) {
            int w = vp[0], h = vp[1];
            var layout = OverlayHostLayout.compute(Host.JOURNEYMAP, Dock.TOP_RIGHT, w, h, 140, 150, 194, 68, 68);
            Rect jmUiTheme = new Rect(0, h - 28, 92, 28);
            Rect jmBottomToolbar = new Rect(w / 2 - 120, h - 28, 240, 28);
            Rect jmTopBar = new Rect(0, 0, w, 44);
            assertFalse(layout.statusPill().intersects(jmUiTheme), "JM status hits UI Theme at " + w + "x" + h);
            assertFalse(layout.statusPill().intersects(jmBottomToolbar), "JM status hits bottom toolbar at " + w + "x" + h);
            assertFalse(layout.focusPill().intersects(jmTopBar), "JM focus hits top bar at " + w + "x" + h);
            assertFalse(layout.focusPill().intersects(layout.statusPill()), "JM focus hits status at " + w + "x" + h);
        }
    }
}
