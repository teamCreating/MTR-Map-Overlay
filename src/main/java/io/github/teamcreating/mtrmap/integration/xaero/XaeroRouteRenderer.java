package io.github.teamcreating.mtrmap.integration.xaero;

import io.github.teamcreating.mtrmap.MTRMap;
import io.github.teamcreating.mtrmap.config.MTRMapConfig;
import io.github.teamcreating.mtrmap.extension.MtrNameFormat;
import io.github.teamcreating.mtrmap.extension.OverlayUi;
import io.github.teamcreating.mtrmap.extension.ViewRenderer;
import io.github.teamcreating.mtrmap.mapdata.ClientPlanarScenes;
import io.github.teamcreating.mtrmap.mapdata.MapCar;
import io.github.teamcreating.mtrmap.mapdata.MapDataCache;
import io.github.teamcreating.mtrmap.mapdata.MapLandmark;
import io.github.teamcreating.mtrmap.mapdata.MapTrack;
import io.github.teamcreating.mtrmap.mapdata.PlanarMapScene;
import io.github.teamcreating.mtrmap.mapdata.TrackRoutePalette;
import io.github.teamcreating.mtrmap.mixin.client.xaero.XaeroWorldMapAccessor;
import io.github.teamcreating.mtrmap.train.ClientTrainStream;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import xaero.map.gui.GuiMap;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the MTR path layer (route lines, track geometry, live trains &amp; landmarks) on Xaero's World Map.
 */
public class XaeroRouteRenderer {

    private static final double SEGMENT_PICK_MIN_BLOCKS = 4.0;
    private static final double SEGMENT_PICK_MAX_BLOCKS = 40.0;
    private static final double SEGMENT_PICK_GUI_PX = 8.0;
    private static final int MAX_TOOLTIP_ROUTES = 4;
    private static final ResourceLocation STATION_ICON = ResourceLocation.fromNamespaceAndPath(MTRMap.MOD_ID,
            "textures/atlas/marker/train_station.png");
    private static final ResourceLocation DEPOT_ICON = ResourceLocation.fromNamespaceAndPath(MTRMap.MOD_ID,
            "textures/atlas/marker/train_depot.png");
    private static final int STATION_ICON_SIZE = 12;
    private static final int DEPOT_ICON_SIZE = 10;
    private static final int PLATFORM_ICON_SIZE = 5;
    private static final double PLATFORM_MIN_SCALE = 0.45;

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
        drawScene(graphics, screenMatrix, scene, scale, cameraX, cameraZ, mcScreen.width, mcScreen.height);

        RenderSystem.disableCull();
        graphics.bufferSource().endBatch(RenderType.gui());
        RenderSystem.enableCull();

        drawLandmarks(graphics, data.landmarks, scale, cameraX, cameraZ, mcScreen.width, mcScreen.height);
        graphics.flush();
        stack.popPose();

