package io.github.teamcreating.mtrmap.navigation.client.ui.workspace;

import io.github.teamcreating.mtrmap.navigation.client.UiBridge;
import io.github.teamcreating.mtrmap.navigation.client.ui.framework.UiButton;
import io.github.teamcreating.mtrmap.navigation.client.ui.framework.UiContext;
import io.github.teamcreating.mtrmap.navigation.client.ui.hud.CapsuleReminderHud;
import io.github.teamcreating.mtrmap.navigation.client.ui.hud.LcdNavigationHud;
import io.github.teamcreating.mtrmap.navigation.client.ui.theme.UiDraw;
import io.github.teamcreating.mtrmap.navigation.client.ui.theme.UiTokens;
import io.github.teamcreating.mtrmap.navigation.core.ui.UiRect;
import net.minecraft.client.gui.GuiGraphics;

import static io.github.teamcreating.mtrmap.navigation.client.NavigationClient.*;

/** Full-screen drag controls rendered over the current map. */
public final class HudDragPreview {
    private final HudSettingsView hudView;
    private final UiButton exitHudPreviewBtn;
    private boolean draggingHud;
    private boolean draggingReminder;
    private double dragOffsetX, dragOffsetY;

    public HudDragPreview(HudSettingsView hudView, Runnable done) {
        this.hudView = hudView;
        exitHudPreviewBtn = new UiButton(tr("mtrnav.ore.back_settings"), UiButton.Style.PRIMARY, done);
    }

    public void render(GuiGraphics g, int mouseX, int mouseY) {
        int width = g.guiWidth(), height = g.guiHeight();
        var ctx = new UiContext(mouseX, mouseY, 0, System.nanoTime());
        exitHudPreviewBtn.bounds(new UiRect((width - 110) / 2, height - 30, 110, 22));
        g.fill(0, 0, width, height, 0x60080C12);
        LcdNavigationHud.preview(g);
        CapsuleReminderHud.preview(g);
        var pair = UiBridge.hudLayout(true);
        var sel = hudView.editingReminder() ? pair.reminder() : pair.navigation();
        UiDraw.roundedOutline(g, (float) sel.x() - 2, (float) sel.y() - 2,
                (float) sel.width() + 4, (float) sel.height() + 4, 6f, 1.5f, UiTokens.ACCENT_SKY);
        String hint = tr("mtrnav.ui.hud_drag_short");
        UiDraw.pill(g, hint, (width - UiDraw.font().width(hint) - 16) / 2, height - 54,
                width - 20, UiTokens.HUD_BG, UiTokens.TEXT_PRIMARY);
        if (!draggingHud) exitHudPreviewBtn.render(g, ctx);
        ctx.flushTooltip(g, width);
    }

    public boolean mouseClicked(double x, double y, int button) {
        if (!draggingHud && exitHudPreviewBtn.mouseClicked(x, y, button)) return true;
        var pair = UiBridge.hudLayout(true);
        if (button == 0 && (pair.reminder().contains(x, y) || pair.navigation().contains(x, y))) {
            draggingReminder = pair.reminder().contains(x, y);
            hudView.setEditingReminder(draggingReminder);
            var p = draggingReminder ? pair.reminder() : pair.navigation();
            draggingHud = true;
            dragOffsetX = x - p.x();
            dragOffsetY = y - p.y();
            return true;
        }
        return false;
    }

    public boolean mouseDragged(double x, double y, int button) {
        if (draggingHud && button == 0) {
            var pair = UiBridge.hudLayout(true);
            var p = draggingReminder ? pair.reminder() : pair.navigation();
            if (draggingReminder) UiBridge.setReminderPosition(p.relativeX(x - dragOffsetX), p.relativeY(y - dragOffsetY), false);
            else UiBridge.setHudPosition(p.relativeX(x - dragOffsetX), p.relativeY(y - dragOffsetY), false);
            return true;
        }
        return false;
    }

    public boolean mouseReleased(double x, double y, int button) {
        if (draggingHud && button == 0) {
            draggingHud = false;
            UiBridge.savePreferences();
            return true;
        }
        return exitHudPreviewBtn.mouseReleased(x, y, button);
    }

    public boolean mouseScrolled(double x, double y, double vertical) {
        var pair = UiBridge.hudLayout(true);
        if (vertical != 0 && (pair.reminder().contains(x, y) || pair.navigation().contains(x, y))) {
            boolean rem = pair.reminder().contains(x, y);
            hudView.setEditingReminder(rem);
            if (rem) UiBridge.changeReminderSize(vertical > 0 ? 1 : -1);
            else UiBridge.changeHudSize(vertical > 0 ? 1 : -1);
            return true;
        }
        return false;
    }
}
