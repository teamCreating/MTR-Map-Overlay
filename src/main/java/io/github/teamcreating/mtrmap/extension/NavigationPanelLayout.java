package io.github.teamcreating.mtrmap.extension;

import io.github.teamcreating.mtrmap.extension.OverlayHostLayout.Rect;
import io.github.teamcreating.mtrmap.extension.OverlayHostLayout.Host;
import java.util.Set;

/** Keep the map usable alongside the panel, including narrow book pages. */
final class NavigationPanelLayout {
    private NavigationPanelLayout() {}

    static Host preferredHost(Host recent, Set<Host> installed) {
        if (recent != null && installed.contains(recent)) return recent;
        for (Host host : Host.values()) if (installed.contains(host)) return host;
        return null;
    }

    static final int HEADER = 24, FOOTER = 30;

    static Rect viewport(OverlayHostLayout.Layout layout) {
        Rect safe = layout.safePanelBounds();
        Rect dock = layout.dockArea();
        if (layout.dockHorizontal() || !safe.intersects(dock)) return safe;
        int left = dock.x() <= safe.x() ? dock.right() + 4 : safe.x();
        int right = dock.right() >= safe.right() ? dock.x() - 4 : safe.right();
        return right - left >= 144 ? new Rect(left, safe.y(), right - left, safe.h()) : safe;
    }

    // Leave vertical travel where it won't force text below its native scale.
    static Rect fit(Rect safe, boolean collapsed) {
        int preferred = Math.clamp(safe.w() * 48 / 100, 240, 320);
        int width = collapsed ? 144 : Math.min(preferred, Math.max(180, safe.w() - 72));
        return new Rect(safe.x(), safe.y(), Math.min(safe.w(), width),
                Math.min(safe.h(), collapsed ? HEADER : Math.clamp(safe.h() - 28, HEADER + FOOTER + 176, 430)));
    }

    /** Offsets belong to the open map. Keep the grab point when the pointer crosses an edge. */
    static final class Position {
        private int offsetX, offsetY;
        private double grabX, grabY;
        private boolean dragging;

        Rect bounds(Rect safe, boolean collapsed) {
            Rect size = fit(safe, collapsed);
            return new Rect(safe.x() + Math.min(offsetX, safe.w() - size.w()),
                    safe.y() + Math.min(offsetY, safe.h() - size.h()), size.w(), size.h());
        }

        void grab(Rect panel, double x, double y) {
            grabX = x - panel.x();
            grabY = y - panel.y();
            dragging = true;
        }

        boolean dragging() { return dragging; }

        void move(Rect safe, boolean collapsed, double x, double y) {
            if (!dragging) return;
            Rect size = fit(safe, collapsed);
            offsetX = Math.clamp(Math.round(x - grabX - safe.x()), 0, safe.w() - size.w());
            offsetY = Math.clamp(Math.round(y - grabY - safe.y()), 0, safe.h() - size.h());
        }

        void release() { dragging = false; }
    }

    // A positive inset reserves the left side, a negative one the right.
    static int mapInset(Rect panel, int screenWidth) {
        return panel.right() <= screenWidth - panel.x() ? panel.right() : panel.x() - screenWidth;
    }

    static float contentScale(Rect panel) {
        int height = Math.max(1, panel.h() - HEADER - FOOTER);
        return Math.min(1f, Math.min(panel.w() / 240f, height / 176f));
    }
}
