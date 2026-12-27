package io.github.teamcreating.mtrmap.integration.atlas;

import io.github.teamcreating.mtrmap.mapdata.PlanarMapCache.Style;

/** Both atlases use north-up orthographic coordinates in scaled GUI pixels. */
public record AtlasViewport(double originX, double originY, double scale, int left, int top, int right, int bottom,
                            Bookmark bookmark, Style style) {
    public AtlasViewport(double originX, double originY, double scale, int left, int top, int right, int bottom) {
        this(originX, originY, scale, left, top, right, bottom, null, Style.DEFAULT);
    }

    public record Bookmark(int x, int y, int width, int height) {
        /** Follow the last native bookmark. On a full list sit above the viewport and its scroll arrow. */
        public static Bookmark place(int x, int y, int width, int height, int gap, int count, int viewport, int arrow) {
            int after = count * (height + gap);
            int offset = after + height <= viewport ? after : -height - gap - (after - gap > viewport ? arrow : 0);
            if (y + offset < 0) {
                x = x >= width + gap ? x - width - gap : x + width + gap;
                offset = 0;
            }
            return new Bookmark(Math.max(0, x), Math.max(0, y + offset), width, height);
        }
    }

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
