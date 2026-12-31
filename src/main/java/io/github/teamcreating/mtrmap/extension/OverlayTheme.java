package io.github.teamcreating.mtrmap.extension;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/** Shared map and journey panel primitives, measured in GUI pixels. */
public final class OverlayTheme {
    public static final int PANEL = 0xFF100C18, EDGE = 0xFF503080, SHADOW = 0xFF302040;
    public static final int HOVER = 0x503A304C, TITLE = 0xFFFFFF55;
    private OverlayTheme() {}

    public static void frame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL);
        g.fill(x, y, x + w, y + 1, EDGE); g.fill(x, y + h - 1, x + w, y + h, SHADOW);
        g.fill(x, y, x + 1, y + h, EDGE); g.fill(x + w - 1, y, x + w, y + h, SHADOW);
    }

    public static void border(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static void labelEllipsis(GuiGraphics g, Component value, int x, int y, int maxWidth, int color) {
        if (maxWidth <= 0) return;
        var font = Minecraft.getInstance().font;
        if (font.width(value) <= maxWidth) {
            g.drawString(font, Language.getInstance().getVisualOrder(value), x, y, color, false);
            return;
        }
        int ellW = font.width("…");
        if (maxWidth <= ellW) return;
        var clipped = font.substrByWidth(value, maxWidth - ellW);
        var rendered = net.minecraft.network.chat.FormattedText.composite(clipped, Component.literal("…"));
        g.drawString(font, Language.getInstance().getVisualOrder(rendered), x, y, color, false);
    }

}
