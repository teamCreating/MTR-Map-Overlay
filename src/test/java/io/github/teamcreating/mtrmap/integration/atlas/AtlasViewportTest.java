package io.github.teamcreating.mtrmap.integration.atlas;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AtlasViewportTest {
    @Test void pansZoomsAndClipsInScreenSpace() {
        for (double scale : new double[] {0.03125, 0.4, 1, 16}) {
            var v = new AtlasViewport(-125.75, 300.25, scale, 30, 25, 560, 340);
            assertEquals(-342.25, v.worldX(v.x(-342.25, 137)), 1e-8);
            assertEquals(137, v.worldZ(v.y(-342.25, 137)), 1e-8);
            assertTrue(v.contains(30, 25));
            assertFalse(v.contains(29, 150));
            assertFalse(v.contains(560, 200));
            assertFalse(v.contains(130, 340));
        }
    }

    @Test void rejectsSingularAndEmptyViews() {
        assertThrows(IllegalArgumentException.class, () -> new AtlasViewport(0, 0, 0, 0, 0, 320, 240));
        assertThrows(IllegalArgumentException.class, () -> new AtlasViewport(0, 0, 1, 5, 5, 5, 5));
    }

    @Test void bookmarkFollowsPinsWithoutCoveringScrollArrows() {
        var slot = AtlasViewport.Bookmark.place(32, 45, 24, 18, 2, 4, 138, 16);
        assertEquals(32, slot.x());
        assertEquals(125, slot.y());
        var full = AtlasViewport.Bookmark.place(32, 45, 24, 18, 2, 10, 138, 16);
        assertTrue(full.y() + full.height() <= 45 - 16);
        var compact = AtlasViewport.Bookmark.place(12, 20, 24, 18, 2, 12, 138, 16);
        assertTrue(compact.x() >= 12 + 24 && compact.y() >= 0);
    }
}
