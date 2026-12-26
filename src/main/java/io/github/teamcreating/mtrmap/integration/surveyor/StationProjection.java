package io.github.teamcreating.mtrmap.integration.surveyor;

import io.github.teamcreating.mtrmap.extension.MtrNameFormat;
import io.github.teamcreating.mtrmap.mapdata.MapLandmark;
import java.util.*;

/** Stable keys survive renames and moves. Nearby data cannot prove that distant stations were deleted. */
final class StationProjection {
    record Station(int x, int y, int z, String name) {}
    record Options(boolean enabled, boolean emptyStations, boolean peer) {}
    record Changes(Map<String, Station> updates, Set<String> removals) {}

    static Changes diff(Collection<MapLandmark> source, Map<String, Station> existing, Set<String> supplied,
                        Options options, boolean full) {
        Map<String, Station> updates = new LinkedHashMap<>();
        Set<String> removals = new HashSet<>();
        if (full || !options.enabled || options.peer) removals.addAll(existing.keySet());
        for (var id : supplied) if (existing.containsKey(id)) removals.add(id);
        if (options.enabled && !options.peer) {
            for (var mark : source) {
                if (mark.type() != MapLandmark.Type.STATION || !mark.id().startsWith("station:")) continue;
                String id = mark.id().substring("station:".length()).toLowerCase(Locale.ROOT);
                if (id.isEmpty() || supplied.contains(id)) continue;
                if (!options.emptyStations && !mark.hasRoutes()) {
                    if (existing.containsKey(id)) removals.add(id);
                    continue;
                }
                removals.remove(id);
                var station = new Station(mark.x(), mark.y(), mark.z(), MtrNameFormat.formatOrDash(mark.name()));
                if (!station.equals(existing.get(id))) updates.put(id, station);
            }
        }
        return new Changes(updates, removals);
    }

    private StationProjection() {}
}
