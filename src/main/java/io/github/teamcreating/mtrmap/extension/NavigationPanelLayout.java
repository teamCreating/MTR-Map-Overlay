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

    // Only the host viewport and an explicit collapse may move the controls.
    static Rect fit(Rect safe, boolean collapsed) {
        int preferred = Math.clamp(safe.w() * 48 / 100, 240, 320);
        int width = collapsed ? 144 : Math.min(preferred, Math.max(180, safe.w() - 72));
        return new Rect(safe.x(), safe.y(), Math.min(safe.w(), width),
                Math.min(safe.h(), collapsed ? HEADER : 430));
    }

    static float contentScale(Rect panel) {
        int height = Math.max(1, panel.h() - HEADER - FOOTER);
        return Math.min(1f, Math.min(panel.w() / 240f, height / 176f));
    }
}
