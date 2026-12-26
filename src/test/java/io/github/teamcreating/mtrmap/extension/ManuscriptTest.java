package io.github.teamcreating.mtrmap.extension;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ManuscriptTest {
    @Test void allocatesLongPlatformsWithoutOverlappingTheEta() {
        for (int width = 150; width <= 360; ++width) {
            var standard = PidsBoardModel.columns(width);
            var cols = PidsBoardModel.bookColumns(width, 66, 80, 110);
            assertEquals(standard.eta(), cols.eta());
            assertTrue(cols.destinationWidth() > 0 && cols.lineWidth() > 8);
            assertTrue(cols.destinationWidth() < cols.line());
            assertTrue(cols.line() + cols.lineWidth() < cols.platform());
            assertTrue(cols.platform() + cols.platformWidth() < cols.eta());
            assertTrue(cols.platformWidth() >= standard.platformWidth());
        }
    }

    @Test void shorterDestinationsReleaseSpaceForRouteNames() {
        var cols = PidsBoardModel.bookColumns(282, 65, 76, 76);
        assertTrue(cols.destinationWidth() >= 65);
        assertTrue(cols.lineWidth() >= 76);
        assertTrue(cols.platformWidth() >= 76);
    }

    @Test void bookReservesBothMarginsAndKeepsTheNativeTabPosition() {
        var tab = new OverlayHostLayout.Rect(38, 103, 24, 18);
        var page = new OverlayHostLayout.Rect(64, 35, 512, 320);
        var layout = OverlayHostLayout.book(tab, page, 640, 390, 125, 0);
        assertEquals(tab, layout.dockArea());
        assertFalse(layout.safePanelBounds().intersects(tab));
        assertTrue(layout.safePanelBounds().right() <= page.right());
        assertTrue(layout.statusPill().bottom() <= page.bottom());
    }
}
