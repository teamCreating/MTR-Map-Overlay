package io.github.teamcreating.mtrmap.integration.journeymap;

import io.github.teamcreating.mtrmap.MTRMap;
import io.github.teamcreating.mtrmap.config.MTRMapConfig;
import io.github.teamcreating.mtrmap.extension.OverlayUi;
import io.github.teamcreating.mtrmap.extension.ViewRenderer;
import io.github.teamcreating.mtrmap.mapdata.MapCar;
import io.github.teamcreating.mtrmap.mapdata.MapDataCache;
import io.github.teamcreating.mtrmap.mapdata.PlanarMapScene;
import io.github.teamcreating.mtrmap.train.ClientTrainStream;
import com.mojang.blaze3d.systems.RenderSystem;
import journeymap.api.v2.client.event.FullscreenRenderEvent;
import journeymap.api.v2.common.event.FullscreenEventRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.awt.geom.Point2D;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** Draw station/platform symbols and shared Overlay UI after JourneyMap flushes its map overlay buffers. */
final class JourneyMapForegroundRenderer {

    private static Object mapRenderer;
    private static Method pointPixel;
    private static Method windowPosition;
    private static int sampleSpacing;
    private static boolean registered;
    private static boolean projectionWarningLogged;

    private JourneyMapForegroundRenderer() {
    }

    static void register() {
        if (registered) {
            return;
        }
        registered = true;
        FullscreenEventRegistry.FULLSCREEN_RENDER_EVENT.subscribe(MTRMap.MOD_ID,
                JourneyMapForegroundRenderer::render);
    }

    private static void render(FullscreenRenderEvent event) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || event.getFullscreen().getUiState() == null) {
            return;
        }
        try {
            prepareProjection();
            final GuiGraphics graphics = event.getGraphics();
            final double guiScale = minecraft.getWindow().getGuiScale();
            final double dragX = event.getFullscreen().getCenterBlockX(false)
                    - event.getFullscreen().getCenterBlockX(true);
            final double dragZ = event.getFullscreen().getCenterBlockZ(false)
                    - event.getFullscreen().getCenterBlockZ(true);
            final JourneyMapScreenProjection projection = screenProjection(guiScale).withDrag(dragX, dragZ);
            final var viewedDimension = event.getFullscreen().getUiState().dimension;
            final String dimensionId = viewedDimension.location().getNamespace() + "/" + viewedDimension.location().getPath();
            final var bounds = projection.visibleWorldBounds(graphics.guiWidth(), graphics.guiHeight(), 20);
            graphics.flush();
            graphics.pose().pushPose();
            PlanarMapScene scene = null;
            try {
                graphics.pose().translate(0, 0, 400);
                RenderSystem.setShaderColor(1, 1, 1, 1);
                scene = JourneyMapPathManager.render(graphics, MapDataCache.get(dimensionId), projection,
                        MTRMapConfig.INSTANCE.trainCarsEnabled.get() && ViewRenderer.trains(dimensionId)
                                && bounds != null && MTRMapConfig.INSTANCE.enabled.get()
                                ? ClientTrainStream.cars(dimensionId, bounds.minX(), bounds.minZ(), bounds.maxX(), bounds.maxZ(),
                                        projection.pixelsPerBlock()) : List.of());
                graphics.flush();
            } finally {
                graphics.flush();
                graphics.pose().popPose();
                RenderSystem.setShaderColor(1, 1, 1, 1);
            }

            final double uiMouseX = minecraft.mouseHandler.xpos() / guiScale;
            final double uiMouseY = minecraft.mouseHandler.ypos() / guiScale;
            MapCar hoveredCar = null;
            if (scene != null && !OverlayUi.blocks(uiMouseX, uiMouseY) && !OverlayUi.hasPoint(uiMouseX, uiMouseY)) {
                final double determinant = projection.xStepX() * projection.zStepY()
                        - projection.zStepX() * projection.xStepY();
                if (Math.abs(determinant) > 1.0E-12) {
                    final double dx = uiMouseX - projection.originX(), dy = uiMouseY - projection.originY();
                    final double worldX = (dx * projection.zStepY() - dy * projection.zStepX()) / determinant;
                    final double worldZ = (dy * projection.xStepX() - dx * projection.xStepY()) / determinant;
                    hoveredCar = scene.pick(worldX, worldZ);
                }
            }

            graphics.pose().pushPose();
            try {
                graphics.pose().translate(0, 0, 600);
                OverlayUi.render(graphics, dimensionId,
                        ViewRenderer.data(MapDataCache.get(dimensionId)), projection.pixelsPerBlock(),
                        projection::x, projection::y, (int) uiMouseX, (int) uiMouseY, true,
                        hoveredCar, List.of());
                graphics.flush();
            } finally {
                graphics.pose().popPose();
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!projectionWarningLogged) {
                projectionWarningLogged = true;
                MTRMap.LOGGER.warn("[MTRMap] JourneyMap foreground icons unavailable: {}", e.getMessage());
            }
        }
    }

    private static JourneyMapScreenProjection screenProjection(double guiScale) throws ReflectiveOperationException {
        return JourneyMapScreenProjection.fromSamples(project(0, 0), project(sampleSpacing, 0),
                project(0, sampleSpacing), guiScale, sampleSpacing);
    }

    private static Point2D.Double project(double x, double z) throws ReflectiveOperationException {
        final Point2D.Double gridPixel = (Point2D.Double) pointPixel.invoke(mapRenderer, x, z);
        return (Point2D.Double) windowPosition.invoke(mapRenderer, gridPixel);
    }

    private static void prepareProjection() throws ReflectiveOperationException {
        if (mapRenderer != null) {
            return;
        }
        final Class<?> fullscreenClass = Class.forName("journeymap.client.ui.fullscreen.Fullscreen");
        final Field rendererField = fullscreenClass.getDeclaredField("mapRenderer");
        rendererField.setAccessible(true);
        final Object renderer = rendererField.get(null);
        final Class<?> rendererType = renderer.getClass();
        try {
            pointPixel = rendererType.getMethod("getBlockPixelInGridExact", double.class, double.class);
            sampleSpacing = 1;
        } catch (NoSuchMethodException ignored) {
            pointPixel = rendererType.getMethod("getBlockPixelInGrid", double.class, double.class);
            // Older JourneyMap 6 rounds world points to screen pixels. Its zoom is
            // measured in pixels per 512 blocks, so these samples stay pixel-aligned.
            sampleSpacing = 512;
        }
        windowPosition = rendererType.getMethod("getWindowPosition", Point2D.Double.class);
        mapRenderer = renderer;
    }
}
