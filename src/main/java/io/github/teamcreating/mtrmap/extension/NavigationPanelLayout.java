package io.github.teamcreating.mtrmap.extension;

import io.github.teamcreating.mtrmap.extension.OverlayHostLayout.Rect;

/** Keep the map usable alongside the panel, including narrow book pages. */
final class NavigationPanelLayout {
    private NavigationPanelLayout() {}

    static Rect fit(Rect safe, boolean collapsed, boolean board) {
        int width = collapsed ? 128 : board ? 380 : 270;
        int preferred = Math.max(205, safe.w() * (board ? 60 : 44) / 100);
        return new Rect(safe.x(), safe.y(), Math.min(safe.w(), Math.min(width, preferred)),
                Math.min(safe.h(), collapsed ? 20 : 430));
    }
}
