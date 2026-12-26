package io.github.teamcreating.mtrmap.integration;

import io.github.teamcreating.mtrmap.mixin.client.GuiGraphicsAccessor;
import io.github.teamcreating.mtrmap.extension.MtrNameFormat;
import io.github.teamcreating.mtrmap.mapdata.MapDataCache;
import io.github.teamcreating.mtrmap.mapdata.MapTrack;
import io.github.teamcreating.mtrmap.mapdata.PlanarMapScene;
import io.github.teamcreating.mtrmap.mapdata.TrackRoutePalette;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import java.util.ArrayList;
import java.util.List;

/** Shared orthographic scene drawing and route picking. */
public final class PlanarSceneRenderer {
    private PlanarSceneRenderer() {}

    private static final double SEGMENT_PICK_MIN_BLOCKS = 4.0;
    private static final double SEGMENT_PICK_MAX_BLOCKS = 40.0;
    private static final double SEGMENT_PICK_GUI_PX = 8.0;
    private static final int MAX_TOOLTIP_ROUTES = 4;

    public static void drawScene(GuiGraphics graphics, Matrix4f matrix, PlanarMapScene scene,
            double scale, double cameraX, double cameraZ, int width, int height) {
        final VertexConsumer consumer = ((GuiGraphicsAccessor) graphics).mtrmap$getBufferSource().getBuffer(RenderType.gui());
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

    public static List<Component> pickRouteTooltip(MapDataCache.DimensionData data, double mouseWorldX,
            double mouseWorldZ, double scale) {
        double pickRadius = Math.min(SEGMENT_PICK_MAX_BLOCKS,
                Math.max(SEGMENT_PICK_MIN_BLOCKS, SEGMENT_PICK_GUI_PX / Math.max(0.05, scale)));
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
