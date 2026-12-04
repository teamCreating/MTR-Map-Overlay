package io.github.teamcreating.mtrmap.integration.journeymap;

import io.github.teamcreating.mtrmap.MTRMap;
import io.github.teamcreating.mtrmap.config.MTRMapConfig;
import io.github.teamcreating.mtrmap.mapdata.MapDataCache;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.mtr.mod.client.MinecraftClientData;

/**
 * Entry point for the JourneyMap landmark integration. This class contains NO
 * JourneyMap imports so it is safe to load when JourneyMap is absent; the
 * JourneyMap-touching code lives in {@link JourneyMapLandmarkManager} and is
 * only invoked after the presence check.
 */
public final class JourneyMapIntegration {

    private static volatile boolean needsSync = false;
    private static int tickCounter = 0;
    private static final int SYNC_INTERVAL_TICKS = 100; // 5 seconds
    private static Object lastDimension = null;
    private static int lastSettingsSignature = -1;
    private static boolean journeyMapMissingLogged = false;

    private JourneyMapIntegration() {
    }

    /**
     * Check if JourneyMap is loaded (safe to call anywhere).
     */
    public static boolean isJourneyMapLoaded() {
        try {
            return MTRMap.isModLoaded("journeymap");
        } catch (Throwable e) {
            return false;
        }
    }

    /**
     * Refresh JourneyMap toolbar button toggle states immediately when changed via Overlay UI.
     */
    public static void refreshToolbar() {
        if (isJourneyMapLoaded()) {
            try {
                JourneyMapToolbar.refreshButtons();
            } catch (NoClassDefFoundError | RuntimeException ignored) {
            }
        }
    }

    /**
     * Mark that a landmark sync is needed (called from mixins and commands).
     */
    public static void requestSync() {
        needsSync = true;
        tickCounter = SYNC_INTERVAL_TICKS - 1; // Try on next tick cycle
    }

    /**
     * Called every client tick (from MTRMap). Tracks dimension changes
     * and performs queued landmark syncs once MTR data and the JourneyMap API
     * are ready.
     */
    public static void onClientTick() {
        final Level world = Minecraft.getInstance().level;
        if (world == null) {
            return;
        }

        // Re-sync when the player changes dimension so markers for the new
        // dimension are created
        final Object dimension = world.dimension();
        if (!dimension.equals(lastDimension)) {
            lastDimension = dimension;
            requestSync();
        }

        final MTRMapConfig config = MTRMapConfig.INSTANCE;
        final int settingsSignature = (config.enabled.get() ? 1 : 0)
                | (config.trackLinesEnabled.get() ? 2 : 0)
                | (config.routeLinesEnabled.get() ? 4 : 0)
                | (config.showStationLandmarks.get() ? 8 : 0)
                | (config.showPlatformLandmarks.get() ? 16 : 0)
                | (config.showDepotLandmarks.get() ? 32 : 0)
                | (config.showEmptyStation.get() ? 64 : 0);
        if (settingsSignature != lastSettingsSignature) {
            lastSettingsSignature = settingsSignature;
            requestSync();
            if (isJourneyMapLoaded()) {
                JourneyMapToolbar.refreshButtons();
            }
        }

        if (!needsSync) {
            return;
        }
        if (!isJourneyMapLoaded()) {
            if (!journeyMapMissingLogged) {
                journeyMapMissingLogged = true;
                MTRMap.LOGGER.info("[MTRMap] JourneyMap not installed - landmark integration disabled");
            }
            needsSync = false;
            return;
        }

        tickCounter++;
        if (tickCounter < SYNC_INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;

        try {
            final MinecraftClientData clientData = MinecraftClientData.getInstance();
            if (clientData == null) {
                MTRMap.LOGGER.debug("[MTRMap] MTR client data not available yet, will retry...");
                return;
            }

            JourneyMapLandmarkManager.syncLandmarks("scheduled sync", world, clientData);
            needsSync = false;
        } catch (NoClassDefFoundError e) {
            MTRMap.LOGGER.warn("[MTRMap] JourneyMap classes not available: {}", e.getMessage());
            needsSync = false;
        } catch (Throwable e) {
            MTRMap.LOGGER.error("[MTRMap] Error during landmark sync tick", e);
            needsSync = false;
        }
    }

    /**
     * Show a diagnostic marker at the player's position (command
     * {@code /mtrmap testMarker}) to verify the JourneyMap integration
     * works end to end.
     *
     * @return a status message for the command feedback
     */
    public record MarkerResult(boolean success, net.minecraft.network.chat.Component message) {}
    public static MarkerResult placeTestMarker() {
        if (!isJourneyMapLoaded()) {
            return markerResult(false,"journeymap_missing");
        }
        try {
            final Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) {
                return markerResult(false,"no_world");
            }
            return JourneyMapLandmarkManager.placeTestMarker(mc.player.blockPosition(), mc.level.dimension())
                    ? markerResult(true,"marker_placed") : markerResult(false,"journeymap_not_ready");
        } catch (NoClassDefFoundError e) {
            return markerResult(false,"journeymap_not_ready");
        } catch (Throwable e) {
            MTRMap.LOGGER.error("[MTRMap] Failed to place test marker", e);
            return markerResult(false,"marker_failed");
        }
    }
    private static MarkerResult markerResult(boolean success,String key) {
        return new MarkerResult(success,net.minecraft.network.chat.Component.translatable("mtrmap.command."+key));
    }
}
