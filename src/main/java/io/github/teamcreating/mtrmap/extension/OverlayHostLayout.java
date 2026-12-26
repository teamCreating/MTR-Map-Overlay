package io.github.teamcreating.mtrmap.extension;

/** Host-aware safe layout regions for Xaero's World Map and JourneyMap Fullscreen. */
public final class OverlayHostLayout {
    public enum Host { XAERO, JOURNEYMAP, EMBER, ANTIQUE }

    public enum Dock {
        TOP_RIGHT("top_right"),
        LEFT("left");

        public final String key;
        Dock(String key) { this.key = key; }

        public static Dock parse(String key) {
            return "left".equals(key) ? LEFT : TOP_RIGHT;
        }
    }

    public record Rect(int x, int y, int w, int h) {
        public int right() { return x + w; }
        public int bottom() { return y + h; }
        public boolean contains(double px, double py) {
            return px >= x && py >= y && px < x + w && py < y + h;
        }
        public boolean intersects(Rect other) {
            return x < other.right() && right() > other.x && y < other.bottom() && bottom() > other.y;
        }
    }

    public record Layout(Rect dockArea, boolean dockHorizontal, Rect statusPill, Rect focusPill, Rect safePanelBounds) {}

    private OverlayHostLayout() {}

    /** Use the native page boundaries and leave both bookmark columns unobstructed. */
    static Layout book(Rect slot, Rect page, int guiW, int guiH, int statusW, int focusW) {
        int sw = Math.min(statusW, page.w() / 2);
        int fw = Math.min(focusW, page.w());
        Rect status = new Rect(page.x() + 4, page.bottom() - 19, sw, 15);
        Rect focus = new Rect((guiW - fw) / 2, Math.max(3, page.y() - 20), fw, 16);
        Rect safe = page.w() >= 184 && page.h() >= 190
                ? new Rect(page.x() + 3, page.y() + 4, page.w() - 6, page.h() - 8)
                : new Rect(slot.right() + 3, 4, guiW - slot.right() - 7, guiH - 8);
        return new Layout(slot, false, status, focus, safe);
    }

    public static Layout compute(Host host, Dock dock, int guiW, int guiH,
                                 int statusW, int focusW, int dockHorizW, int dockVertW, int dockVertH) {
        if (host == Host.JOURNEYMAP) {
            Rect dockArea = new Rect(Math.max(4, guiW - 34), Math.max(48, guiH / 2 - 36), 28, 72);
            int statusMaxW = Math.max(72, Math.min(220, guiW / 2 - 20));
            int sw = Math.min(Math.max(40, statusW), statusMaxW);
            Rect statusPill = new Rect(6, Math.max(48, guiH - 46), sw, 15);
            int focusMaxW = Math.max(100, guiW - 96);
            int fw = Math.min(Math.max(60, focusW), focusMaxW);
            Rect focusPill = new Rect(Math.max(4, (guiW - fw) / 2), 46, fw, 16);
            int left = 30;
            int right = Math.max(left + 160, guiW - 36);
            int top = 48;
            int bottom = Math.max(top + 80, guiH - 34);
            return new Layout(dockArea, false, statusPill, focusPill, new Rect(left, top, right - left, bottom - top));
        }

        if (host == Host.EMBER || host == Host.ANTIQUE) {
            int inset = host == Host.EMBER ? 34 : 24;
            boolean horizontal = dock == Dock.TOP_RIGHT && guiW >= dockHorizW + 2 * inset;
            // Ember displays coordinates and biome at the top center on compact windows.
            int dockY = host == Host.EMBER && guiW / 2 - inset - dockHorizW < 72 ? 34 : 5;
            Rect controls = horizontal ? new Rect(guiW - inset - dockHorizW, dockY, dockHorizW, 20)
                    : new Rect(dock == Dock.LEFT ? inset : guiW - inset - dockVertW, 36, dockVertW, dockVertH);
            int sw = Math.min(statusW, Math.max(72, guiW / 2 - inset));
            int fw = Math.min(focusW, Math.max(60, guiW - 2 * inset));
            return new Layout(controls, horizontal, new Rect(inset, guiH - 40, sw, 15),
                    new Rect((guiW - fw) / 2, horizontal ? dockY + 24 : 6, fw, 16),
                    new Rect(inset, horizontal ? dockY + 23 : 28, guiW - 2 * inset, guiH - (horizontal ? dockY + 50 : 55)));
        }

        // XAERO
        boolean horizontal = false;
        Rect dockArea;
        if (dock == Dock.LEFT) {
            dockArea = new Rect(5, 60, dockVertW, dockVertH);
        } else {
            int coordRight = guiW / 2 + 74;
            int compassLeft = guiW - 44;
            if (compassLeft - coordRight >= dockHorizW) {
                horizontal = true;
                dockArea = new Rect(compassLeft - dockHorizW, 5, dockHorizW, 20);
            } else {
                dockArea = new Rect(Math.max(4, guiW - 24 - dockVertW), 44, dockVertW, dockVertH);
            }
        }

        int statusMaxW = Math.max(72, guiW / 2 - 36 - 26);
        int sw = Math.min(Math.max(40, statusW), statusMaxW);
        Rect statusPill = new Rect(26, Math.max(26, guiH - 19), sw, 15);

        int focusMaxW = Math.max(100, guiW - 92);
        int fw = Math.min(Math.max(60, focusW), focusMaxW);
        Rect focusPill = new Rect(Math.max(4, (guiW - fw) / 2), 26, fw, 16);

        int left = dock == Dock.LEFT ? Math.max(26, dockVertW + 10) : 26;
        int right = Math.max(left + 160, guiW - 26);
        int top = 44;
        int bottom = Math.max(top + 80, guiH - 24);
        return new Layout(dockArea, horizontal, statusPill, focusPill, new Rect(left, top, right - left, bottom - top));
    }
}
