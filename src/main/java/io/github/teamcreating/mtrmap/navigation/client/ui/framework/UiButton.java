package io.github.teamcreating.mtrmap.navigation.client.ui.framework;

import io.github.teamcreating.mtrmap.navigation.client.ui.theme.UiDraw;
import io.github.teamcreating.mtrmap.navigation.client.ui.theme.UiIcons;
import io.github.teamcreating.mtrmap.navigation.client.ui.theme.UiTokens;
import io.github.teamcreating.mtrmap.navigation.core.UiPress;
import io.github.teamcreating.mtrmap.navigation.core.ui.UiRect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Overlay button with release-inside activation. */
public final class UiButton {
    public enum Style { PRIMARY, SECONDARY, GHOST, CHIP, DANGER }

    private UiRect bounds = UiRect.EMPTY;
    private String label;
    private UiIcons icon;
    private Style style;
    private boolean enabled = true;
    private boolean selected;
    private String tooltip;
    private final Runnable action;
    private final UiPress press = new UiPress();

    public UiButton(String label, Style style, Runnable action) {
        this.label = label == null ? "" : label;
        this.style = style;
        this.action = action == null ? () -> {} : action;
    }

    public UiButton icon(UiIcons icon) { this.icon = icon; return this; }
    public UiButton label(String label) { this.label = label == null ? "" : label; return this; }
    public UiButton style(Style style) { this.style = style; return this; }
    public UiButton enabled(boolean enabled) { this.enabled = enabled; return this; }
    public UiButton selected(boolean selected) { this.selected = selected; return this; }
    public UiButton tooltip(String tooltip) { this.tooltip = tooltip; return this; }
    public UiButton bounds(UiRect bounds) { this.bounds = bounds; return this; }
    public UiRect bounds() { return bounds; }
    public boolean enabled() { return enabled; }
    public boolean selected() { return selected; }

    public void render(GuiGraphics g, UiContext ctx) {
        if (bounds.isEmpty()) return;
        boolean hovered = enabled && bounds.contains(ctx.mouseX, ctx.mouseY);
        if (hovered && tooltip != null) ctx.tooltip(tooltip);
        double depth = press.depth(ctx.nowNanos);
        boolean pressed = enabled && depth > 0.35;

        int ink = io.github.teamcreating.mtrmap.extension.OverlayTheme.action(g, bounds.x(), bounds.y(),
                bounds.width(), bounds.height(), UiDraw.paper(), enabled, hovered || pressed, selected || style == Style.PRIMARY);
        if (enabled && style == Style.PRIMARY) ink = UiTokens.PRIMARY;
        if (enabled && style == Style.DANGER) ink = UiTokens.STATUS_DANGER;

        int iconSize = bounds.height() >= 20 ? 11 : 10;
        boolean hasIcon = icon != null && (label.isEmpty() || UiDraw.font().width(label) + iconSize + 12 <= bounds.width());
        boolean hasText = !label.isEmpty();
        var font = UiDraw.font();
        int pad = hasText ? 4 : 0;
        int textW = hasText ? Math.min(font.width(label), Math.max(0, bounds.width() - pad * 2 - (hasIcon ? iconSize + 4 : 0))) : 0;
        if (hovered && tooltip == null && hasText && textW < font.width(label)) ctx.tooltip(label);
        int contentW = (hasIcon ? iconSize : 0) + (hasIcon && hasText ? 4 : 0) + textW;
        int cx = bounds.x() + Math.max(2, (bounds.width() - contentW) / 2);
        int cy = bounds.centerY();

        if (hasIcon) {
            icon.draw(g, cx, cy - iconSize / 2, iconSize, ink);
            cx += iconSize + 4;
        }
        if (hasText && textW > 0) {
            UiDraw.text(g, label, cx, cy - 4, textW, ink);
        }
    }

    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0 || !enabled || !bounds.contains(x, y)) return false;
        press.press(System.nanoTime());
        return true;
    }

    public boolean mouseReleased(double x, double y, int button) {
        if (button != 0 || !press.down()) return false;
        boolean activate = press.release(enabled && bounds.contains(x, y), System.nanoTime());
        if (activate) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            action.run();
        }
        return true;
    }

    public void cancelPress() {
        press.cancel(System.nanoTime());
    }
}
