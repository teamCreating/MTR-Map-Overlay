package io.github.teamcreating.mtrmap.navigation.client.ui.theme;

/**
 * Semantic design tokens for the modern Transit Signage + PIDS UI.
 * Color is reserved for MTR lines, live statuses, and primary actions.
 */
public final class UiTokens {
    private UiTokens() {}

    // Surfaces
    public static final int SCRIM             = 0x86090410;
    public static final int SHELL_BG          = io.github.teamcreating.mtrmap.extension.OverlayTheme.PANEL;
    public static final int RAIL_BG           = 0xFF160F21;
    public static final int SURFACE           = 0xFF120E1C;
    public static final int SURFACE_HOVER     = io.github.teamcreating.mtrmap.extension.OverlayTheme.HOVER;
    public static final int SURFACE_ELEVATED  = 0xFF221A2F;
    public static final int SURFACE_SELECTED  = 0xFF322445;
    public static final int INSET             = 0xFF0D0913;
    public static final int DRAWER_BG         = 0xFF160F21;
    public static final int HUD_BG            = 0xC4100C18;
    public static final int HUD_HEADER        = 0x883E285B;
    public static final int HUD_BORDER        = 0xC47B57B8;

    // Borders
    public static final int BORDER_SUBTLE     = 0xFF564963;
    public static final int BORDER_DEFAULT    = io.github.teamcreating.mtrmap.extension.OverlayTheme.EDGE;
    public static final int BORDER_FOCUS      = 0xFFEBCCFF;
    public static final int BORDER_SELECTED   = 0xFFB48DEB;

    // Typography
    public static final int TEXT_PRIMARY      = 0xFFF0F0F0;
    public static final int TEXT_SECONDARY    = io.github.teamcreating.mtrmap.extension.OverlayTheme.TEXT;
    public static final int TEXT_MUTED        = 0xFFC6BDD3;
    public static final int TEXT_DISABLED     = io.github.teamcreating.mtrmap.extension.OverlayTheme.DISABLED;

    // Accents & Status
    public static final int PRIMARY           = 0xFFFFFF55;
    public static final int PRIMARY_HOVER     = 0xFFFFFFAB;
    public static final int PRIMARY_PRESSED   = 0xFFFFD34E;
    public static final int PRIMARY_INK       = 0xFF100C18;

    public static final int ACCENT_SKY        = 0xFFD6B5FF;
    public static final int STATUS_LIVE       = 0xFF34D399;
    public static final int STATUS_WARN       = 0xFFFBBF24;
    public static final int STATUS_DANGER     = 0xFFF87171;

    // Geometry constants (Minecraft GUI units)
    public static final int RADIUS_SM         = 0;
    public static final int RADIUS_MD         = 0;
    public static final int RADIUS_LG         = 0;
    public static final int GAP_XS            = 4;
    public static final int GAP_SM            = 6;
    public static final int GAP_MD            = 10;
    public static final int CONTROL_H         = 20;
    public static final int CONTROL_SM        = 18;
    public static final int RAIL_WIDE         = 104;
    public static final int RAIL_COMPACT      = 34;

    public static int withAlpha(int argb, int alpha) {
        return ((Math.clamp(alpha, 0, 255)) << 24) | (argb & 0x00FFFFFF);
    }

    public static int mulAlpha(int argb, double factor) {
        int a = (argb >>> 24) & 0xFF;
        return withAlpha(argb, (int) Math.round(a * Math.clamp(factor, 0.0, 1.0)));
    }

    public static int contrastInk(int bgArgb) {
        double r = linear(((bgArgb >>> 16) & 0xFF) / 255.0);
        double g = linear(((bgArgb >>> 8) & 0xFF) / 255.0);
        double b = linear((bgArgb & 0xFF) / 255.0);
        double lum = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        return lum > 0.22 ? 0xFF0E131A : 0xFFF8FAFC;
    }

    private static double linear(double c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }
}
