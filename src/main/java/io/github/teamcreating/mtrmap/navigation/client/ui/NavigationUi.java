package io.github.teamcreating.mtrmap.navigation.client.ui;

import io.github.teamcreating.mtrmap.navigation.client.WalkingClient;
import io.github.teamcreating.mtrmap.navigation.client.ui.drawer.ConfirmDrawer;
import io.github.teamcreating.mtrmap.navigation.client.ui.hud.CapsuleReminderHud;
import io.github.teamcreating.mtrmap.navigation.client.ui.hud.LcdNavigationHud;
import io.github.teamcreating.mtrmap.navigation.client.ui.workspace.NewUiFixtures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import static io.github.teamcreating.mtrmap.navigation.client.NavigationClient.*;

/**
 * Public client-side UI entry facade.
 * Also provides clean deep-link entry points for future bidirectional MTR-Map-Overlay integration.
 */
public final class NavigationUi {
    private static boolean fixtureAutoOpened;

    private NavigationUi() {}

    public static void openPlanFromOverlay(String navDimension, String stationId) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || stationId == null || stationId.isEmpty()) return;
        io.github.teamcreating.mtrmap.extension.OverlayUi.navigateTo(navDimension, stationId);
    }

    public static void confirmWalkingConsent(Runnable next) {
        var drawer = new ConfirmDrawer(
                tr("mtrnav.walk_consent_title"),
                tr("mtrnav.walk_consent_explanation"),
                tr("mtrnav.walk_consent_agree"),
                tr("mtrnav.walk_consent_decline"),
                () -> {
                    WalkingClient.consent(true);
                    if (WalkingClient.consent() && next != null) next.run();
                },
                () -> {
                    WalkingClient.consent(false);
                    if (next != null) next.run();
                });
        io.github.teamcreating.mtrmap.extension.OverlayUi.openNavigationDrawer(drawer);
    }

    public static void tickFixtures() {
        if (!NewUiFixtures.enabled()) return;
        var mc = Minecraft.getInstance();
        NewUiFixtures.ensureLoaded();
        if (!fixtureAutoOpened && mc.player != null && mc.level != null && mc.screen == null) {
            fixtureAutoOpened = true;
            open();
        }
    }

    public static void reset() {
        fixtureAutoOpened = false;
        CapsuleReminderHud.reset();
    }

    public static void onReminderArmed() { CapsuleReminderHud.armed(); }
    public static void onReminderTriggered() { CapsuleReminderHud.triggered(); }
    public static void onReminderCleared() { CapsuleReminderHud.reset(); }

    public static void renderHud(GuiGraphics g) {
        LcdNavigationHud.render(g);
        CapsuleReminderHud.render(g);
    }
}
