package io.github.teamcreating.mtrmap.integration.xaero;

import io.github.teamcreating.mtrmap.mixin.client.GuiGraphicsAccessor;

import io.github.teamcreating.mtrmap.MTRMap;
import io.github.teamcreating.mtrmap.integration.PlanarSceneRenderer;
import io.github.teamcreating.mtrmap.config.MTRMapConfig;
import io.github.teamcreating.mtrmap.extension.LandmarkRenderer;
import io.github.teamcreating.mtrmap.extension.OverlayUi;
import io.github.teamcreating.mtrmap.extension.ViewRenderer;
import io.github.teamcreating.mtrmap.mapdata.ClientPlanarScenes;
import io.github.teamcreating.mtrmap.mapdata.MapCar;
import io.github.teamcreating.mtrmap.mapdata.MapDataCache;
import io.github.teamcreating.mtrmap.mapdata.PlanarMapScene;
import io.github.teamcreating.mtrmap.mixin.client.xaero.XaeroWorldMapAccessor;
import io.github.teamcreating.mtrmap.train.ClientTrainStream;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import xaero.map.gui.GuiMap;

import java.util.List;

/**
 * Renders the MTR path layer (route lines, track geometry, live trains &amp; landmarks) on Xaero's World Map.
 */
public class XaeroRouteRenderer {

    private static boolean renderHookVerified = false;
    private static boolean warnedNoData = false;
    private static Runnable pendingUi;

    /** Run after host player markers and controls, independently of the map geometry hook. */
    public static void renderUi() {
        var draw = pendingUi;
        pendingUi = null;
        if (draw != null) draw.run();
    }

