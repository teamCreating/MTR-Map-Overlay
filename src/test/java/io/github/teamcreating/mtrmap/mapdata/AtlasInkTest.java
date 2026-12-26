package io.github.teamcreating.mtrmap.mapdata;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class AtlasInkTest {
    private static final MapTrack TRACK = new MapTrack("test", List.of(new double[]{0, 0}, new double[]{100, 0}));
    private static final MapCar CAR = new MapCar(1, 0, 1, true, "model", "route", "destination", 0xFF0000,
            new MapVertex(1.5, 0, 10), new MapVertex(1.5, 0, -10),
            new MapVertex(-1.5, 0, -10), new MapVertex(-1.5, 0, 10));

    private static PlanarMapScene scene(PlanarMapCache cache, boolean tracks, double scale) {
        return cache.get(TRACK, List.of(TRACK), Map.of(), Map.of(), List.of(CAR), tracks, false, scale, -20, -20, 110, 20);
    }

    @Test void inkIsConfinedToBookAndKeepsThePickHull() {
        var book = scene(new PlanarMapCache(500, PlanarMapCache.Style.ANTIQUE), true, 1);
        var plain = scene(new PlanarMapCache(), true, 1);
        assertTrue(book.carQuadCount() > plain.carQuadCount());
        assertEquals(3, plain.carQuadCount());
        assertTrue(plain.staticQuads().stream().allMatch(q -> q.color() == RailRenderStyle.TRACK_COLOR));
        for (int x = -6; x <= 6; x++) for (int z = -12; z <= 12; z++)
            assertSame(plain.pick(x, z), book.pick(x, z));
        assertNotEquals(AtlasInk.pigment(0xff0000), AtlasInk.pigment(0x00ff00));
    }

    @Test void sleepersRespectZoomAndVisibility() {
        var ink = new PlanarMapCache(500, PlanarMapCache.Style.ANTIQUE);
        var ties = scene(ink, true, 1).staticQuads().stream().filter(q -> q.color() == AtlasInk.OAK).toList();
        assertEquals(17, ties.size());
        assertEquals(6, ties.get(1).x1() - ties.get(0).x1(), .0001);
        assertTrue(scene(ink, false, 1).staticQuads().isEmpty());
        assertFalse(scene(ink, true, .125).staticQuads().stream().anyMatch(q -> q.color() == AtlasInk.OAK));
    }
}
