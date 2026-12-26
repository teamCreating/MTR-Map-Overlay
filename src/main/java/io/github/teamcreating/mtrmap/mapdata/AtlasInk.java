package io.github.teamcreating.mtrmap.mapdata;

import java.util.List;

/** Vellum palette and distance-based hatching for the book. All geometry stays in world space. */
public final class AtlasInk {
    public static final int INK = 0x482314, OAK = 0x784329, PAPER = 0xF7DFAB, GOLD = 0xD99334;

    private AtlasInk() {}

    /** Limit the pigment range while retaining each route's hue on light paper. */
    public static int pigment(int color) {
        int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        return ((42 + r * 57 / 100) << 16) | ((22 + g * 50 / 100) << 8) | (13 + b * 48 / 100);
    }

    static void sleepers(List<PlanarMapScene.Quad> result, MapTrack track, TrackPatternLayout.Placement pattern,
            double halfWidth, double scale, double left, double top, double right, double bottom) {
        // At overview zoom the hatching would compete with station dots.
        if (scale < .20) return;
        double step = Math.max(2.5, 6 / scale);
        double half = halfWidth + 1.45 / scale, thickness = Math.max(.20, .48 / scale);
        double[] range = new double[2];
        for (int i = 1; i < track.points.size(); i++) {
            double[] a = track.points.get(i - 1), b = track.points.get(i);
            if (!RouteRibbonGeometry.clip(a, b, left - half, top - half, right + half, bottom + half, range)) continue;
            double length = track.distances[i] - track.distances[i - 1];
            double dx = b[0] - a[0], dz = b[1] - a[1], norm = Math.hypot(dx, dz);
            if (norm < 1e-7 || length < 1e-7) continue;
            double start = track.distances[i - 1];
            double phase = pattern.reversed() ? track.length() + pattern.distance() : -pattern.distance();
            double first = Math.ceil((start + range[0] * length - phase) / step - .5);
            double ux = dx / norm, uz = dz / norm;
            double sx = ux * thickness, sz = uz * thickness, nx = -uz * half, nz = ux * half;
            for (double d = phase + (first + .5) * step; d < start + range[1] * length && d + step > d; d += step) {
                double f = (d - start) / length;
                double x = a[0] + f * dx, z = a[1] + f * dz;
                result.add(new PlanarMapScene.Quad(x + nx - sx, z + nz - sz, x + nx + sx, z + nz + sz,
                        x - nx + sx, z - nz + sz, x - nx - sx, z - nz - sz, OAK, (int) (255 * track.opacity()), null));
            }
        }
    }
}