    /** Main render entry point, called from {@code XaeroWorldMapMixin}. */
    public static void onRender(GuiGraphics graphics, GuiMap screen, int mouseX, int mouseY, float partialTick) {
        pendingUi = null;

        if (!renderHookVerified) {
            renderHookVerified = true;
            MTRMap.LOGGER.info("[MTRMap] Path layer render hook into Xaero's World Map is active");
        }

        final Minecraft mc = Minecraft.getInstance();

        ResourceKey<Level> viewedDimension = null;
        double cameraX = 0;
        double cameraZ = 0;
        double mapScale = 1;
        try {
            final XaeroWorldMapAccessor accessor = (XaeroWorldMapAccessor) (Object) screen;
            cameraX = accessor.getCameraX();
            cameraZ = accessor.getCameraZ();
            mapScale = accessor.getScale();
            viewedDimension = accessor.getMapProcessor().getMapWorld().getCurrentDimension().getDimId();
        } catch (Throwable e) {
            MTRMap.LOGGER.debug("[MTRMap] Failed to read Xaero map state: {}", e.getMessage());
            if (mc.level != null) {
                viewedDimension = mc.level.dimension();
            }
        }

        final String dimensionKey;
        if (viewedDimension == null) {
            dimensionKey = null;
        } else {
            final ResourceLocation dimLocation = viewedDimension.location();
            dimensionKey = dimLocation.getNamespace() + "/" + dimLocation.getPath();
        }
        final boolean playerDimension = mc.level != null && viewedDimension == mc.level.dimension();
        if (dimensionKey == null) {
            pendingUi = () -> drawUi(graphics, "minecraft/overworld", MapDataCache.get("minecraft/overworld"),
                    1, 0, 0, graphics.guiWidth(), graphics.guiHeight(), mouseX, mouseY, null, List.of());
            return;
        }

        final MapDataCache.DimensionData data = ViewRenderer.data(MapDataCache.get(dimensionKey));
        final double guiScale = (double) mc.getWindow().getWidth() / (double) mc.getWindow().getGuiScaledWidth();
        final double scale = mapScale / guiScale;
        final net.minecraft.client.gui.screens.Screen mcScreen = (net.minecraft.client.gui.screens.Screen) (Object) screen;
        final double projectedScale = scale, projectedX = cameraX, projectedZ = cameraZ;

        if (!MTRMapConfig.INSTANCE.enabled.get()) {
            pendingUi = () -> drawUi(graphics, dimensionKey, data, projectedScale, projectedX, projectedZ,
                    mcScreen.width, mcScreen.height, mouseX, mouseY, null, List.of());
            return;
        }

        final List<MapCar> cars = MTRMapConfig.INSTANCE.trainCarsEnabled.get() && ViewRenderer.trains(dimensionKey)
                ? ClientTrainStream.cars(dimensionKey, cameraX - mcScreen.width / 2.0 / scale,
                        cameraZ - mcScreen.height / 2.0 / scale, cameraX + mcScreen.width / 2.0 / scale,
                        cameraZ + mcScreen.height / 2.0 / scale, scale)
                : List.of();
        if (data.isEmpty() && cars.isEmpty()) {
            if (!warnedNoData && playerDimension) {
                warnedNoData = true;
                MTRMap.LOGGER.info(
                        "[MTRMap] No MTR data available for the path layer yet (MTR syncs data within "
                                + "render distance; travel around or install this mod on the server for full-network view)");
            }
            pendingUi = () -> drawUi(graphics, dimensionKey, data, projectedScale, projectedX, projectedZ,
                    mcScreen.width, mcScreen.height, mouseX, mouseY, null, List.of());
            return;
        }

        final com.mojang.blaze3d.vertex.PoseStack stack = graphics.pose();
        final Matrix4f screenMatrix = new Matrix4f(stack.last().pose());
        stack.pushPose();
        stack.translate(mcScreen.width / 2.0f, mcScreen.height / 2.0f, 0);
        stack.scale((float) scale, (float) scale, 1);
        stack.translate(-cameraX, -cameraZ, 0);

        final double halfW = mcScreen.width / 2.0 / scale;
        final double halfH = mcScreen.height / 2.0 / scale;
        final double minX = cameraX - halfW;
        final double minZ = cameraZ - halfH;
        final double maxX = cameraX + halfW;
        final double maxZ = cameraZ + halfH;

        final PlanarMapScene scene = ClientPlanarScenes.XAERO.get(data, data.tracks, data.routePalette, data.trackPatterns,
                cars, MTRMapConfig.INSTANCE.trackLinesEnabled.get(), MTRMapConfig.INSTANCE.routeLinesEnabled.get(),
                scale, minX, minZ, maxX, maxZ);
        PlanarSceneRenderer.drawScene(graphics, screenMatrix, scene, scale, cameraX, cameraZ, mcScreen.width, mcScreen.height);

        RenderSystem.disableCull();
        ((GuiGraphicsAccessor) graphics).mtrmap$getBufferSource().endBatch(RenderType.gui());
        RenderSystem.enableCull();

        stack.popPose();

        LandmarkRenderer.render(graphics, data, OverlayUi.routeColorIndex(data), projectedScale,
                (x, z) -> mcScreen.width / 2.0 + (x - projectedX) * projectedScale,
                (x, z) -> mcScreen.height / 2.0 + (z - projectedZ) * projectedScale,
                mcScreen.width, mcScreen.height,
                OverlayUi.selectedStationId(),
                OverlayUi.hoveredLandmarkId(mouseX, mouseY));
        graphics.flush();

        MapCar hoveredCar = null;
        List<Component> routeTooltip = List.of();
        if (mc.screen != null && !OverlayUi.blocks(mouseX, mouseY) && !OverlayUi.hasPoint(mouseX, mouseY)) {
            final double mouseWorldX = (mouseX - mcScreen.width / 2.0) / scale + cameraX;
            final double mouseWorldZ = (mouseY - mcScreen.height / 2.0) / scale + cameraZ;
            hoveredCar = scene.pick(mouseWorldX, mouseWorldZ);
            if (hoveredCar == null && MTRMapConfig.INSTANCE.routeLinesEnabled.get()) {
                routeTooltip = PlanarSceneRenderer.pickRouteTooltip(data, mouseWorldX, mouseWorldZ, scale);
            }
        }
        final MapCar finalHoveredCar = hoveredCar;
        final List<Component> finalRouteTooltip = routeTooltip;
        pendingUi = () -> drawUi(graphics, dimensionKey, data, projectedScale, projectedX, projectedZ,
                mcScreen.width, mcScreen.height, mouseX, mouseY, finalHoveredCar, finalRouteTooltip);
    }

    private static void drawUi(GuiGraphics graphics, String dimensionKey, MapDataCache.DimensionData data,
            double projectedScale, double projectedX, double projectedZ, int screenW, int screenH,
            int mouseX, int mouseY, MapCar hoveredCar, List<Component> routeTooltip) {
        graphics.flush();
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0, 0, 2000);
            OverlayUi.render(graphics, dimensionKey, data, projectedScale,
                    (x, z) -> screenW / 2.0 + (x - projectedX) * projectedScale,
                    (x, z) -> screenH / 2.0 + (z - projectedZ) * projectedScale,
                    mouseX, mouseY, false, hoveredCar, routeTooltip);
            graphics.flush();
        } finally {
            graphics.pose().popPose();
        }
    }
}
