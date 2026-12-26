package io.github.teamcreating.mtrmap.integration.surveyor;

import io.github.teamcreating.mtrmap.mapdata.MapLandmark;
import io.github.teamcreating.mtrmap.integration.surveyor.StationProjection.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class StationProjectionTest {
    private final Options enabled = new Options(true, false, false);
    private final Station original = new Station(4, 6, 8, "Central");
    private final Map<String, Station> previous = Map.of("ab", original, "cd", original);
    private final MapLandmark moved = new MapLandmark("station:AB", MapLandmark.Type.STATION, -8, 5, 1,
            "West||西", "", "", true);

    @Test void updatesByStableIdAndDeletesOnlyOnFullSnapshots() {
        var delta = StationProjection.diff(List.of(moved), previous, Set.of(), enabled, true);
        assertEquals(Map.of("ab", new Station(-8, 5, 1, "West · 西")), delta.updates());
        assertEquals(Set.of("cd"), delta.removals());
        assertTrue(StationProjection.diff(List.of(moved), previous, Set.of(), enabled, false).removals().isEmpty());
        assertTrue(StationProjection.diff(List.of(moved), delta.updates(), Set.of(), enabled, true).updates().isEmpty());
    }

    @Test void externalProviderAndVisibilityChangesRetireOwnedCopies() {
        for (Options flags : List.of(new Options(false, true, false), new Options(true, true, true))) {
            var delta = StationProjection.diff(List.of(moved), previous, Set.of(), flags, false);
            assertEquals(previous.keySet(), delta.removals());
            assertTrue(delta.updates().isEmpty());
        }
        var duplicate = StationProjection.diff(List.of(moved), previous, Set.of("ab"), enabled, false);
        assertEquals(Set.of("ab"), duplicate.removals());
        assertTrue(duplicate.updates().isEmpty());
    }

    @Test void excludesPlatformsAndRespectsEmptyStationSetting() {
        var platform = new MapLandmark("platform:12", MapLandmark.Type.PLATFORM, 1, 2, 3, "1", "", "", true);
        var empty = new MapLandmark("station:ab", MapLandmark.Type.STATION, 1, 2, 3, "West", "", "", false);
        var data = List.of(platform, empty);
        assertEquals(Set.of("ab"), StationProjection.diff(data, previous, Set.of(), enabled, false).removals());
        assertEquals(Set.of("ab"), StationProjection.diff(data, previous, Set.of(), new Options(true, true, false), true).updates().keySet());
    }
}