        MapCar hoveredCar = null;
        List<Component> routeTooltip = List.of();
        if (mc.screen != null && !OverlayUi.blocks(mouseX, mouseY) && !OverlayUi.hasPoint(mouseX, mouseY)) {
            final double mouseWorldX = (mouseX - mcScreen.width / 2.0) / scale + cameraX;
            final double mouseWorldZ = (mouseY - mcScreen.height / 2.0) / scale + cameraZ;
            hoveredCar = scene.pick(mouseWorldX, mouseWorldZ);
            if (hoveredCar == null && MTRMapConfig.INSTANCE.routeLinesEnabled.get()) {
                double pickRadius = Math.min(SEGMENT_PICK_MAX_BLOCKS,
                        Math.max(SEGMENT_PICK_MIN_BLOCKS, SEGMENT_PICK_GUI_PX / Math.max(0.05, scale)));
                routeTooltip = pickRouteTooltip(data, mouseWorldX, mouseWorldZ, pickRadius);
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

    private static void drawLandmarks(GuiGraphics graphics, List<MapLandmark> landmarks, double scale,
            double cameraX, double cameraZ, int screenWidth, int screenHeight) {
        for (MapLandmark landmark : landmarks) {
            if (!shouldDrawLandmark(landmark, scale)) {
                continue;
            }
            final double screenX = screenWidth / 2.0 + (landmark.x() - cameraX) * scale;
            final double screenY = screenHeight / 2.0 + (landmark.z() - cameraZ) * scale;
            final int size = landmark.type() == MapLandmark.Type.STATION ? STATION_ICON_SIZE
                    : landmark.type() == MapLandmark.Type.DEPOT ? DEPOT_ICON_SIZE : PLATFORM_ICON_SIZE;
            if (screenX < -size || screenY < -size || screenX > screenWidth + size || screenY > screenHeight + size) {
                continue;
            }

            final com.mojang.blaze3d.vertex.PoseStack stack = graphics.pose();
            stack.pushPose();
            stack.translate(landmark.x(), landmark.z(), 0);
            stack.scale((float) (1.0 / scale), (float) (1.0 / scale), 1);
            if (landmark.type() == MapLandmark.Type.PLATFORM) {
                final int half = size / 2;
                graphics.fill(-half - 1, -half - 1, half + 2, half + 2, 0xDD101010);
                graphics.fill(-half, -half, half + 1, half + 1, 0xFFE6D25A);
            } else {
                final ResourceLocation icon = landmark.type() == MapLandmark.Type.DEPOT ? DEPOT_ICON : STATION_ICON;
                stack.scale(size / 32.0f, size / 32.0f, 1);
                graphics.blit(icon, -16, -16, 0, 0, 32, 32, 32, 32);
            }
            stack.popPose();
        }
    }

    private static boolean shouldDrawLandmark(MapLandmark landmark, double scale) {
        if (!landmark.hasRoutes() && !MTRMapConfig.INSTANCE.showEmptyStation.get()
                && landmark.type() != MapLandmark.Type.DEPOT) {
            return false;
        }
        return switch (landmark.type()) {
            case STATION -> MTRMapConfig.INSTANCE.showStationLandmarks.get();
            case PLATFORM -> scale >= PLATFORM_MIN_SCALE
                    && MTRMapConfig.INSTANCE.showPlatformLandmarks.get();
            case DEPOT -> MTRMapConfig.INSTANCE.showDepotLandmarks.get();
        };
    }

    private static void drawScene(GuiGraphics graphics, Matrix4f matrix, PlanarMapScene scene,
            double scale, double cameraX, double cameraZ, int width, int height) {
        final VertexConsumer consumer = graphics.bufferSource().getBuffer(RenderType.gui());
        for (PlanarMapScene.Quad quad : scene.quads()) {
            final int color = quad.color();
            final int r = (color >> 16) & 255, g = (color >> 8) & 255, b = color & 255;
            sceneVertex(consumer, matrix, quad.x1(), quad.z1(), scale, cameraX, cameraZ, width, height, r, g, b, quad.vertexAlpha(0));
            sceneVertex(consumer, matrix, quad.x2(), quad.z2(), scale, cameraX, cameraZ, width, height, r, g, b, quad.vertexAlpha(1));
            sceneVertex(consumer, matrix, quad.x3(), quad.z3(), scale, cameraX, cameraZ, width, height, r, g, b, quad.vertexAlpha(2));
            sceneVertex(consumer, matrix, quad.x4(), quad.z4(), scale, cameraX, cameraZ, width, height, r, g, b, quad.vertexAlpha(3));
        }
    }

    private static void sceneVertex(VertexConsumer consumer, Matrix4f matrix, double x, double z,
            double scale, double cameraX, double cameraZ, int width, int height, int r, int g, int b, int alpha) {
        consumer.addVertex(matrix, (float) (width / 2.0 + (x - cameraX) * scale),
                (float) (height / 2.0 + (z - cameraZ) * scale), 0).setColor(r, g, b, alpha);
    }

    private static List<Component> pickRouteTooltip(MapDataCache.DimensionData data, double mouseWorldX,
            double mouseWorldZ, double pickRadius) {
        List<TrackRoutePalette.Entry> bestRoutes = List.of();
        double bestRouteDist = pickRadius * pickRadius;
        for (MapTrack track : data.tracks) {
            if (!track.intersects(mouseWorldX - pickRadius, mouseWorldZ - pickRadius,
                    mouseWorldX + pickRadius, mouseWorldZ + pickRadius)) {
                continue;
            }
            final List<TrackRoutePalette.Entry> bands = data.routePalette.get(track.id);
            if (bands == null) {
                continue;
            }
            for (int i = 0; i < track.points.size() - 1; i++) {
                final double distSq = distanceToSegmentSq(mouseWorldX, mouseWorldZ,
                        track.points.get(i), track.points.get(i + 1));
                if (distSq < bestRouteDist) {
                    bestRouteDist = distSq;
                    bestRoutes = bands;
                }
            }
        }
        if (bestRoutes.isEmpty()) {
            return List.of();
        }
        final List<Component> tooltip = new ArrayList<>();
        for (TrackRoutePalette.Entry route : bestRoutes) {
            String name = MtrNameFormat.format(route.name());
            tooltip.add((name.isEmpty() ? Component.translatable("mtrmap.ui.route") : Component.literal(name))
                    .withStyle(ChatFormatting.BOLD).withColor(route.color()));
            if (tooltip.size() >= MAX_TOOLTIP_ROUTES) {
                break;
            }
        }
        return tooltip;
    }

    private static double distanceToSegmentSq(double px, double pz, double[] a, double[] b) {
        final double dx = b[0] - a[0];
        final double dz = b[1] - a[1];
        final double lengthSq = dx * dx + dz * dz;
        if (lengthSq < 1.0E-6) {
            final double ex = px - a[0];
            final double ez = pz - a[1];
            return ex * ex + ez * ez;
        }
        double t = ((px - a[0]) * dx + (pz - a[1]) * dz) / lengthSq;
        t = Math.max(0, Math.min(1, t));
        final double cx = a[0] + t * dx;
        final double cz = a[1] + t * dz;
        final double ex = px - cx;
        final double ez = pz - cz;
        return ex * ex + ez * ez;
    }
}
