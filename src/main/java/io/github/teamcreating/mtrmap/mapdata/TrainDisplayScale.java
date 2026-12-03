package io.github.teamcreating.mtrmap.mapdata;

/** Shared by early allocation culling and both hosts' symbol geometry. */
public final class TrainDisplayScale {
    private static final double CARRIAGE_MIN_PIXELS_PER_BLOCK = 0.75;

    private TrainDisplayScale() {}

    public static boolean marker(double pixelsPerBlock) {
        return pixelsPerBlock < CARRIAGE_MIN_PIXELS_PER_BLOCK;
    }
}
