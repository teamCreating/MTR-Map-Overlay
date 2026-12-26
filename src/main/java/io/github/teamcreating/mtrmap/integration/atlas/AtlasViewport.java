package io.github.teamcreating.mtrmap.integration.atlas;

/** Both atlases use north-up orthographic coordinates in scaled GUI pixels. */
public record AtlasViewport(double originX, double originY, double scale, int left, int top, int right, int bottom) {
    public AtlasViewport {
        if (!Double.isFinite(originX) || !Double.isFinite(originY) || !Double.isFinite(scale)
                || scale <= 0 || right <= left || bottom <= top) throw new IllegalArgumentException("Invalid map viewport");
    }

    public double x(double x, double z) { return originX + scale * x; }
    public double y(double x, double z) { return originY + scale * z; }
    public double worldX(double x) { return (x - originX) / scale; }
    public double worldZ(double y) { return (y - originY) / scale; }
    public boolean contains(double x, double y) {
        return x >= left && x < right && y >= top && y < bottom;
    }
}
