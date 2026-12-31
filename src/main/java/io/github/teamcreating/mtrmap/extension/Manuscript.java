package io.github.teamcreating.mtrmap.extension;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.List;

/** Pixel ornaments and paper surfaces local to Antique Atlas. Coordinates are scaled GUI pixels. */
final class Manuscript {
    static final int INK = 0xFF422116, RED = 0xFF8E291D, MUTED = 0xFF74452C, RULE = 0xFFB18351;
    static final int PAPER = 0xFFF6DDA7, SHADE = 0xFFE0BB7C, LIGHT = 0xFFFFEABC;

    private Manuscript() {}

    static void sheet(GuiGraphics g, int x, int y, int w, int h) {
        int r = x + w, b = y + h;
        g.fill(x + 2, y + 3, r + 2, b + 2, 0x5031150A);
        g.fill(x + 2, y, r - 2, b, INK);
        g.fill(x, y + 2, r, b - 2, INK);
        g.fill(x + 2, y + 1, r - 2, b - 1, SHADE);
        g.fill(x + 1, y + 2, r - 1, b - 2, SHADE);
        g.fill(x + 2, y + 2, r - 2, b - 2, LIGHT);
        g.fill(x + 3, y + 3, r - 3, b - 3, PAPER);
        g.fill(x + 4, b - 4, r - 4, b - 3, 0xFFC89A61);
        g.fill(r - 4, y + 4, r - 3, b - 4, 0xFFD9AF73);
        for (int i = 0; i < 6; i++) {
            g.fill(r - 7 + i, b - 7, r - 6 + i, b - 1 - i, INK);
            if (i < 4) g.fill(r - 6 + i, b - 6, r - 5 + i, b - 2 - i, 0xFFE9A637);
        }
    }

    static void ribbon(GuiGraphics g, int x, int y) {
        g.fill(x, y - 1, x + 9, y + 10, INK);
        g.fill(x + 1, y, x + 8, y + 10, RED);
        g.fill(x + 2, y, x + 3, y + 9, 0xFFDA7140);
        g.fill(x + 6, y, x + 7, y + 9, 0xFFB33B24);
        for (int i = 0; i < 5; i++) {
            g.fill(x + i, y + 11 - i, x + 9 - i, y + 12 - i, INK);
            g.fill(x + i, y + 12 - i, x + 9 - i, y + 13 - i, PAPER);
        }
        g.fill(x, y + 12, x + 9, y + 13, PAPER);
    }

    static void diamond(GuiGraphics g, int cx, int cy, int color) {
        for (int i = -3; i <= 3; i++) {
            int w = 3 - Math.abs(i);
            g.fill(cx - w, cy + i, cx + w + 1, cy + i + 1, color);
        }
    }

    static void rule(GuiGraphics g, int x, int y, int w) {
        int middle = x + w / 2;
        g.fill(x, y, middle - 5, y + 1, RULE);
        g.fill(middle + 5, y, x + w, y + 1, RULE);
        diamond(g, middle, y, MUTED);
        g.fill(middle, y, middle + 1, y + 1, SHADE);
    }

    static void bookmark(GuiGraphics g, OverlayHostLayout.Rect slot, boolean active) {
        int x = slot.x() + (active ? 0 : 3), y = slot.y();
        int right = slot.right(), bottom = slot.bottom();
        g.fill(x, y + 1, right, bottom, INK);
        g.fill(x + 1, y, right, bottom - 1, INK);
        g.fill(x + 1, y + 1, right - 1, bottom - 1, active ? 0xFFB84429 : 0xFF8A2A20);
        g.fill(x + 2, y + 1, right - 1, y + 2, 0xFFE08047);
        g.fill(x + 2, y + 2, x + 3, bottom - 2, 0xFFC75A31);
        g.fill(x + 2, bottom - 3, right - 1, bottom - 1, 0xFF671E18);
        int cx = (x + right) / 2, cy = (y + bottom) / 2;
        for (int i = -4; i <= 4; i += 4) {
            g.fill(cx + i, cy - 6, cx + i + 2, cy + 7, INK);
            g.fill(cx + i, cy - 6, cx + i + 1, cy + 6, SHADE);
        }
        g.fill(cx - 6, cy - 3, cx + 6, cy - 1, LIGHT);
        g.fill(cx - 6, cy + 2, cx + 6, cy + 4, LIGHT);
    }

    static Component heading(Component value) {
        String name = value.getString();
        if (name.isEmpty()) return Component.empty();
        var title = Component.literal(name).withStyle(ChatFormatting.BOLD).withStyle(s -> s.withColor(RED & 0xFFFFFF));
        // Keep non-Latin shaping and combining marks together.
        if (name.length() < 2 || !Character.isLetter(name.charAt(0)) || name.charAt(0) > 127
                || Character.getType(name.charAt(1)) == Character.NON_SPACING_MARK) return title;
        return Component.empty().append(Component.literal(name.substring(0, 1)).withStyle(ChatFormatting.BOLD)
                .withStyle(s -> s.withColor(RED & 0xFFFFFF))).append(Component.literal(name.substring(1))
                .withStyle(ChatFormatting.BOLD).withStyle(s -> s.withColor(INK & 0xFFFFFF)));
    }

    static void tooltip(GuiGraphics g, List<Component> lines, int mx, int my, boolean station) {
        var font = Minecraft.getInstance().font;
        int count = Math.min(lines.size(), Math.max(1, (g.guiHeight() - 26) / 12));
        int w = Math.min(g.guiWidth() - 8, Math.max(88, lines.stream().mapToInt(font::width).max().orElse(0) + 34));
        int h = 14 + count * 12 + (count > 1 ? 5 : 0);
        int x = Math.max(4, Math.min(g.guiWidth() - w - 4, mx - w / 3));
        boolean below = my + 15 + h <= g.guiHeight() - 3;
        int y = Math.max(3, below ? my + 15 : my - 15 - h);
        sheet(g, x, y, w, h);
        ribbon(g, x + w - 20, y);
        int tip = Math.max(x + 9, Math.min(x + w - 28, mx));
        for (int i = 0; i < 7; i++) {
            int py = below ? y - 5 + i : y + h + 4 - i;
            g.fill(tip - i, py, tip + i + 1, py + 1, INK);
            if (i > 0) g.fill(tip - i + 1, py, tip + i, py + 1, PAPER);
        }
        for (int i = 0; i < count; i++) {
            Component line = lines.get(i);
            int ty = y + 8 + i * 12 + (i == 0 ? 0 : 5);
            if (i == 0 && count > 1) rule(g, x + 9, ty + 11, w - 18);
            int color = i == 0 ? RED : i == count - 1 ? MUTED : INK;
            Component label = i == 0 ? (station ? line : heading(line)) : station ? line : Component.literal(line.getString());
            OverlayTheme.labelEllipsis(g, label, x + 9, ty, w - (i == 0 ? 32 : 17), color);
        }
    }
}
