package io.github.teamcreating.mtrmap.navigation.client.ui.framework;

import io.github.teamcreating.mtrmap.navigation.client.ui.theme.UiDraw;
import io.github.teamcreating.mtrmap.navigation.client.ui.theme.UiTokens;
import io.github.teamcreating.mtrmap.navigation.core.ui.UiRect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Overlay checkbox. */
public final class UiToggle {
    private UiRect bounds = UiRect.EMPTY;
    private String label;
    private String tooltip;
    private boolean enabled = true;
    private boolean checked;
    private final Runnable onToggle;

    public UiToggle(String label, Runnable onToggle) {
        this.label = label == null ? "" : label;
        this.onToggle = onToggle == null ? () -> {} : onToggle;
    }

    public UiToggle bounds(UiRect bounds) { this.bounds = bounds; return this; }
    public UiToggle label(String label) { this.label = label == null ? "" : label; return this; }
    public UiToggle enabled(boolean enabled) { this.enabled = enabled; return this; }
    public UiToggle tooltip(String tooltip) { this.tooltip = tooltip; return this; }

    public UiToggle checked(boolean value) {
        this.checked = value;
        return this;
    }

    public void render(GuiGraphics g, UiContext ctx) {
        if (bounds.isEmpty()) return;
        boolean hovered = enabled && bounds.contains(ctx.mouseX, ctx.mouseY);
        if (hovered && tooltip != null) ctx.tooltip(tooltip);
        if (hovered) UiDraw.roundedRect(g, bounds, UiTokens.RADIUS_SM, UiTokens.SURFACE_HOVER);

        UiDraw.text(g, label, bounds.x() + 6, bounds.centerY() - 4, Math.max(0, bounds.width() - 26),
                enabled ? UiTokens.TEXT_PRIMARY : UiTokens.TEXT_DISABLED);

        int tx = bounds.right() - 16, ty = bounds.centerY() - 5;
        UiDraw.card(g, new UiRect(tx, ty, 10, 10), 0, UiTokens.INSET,
                checked ? UiTokens.BORDER_FOCUS : UiTokens.BORDER_DEFAULT);
        if (checked) UiDraw.rect(g, tx + 2, ty + 2, 6, 6, enabled ? UiTokens.PRIMARY : UiTokens.TEXT_DISABLED);
    }

    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0 || !enabled || !bounds.contains(x, y)) return false;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        onToggle.run();
        return true;
    }
}
