package io.github.teamcreating.mtrmap.extension;

import io.github.teamcreating.mtrmap.api.MtrMapApi.*;
import java.util.*;

/** Presentation of native snapshots only. No scheduling, prediction or deviation arithmetic. */
public final class PidsBoardModel {
    public enum Eta { MINUTES, SECONDS, ARRIVED, MISSING }
    public record Row(String routeId, String route, int color, String destination, String platform,
                      Eta eta, long value, boolean scheduled, boolean terminating) {}
    public record Columns(int destination, int destinationWidth, int line, int lineWidth, int platform, int platformWidth, int eta, int etaWidth) {}
    private PidsBoardModel() {}

    public static Columns columns(int width) {
        if (width < 150) throw new IllegalArgumentException("PIDS requires 150 content pixels");
        int gutter = 6;
        int time = Math.max(44, Math.min(52, (int) Math.round(width * 0.16)));
        int platform = Math.max(36, Math.min(54, (int) Math.round(width * 0.17)));
        int flexible = width - time - platform - 3 * gutter;
        int destination = (int) Math.round(flexible * 0.52);
        int line = flexible - destination;
        return new Columns(0, destination, destination + gutter, line,
                destination + line + 2 * gutter, platform, width - time, time);
    }

    /** Fit the paper ledger to its measured labels, preserving three gutters and a fixed ETA column. */
    static Columns bookColumns(int width, int destination, int line, int platform) {
        var base = columns(width);
        int extra = Math.min(Math.max(0, platform - base.platformWidth()), Math.max(0, width / 3 - base.platformWidth()));
        int total = base.destinationWidth() + base.lineWidth() - extra;
        int dest = base.destinationWidth() - (extra + 1) / 2;
        if (dest > destination && total - dest < line) dest = Math.max(destination, total - line);
        else if (dest < destination && total - dest > line) dest = Math.min(destination, total - line);
        dest = Math.max(total / 3, Math.min(total * 2 / 3, dest));
        return new Columns(0, dest, dest + 6, total - dest, base.platform() - extra,
                base.platformWidth() + extra, base.eta(), base.etaWidth());
    }

    public static List<Row> rows(Board board, long now) {
        return rows(board, now, Map.of());
    }

    public static List<Row> rows(Board board, long now, Map<String, String> routeDestinations) {
        if (board == null) return List.of();
        var grouped = new HashMap<String, List<Arrival>>();
        for (var a : board.arrivals()) if (a.departureAt() >= now)
            grouped.computeIfAbsent(a.routeId() + ":" + a.platformId(), ignored -> new ArrayList<>()).add(a);
        var result = new ArrayList<Row>();
        for (var service : board.services().stream().sorted(Comparator.comparing(Service::routeName).thenComparing(Service::routeId).thenComparing(Service::platformId)).toList()) {
            var arrivals = grouped.getOrDefault(service.routeId() + ":" + service.platformId(), List.of());
            if (arrivals.isEmpty()) {
                String fallbackDest = routeDestinations == null ? "" : routeDestinations.getOrDefault(service.routeId(), "");
                result.add(new Row(service.routeId(), service.routeName(), service.color(),
                        fallbackDest.isBlank() ? "—" : fallbackDest, service.platformName(), Eta.MISSING, 0, false, false));
            } else for (var a : arrivals) {
                long seconds = Math.max(0, (a.arrivalAt() - now + 999) / 1000);
                var eta = seconds == 0 ? Eta.ARRIVED : seconds < 60 ? Eta.SECONDS : Eta.MINUTES;
                result.add(new Row(a.routeId(), a.routeName(), a.color(), a.destination(), a.platformName(), eta,
                        eta == Eta.MINUTES ? seconds / 60 : seconds, !a.realtime(), a.terminating()));
            }
        }
        return List.copyOf(result);
    }
}
