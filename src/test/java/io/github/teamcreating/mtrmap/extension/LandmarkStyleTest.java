package io.github.teamcreating.mtrmap.extension;

import io.github.teamcreating.mtrmap.api.MtrMapApi.Catalog;
import io.github.teamcreating.mtrmap.api.MtrMapApi.Route;
import io.github.teamcreating.mtrmap.api.MtrMapApi.Status;
import io.github.teamcreating.mtrmap.api.MtrMapApi.WorldRef;
import io.github.teamcreating.mtrmap.mapdata.MapDataCache;
import io.github.teamcreating.mtrmap.mapdata.MapLandmark;
import io.github.teamcreating.mtrmap.mapdata.MapRoute;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LandmarkStyleTest {

    @Test
    void zoomScalingIsMonotonicClampedAndOrderedByImportance() {
        double[] scales = {0.05, 0.08, 0.18, 0.45, 0.80, 1.50, 3.00, 4.00};
        for (int i = 1; i < scales.length; i++) {
            assertTrue(LandmarkStyle.stationRadius(scales[i], 1, true, false)
                    >= LandmarkStyle.stationRadius(scales[i - 1], 1, true, false));
            assertTrue(LandmarkStyle.depotRadius(scales[i], false)
                    >= LandmarkStyle.depotRadius(scales[i - 1], false));
        }

        // Clamped below 0.08 and above 3.0
        assertEquals(LandmarkStyle.baseStationRadius(0.08), LandmarkStyle.baseStationRadius(0.02), 1e-6);
        assertEquals(LandmarkStyle.baseStationRadius(3.0), LandmarkStyle.baseStationRadius(6.0), 1e-6);
        assertEquals(2.75, LandmarkStyle.stationRadius(0.08, 1, true, false), 1e-4);
        assertEquals(7.50, LandmarkStyle.stationRadius(3.00, 1, true, false), 1e-4);

        // Interchange > single-line > empty; highlighted > unhighlighted
        double empty = LandmarkStyle.stationRadius(1.0, 0, false, false);
        double single = LandmarkStyle.stationRadius(1.0, 1, true, false);
        double interchange = LandmarkStyle.stationRadius(1.0, 3, true, false);
        double highlighted = LandmarkStyle.stationRadius(1.0, 1, true, true);
        assertTrue(empty < single);
        assertTrue(single < interchange);
        assertTrue(single < highlighted);

        // Micro-dot LOD threshold
        assertTrue(LandmarkStyle.isStationMicroDot(0.17));
        assertFalse(LandmarkStyle.isStationMicroDot(0.18));
    }

    @Test
    void platformAlphaBadgeAndOcclusionRulesWorkAcrossZooms() {
        assertEquals(0.0, LandmarkStyle.platformAlpha(0.49), 1e-6);
        assertEquals(0.0, LandmarkStyle.platformAlpha(0.50), 1e-6);
        assertEquals(0.5, LandmarkStyle.platformAlpha(0.625), 1e-6);
        assertEquals(1.0, LandmarkStyle.platformAlpha(0.75), 1e-6);
        assertEquals(1.0, LandmarkStyle.platformAlpha(2.0), 1e-6);

        assertTrue(LandmarkStyle.platformRadius(2.5, false) > LandmarkStyle.platformRadius(0.50, false));
        assertTrue(LandmarkStyle.platformRadius(1.2, true) > LandmarkStyle.platformRadius(1.2, false));

        MapLandmark shortPlatform = new MapLandmark("platform:1", MapLandmark.Type.PLATFORM, 0, 64, 0,
                "滨海|Binhai", " 1 ", "2号线|Line 2", true);
        MapLandmark pipePlatform = new MapLandmark("platform:2", MapLandmark.Type.PLATFORM, 0, 64, 0,
                "A", "P|1", "Line 1", true);
        MapLandmark longPlatform = new MapLandmark("platform:3", MapLandmark.Type.PLATFORM, 0, 64, 0,
                "A", "Platform 1", "Line 1", true);
        MapLandmark station = new MapLandmark("station:1", MapLandmark.Type.STATION, 0, 64, 0,
                "滨海|Binhai", "滨海", "2号线|Line 2", true);

        assertEquals("", LandmarkStyle.platformBadgeText(shortPlatform, 1.49));
        assertEquals("1", LandmarkStyle.platformBadgeText(shortPlatform, 1.50));
        assertEquals("P 1", LandmarkStyle.platformBadgeText(pipePlatform, 2.00));
        assertEquals("", LandmarkStyle.platformBadgeText(longPlatform, 2.50));
        assertEquals("", LandmarkStyle.platformBadgeText(station, 2.50));

        List<LandmarkStyle.StationFootprint> stations = List.of(new LandmarkStyle.StationFootprint(100, 100, 6.0));
        assertTrue(LandmarkStyle.isPlatformOccludedByStation(103, 104, stations)); // dist 5 < 6 + 1.5
        assertFalse(LandmarkStyle.isPlatformOccludedByStation(108, 100, stations)); // dist 8 >= 7.5
    }

    @Test
    void depotAlphaHitRadiusAndPriorityFollowSpec() {
        assertEquals(0.0, LandmarkStyle.depotAlpha(0.15), 1e-6);
        assertEquals(0.0, LandmarkStyle.depotAlpha(0.16), 1e-6);
        assertEquals(0.5, LandmarkStyle.depotAlpha(0.22), 1e-6);
        assertEquals(1.0, LandmarkStyle.depotAlpha(0.28), 1e-6);

        assertEquals(6.5, LandmarkStyle.hitRadius(2.75), 1e-6);
        assertEquals(10.0, LandmarkStyle.hitRadius(7.5), 1e-6);

        MapLandmark depot = new MapLandmark("depot:1", MapLandmark.Type.DEPOT, 0, 0, 0, "D", "D", "", true);
        MapLandmark platform = new MapLandmark("platform:1", MapLandmark.Type.PLATFORM, 0, 0, 0, "S", "1", "R", true);
        MapLandmark emptyStation = new MapLandmark("station:0", MapLandmark.Type.STATION, 0, 0, 0, "S0", "S0", "", false);
        MapLandmark singleStation = new MapLandmark("station:1", MapLandmark.Type.STATION, 0, 0, 0, "S1", "S1", "R1", true);
        MapLandmark hubStation = new MapLandmark("station:2", MapLandmark.Type.STATION, 0, 0, 0, "S2", "S2", "R1, R2", true);

        int pDepot = LandmarkStyle.drawPriority(depot, 0, false);
        int pPlatform = LandmarkStyle.drawPriority(platform, 1, false);
        int pEmpty = LandmarkStyle.drawPriority(emptyStation, 0, false);
        int pSingle = LandmarkStyle.drawPriority(singleStation, 1, false);
        int pHub = LandmarkStyle.drawPriority(hubStation, 2, false);
        int pHighlightedDepot = LandmarkStyle.drawPriority(depot, 0, true);

        assertTrue(pDepot < pPlatform);
        assertTrue(pPlatform < pEmpty);
        assertTrue(pEmpty < pSingle);
        assertTrue(pSingle < pHub);
        assertTrue(pHub < pHighlightedDepot);
    }

    @Test
    void routeColorIndexResolvesNamesLiftsDarkColorsAndCapsAtFour() {
        List<MapRoute> routes = List.of(
                MapRoute.ofStops("r1", "2号线|Line 2||甘地→南苑", 0xD9383A, false, List.of()),
                MapRoute.ofStops("r2", "Midnight Loop", 0x05070A, false, List.of()),
                MapRoute.ofStops("r3", "Blue|Express", 0x2F7CF6, false, List.of()),
                MapRoute.ofStops("r4", "Green", 0x2FA84F, false, List.of()),
                MapRoute.ofStops("r5", "Orange", 0xF59E0B, false, List.of())
        );
        MapDataCache.DimensionData data = new MapDataCache.DimensionData("minecraft/overworld", routes, List.of(), List.of(), 1);
        Catalog catalog = new Catalog(new WorldRef(UUID.randomUUID(), "minecraft:overworld"), 1, 1, Status.READY,
                List.of(), List.of(),
                List.of(new Route("r6", "Gold||Eastbound", "", 0xEAB308, "NORMAL", List.of(), List.of())));

        LandmarkStyle.RouteColorIndex index = LandmarkStyle.RouteColorIndex.build(data, catalog);

        assertEquals(0xD9383A, index.resolveRouteColor("2号线 Line 2  甘地→南苑"));
        assertEquals(0xD9383A, index.resolveRouteColor("2号线 Line 2 → Terminus"));
        assertEquals(0xEAB308, index.resolveRouteColor(MtrNameFormat.format("Gold||Westbound")));

        MapLandmark multi = new MapLandmark("station:1", MapLandmark.Type.STATION, 0, 0, 0, "Hub", "Hub",
                "Midnight Loop, Midnight Loop, 2号线|Line 2, Blue|Express, Green, Orange", true);
        int[] resolved = index.distinctRouteColors(multi);
        assertEquals(4, resolved.length);
        // Dark color 0x05070A should be lifted above 0.08 luminance for dark casing contrast
        assertTrue(resolved[0] != 0x05070A);
        assertTrue(LandmarkStyle.relativeLuminance(resolved[0]) > LandmarkStyle.relativeLuminance(0x05070A));

        assertTrue(LandmarkStyle.isBrightColor(0xF6E05E));
        assertFalse(LandmarkStyle.isBrightColor(0x1E3A8A));
    }
}
