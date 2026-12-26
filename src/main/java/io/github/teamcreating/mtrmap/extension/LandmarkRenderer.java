package io.github.teamcreating.mtrmap.extension;

import io.github.teamcreating.mtrmap.mixin.client.GuiGraphicsAccessor;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.teamcreating.mtrmap.config.MTRMapConfig;
import io.github.teamcreating.mtrmap.mapdata.MapDataCache;
import io.github.teamcreating.mtrmap.mapdata.MapLandmark;
import io.github.teamcreating.mtrmap.mapdata.AtlasInk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.DoubleBinaryOperator;

/** Unified procedural vector renderer for station roundels, platform badges, and depot diamonds across both map hosts. */
public final class LandmarkRenderer {

    private static final int CASING_COLOR = 0x141C26;
    private static final int CORE_WHITE = 0xFFFFFF;
    private static final int EMPTY_RING_COLOR = 0x8D96A5;
    private static final int EMPTY_CORE_COLOR = 0x232A36;
    private static final int PLATFORM_FALLBACK_COLOR = 0xDCE4EE;
    private static final int PLATFORM_EMPTY_COLOR = 0x7A8494;
    private static final int BADGE_BG_COLOR = 0x18202C;
    private static final int BADGE_TEXT_COLOR = 0xF4F6FA;
    private static final int DEPOT_ACTIVE_COLOR = 0xD99B38;
    private static final int DEPOT_EMPTY_COLOR = 0x8F7549;
    private static final int DEPOT_INNER_COLOR = 0x1D2430;
    private static final int DEPOT_CENTER_COLOR = 0xF7CE76;
    private static final int SELECTED_HALO_COLOR = 0xFFE066;
    private static final int HOVERED_HALO_COLOR = 0xFFFFFF;
    private static final int[] EMPTY_COLORS = new int[0];

    private record DrawItem(
            MapLandmark landmark,
            double sx,
            double sy,
            int[] routeColors,
            double radius,
            double alpha,
            boolean selected,
            boolean hovered,
            String badgeText,
            float badgeTextScale,
            double badgeHalfW,
            double badgeHalfH) {
        boolean highlighted() {
            return selected || hovered;
        }
    }

    private record BadgeLabel(double centerX, double centerY, String text, float textScale, int alpha) {
    }

    private LandmarkRenderer() {
    }

    public static void render(
            GuiGraphics graphics,
            MapDataCache.DimensionData data,
            LandmarkStyle.RouteColorIndex colorIndex,
            double scale,
            DoubleBinaryOperator projectX,
            DoubleBinaryOperator projectY,
            int screenW,
            int screenH,
            String selectedStationId,
            String hoveredLandmarkId) {
        render(graphics, data, colorIndex, scale, projectX, projectY, screenW, screenH, selectedStationId, hoveredLandmarkId, false);
    }

    public static void render(GuiGraphics graphics, MapDataCache.DimensionData data, LandmarkStyle.RouteColorIndex colorIndex,
            double scale, DoubleBinaryOperator projectX, DoubleBinaryOperator projectY, int screenW, int screenH,
            String selectedStationId, String hoveredLandmarkId, boolean antique) {
        final MTRMapConfig config = MTRMapConfig.INSTANCE;
        if (!config.enabled.get() || data == null || data.landmarks.isEmpty()) {
            return;
        }
        final boolean showStations = config.showStationLandmarks.get();
        final boolean showPlatforms = config.showPlatformLandmarks.get();
        final boolean showDepots = config.showDepotLandmarks.get();
        final boolean showEmpty = config.showEmptyStation.get();
        final double platformAlpha = LandmarkStyle.platformAlpha(scale);
        final double depotAlpha = LandmarkStyle.depotAlpha(scale);
        final LandmarkStyle.RouteColorIndex colors = colorIndex == null ? LandmarkStyle.RouteColorIndex.EMPTY : colorIndex;
        final Font font = Minecraft.getInstance().font;

        final List<LandmarkStyle.StationFootprint> stationFootprints = new ArrayList<>();
        final List<DrawItem> candidates = new ArrayList<>();

        for (MapLandmark landmark : data.landmarks) {
            final MapLandmark.Type type = landmark.type();
            if (!landmark.hasRoutes() && !showEmpty && type != MapLandmark.Type.DEPOT) {
                continue;
            }
            final double alpha = switch (type) {
                case STATION -> showStations ? 1.0 : 0.0;
                case PLATFORM -> showPlatforms ? platformAlpha : 0.0;
                case DEPOT -> showDepots ? depotAlpha : 0.0;
            };
            if (alpha <= 0.0) {
                continue;
            }

            final double sx = projectX.applyAsDouble(landmark.x(), landmark.z());
            final double sy = projectY.applyAsDouble(landmark.x(), landmark.z());
            if (!Double.isFinite(sx) || !Double.isFinite(sy)
                    || sx < -24 || sy < -24 || sx > screenW + 24 || sy > screenH + 24) {
                continue;
            }

            final boolean selected = type == MapLandmark.Type.STATION
                    && selectedStationId != null
                    && selectedStationId.equals(canonicalStationId(landmark.id()));
            final boolean hovered = hoveredLandmarkId != null && hoveredLandmarkId.equals(landmark.id());
            final boolean highlighted = selected || hovered;

            final int[] routeColors = type == MapLandmark.Type.DEPOT ? EMPTY_COLORS : colors.distinctRouteColors(landmark);
            final String badgeText = type == MapLandmark.Type.PLATFORM
                    ? LandmarkStyle.platformBadgeText(landmark, scale)
                    : "";
            float badgeScale = 0.75f;
            double badgeHalfW = 0;
            double badgeHalfH = 0;
            final double radius;
            if (type == MapLandmark.Type.STATION) {
                radius = LandmarkStyle.stationRadius(scale, routeColors.length, landmark.hasRoutes(), highlighted);
                stationFootprints.add(new LandmarkStyle.StationFootprint(sx, sy, radius));
            } else if (type == MapLandmark.Type.DEPOT) {
                radius = LandmarkStyle.depotRadius(scale, highlighted);
            } else if (!badgeText.isEmpty()) {
                badgeScale = scale >= 2.2 ? 1.0f : 0.75f;
                final double tw = font.width(badgeText) * badgeScale;
                badgeHalfW = Math.max(7.0, tw * 0.5 + 5.0) + (highlighted ? 0.6 : 0.0);
                badgeHalfH = (badgeScale >= 0.99f ? 5.75 : 4.75) + (highlighted ? 0.5 : 0.0);
                radius = Math.max(badgeHalfW, badgeHalfH);
            } else {
                radius = LandmarkStyle.platformRadius(scale, highlighted);
            }

            candidates.add(new DrawItem(landmark, sx, sy, routeColors, radius, alpha, selected, hovered,
                    badgeText, badgeScale, badgeHalfW, badgeHalfH));
        }

        if (candidates.isEmpty()) {
            return;
        }

        final List<DrawItem> drawList = new ArrayList<>(candidates.size());
        for (DrawItem item : candidates) {
            if (item.landmark.type() == MapLandmark.Type.PLATFORM
                    && LandmarkStyle.isPlatformOccludedByStation(item.sx, item.sy, stationFootprints)) {
                continue;
            }
            drawList.add(item);
        }
        if (drawList.isEmpty()) {
            return;
        }

        drawList.sort(Comparator.comparingInt(item ->
                LandmarkStyle.drawPriority(item.landmark, item.routeColors.length, item.highlighted())));

        final Matrix4f matrix = new Matrix4f(graphics.pose().last().pose());
        final VertexConsumer consumer = ((GuiGraphicsAccessor) graphics).mtrmap$getBufferSource().getBuffer(RenderType.gui());
        final List<BadgeLabel> badgeLabels = new ArrayList<>();

        for (DrawItem item : drawList) {
            switch (item.landmark.type()) {
                case DEPOT -> drawDepot(consumer, matrix, item);
                case PLATFORM -> drawPlatform(consumer, matrix, item, badgeLabels);
                case STATION -> {
                    if (antique) stamp(consumer, matrix, item, scale);
                    else drawStation(consumer, matrix, item, scale);
                }
            }
        }

        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        ((GuiGraphicsAccessor) graphics).mtrmap$getBufferSource().endBatch(RenderType.gui());
        RenderSystem.enableCull();

        if (!badgeLabels.isEmpty()) {
            final var pose = graphics.pose();
            pose.pushPose();
            try {
                pose.translate(0.0f, 0.0f, 2.0f);
                for (BadgeLabel badge : badgeLabels) {
                    pose.pushPose();
                    pose.translate((float) badge.centerX, (float) badge.centerY, 0.0f);
                    pose.scale(badge.textScale, badge.textScale, 1.0f);
                    final int halfWidth = font.width(badge.text) / 2;
                    final int textColor = (Math.max(16, badge.alpha) << 24) | BADGE_TEXT_COLOR;
                    graphics.drawString(font, badge.text, -halfWidth, -3, textColor, false);
                    pose.popPose();
                }
                graphics.flush();
            } finally {
                pose.popPose();
            }
        }
    }

    private static void stamp(VertexConsumer out, Matrix4f pose, DrawItem item, double scale) {
        double x = Math.round(item.sx), y = Math.round(item.sy);
        boolean small = LandmarkStyle.isStationMicroDot(scale);
        double r = small ? 2 : Math.round(item.radius);
        int alpha = toAlpha(item.alpha);
        int pigment = item.routeColors.length == 0 ? AtlasInk.OAK : AtlasInk.pigment(item.routeColors[0]);
        if (item.highlighted()) {
            for (int sign : new int[]{-1, 1}) {
                double dx = x + sign * (r + 2), dy = y + sign * (r + 2);
                fillDiamond(out, pose, dx, y, 2.3, AtlasInk.INK, alpha);
                fillDiamond(out, pose, dx, y, 1.4, AtlasInk.GOLD, alpha);
                fillDiamond(out, pose, x, dy, 2.3, AtlasInk.INK, alpha);
                fillDiamond(out, pose, x, dy, 1.4, AtlasInk.GOLD, alpha);
            }
        }
        fillDisc(out, pose, x, y, r + .7, 12, AtlasInk.PAPER, alpha);
        fillDisc(out, pose, x, y, r, 12, AtlasInk.INK, alpha);
        fillDisc(out, pose, x, y, r - 1, 12, AtlasInk.PAPER, alpha);
        if (small) return;
        double core = Math.max(1, r * .43);
        if (item.routeColors.length > 1) {
            int[] colors = new int[item.routeColors.length];
            for (int i = 0; i < colors.length; i++) colors[i] = AtlasInk.pigment(item.routeColors[i]);
            fillSegmentedRing(out, pose, x, y, core * .32, core + .55, colors, alpha);
        } else fillDisc(out, pose, x, y, core, 8, pigment, alpha);
    }

    private static void drawStation(VertexConsumer consumer, Matrix4f matrix, DrawItem item, double scale) {
        final double cx = item.sx;
        final double cy = item.sy;
        final double r = item.radius;
        final int alpha = toAlpha(item.alpha);

        if (item.highlighted()) {
            final int haloColor = item.selected ? SELECTED_HALO_COLOR : HOVERED_HALO_COLOR;
            final int haloAlpha = toAlpha(item.alpha * (item.selected ? (170.0 / 255.0) : (145.0 / 255.0)));
            fillRing(consumer, matrix, cx, cy, r + 0.5, r + 2.4, 24, haloColor, haloAlpha);
        }

        fillDisc(consumer, matrix, cx, cy, r, 24, CASING_COLOR, alpha);
        final double stroke = clamp(r * 0.19, 0.9, 1.6);

        if (!item.landmark.hasRoutes()) {
            final double innerR = r * 0.55;
            fillRing(consumer, matrix, cx, cy, innerR, Math.max(innerR + 0.5, r - stroke), 24, EMPTY_RING_COLOR, alpha);
            fillDisc(consumer, matrix, cx, cy, innerR, 16, EMPTY_CORE_COLOR, alpha);
            return;
        }

        final int[] colors = item.routeColors;
        if (LandmarkStyle.isStationMicroDot(scale)) {
            final int dotColor = colors.length > 0 ? colors[0] : LandmarkStyle.DEFAULT_ROUTE_COLOR;
            fillDisc(consumer, matrix, cx, cy, Math.max(1.2, r - 0.9), 16, dotColor, alpha);
            fillDisc(consumer, matrix, cx, cy, Math.max(0.7, r * 0.44), 16, CORE_WHITE, alpha);
            return;
        }

        final double rOut = Math.max(1.5, r - stroke);
        if (colors.length >= 2) {
            final double rIn = r * 0.50;
            fillSegmentedRing(consumer, matrix, cx, cy, rIn, rOut, colors, alpha);
            fillDisc(consumer, matrix, cx, cy, r * 0.54, 16, CORE_WHITE, alpha);
            if (r >= 6.0) {
                fillDisc(consumer, matrix, cx, cy, r * 0.18, 16, CASING_COLOR, alpha);
            }
        } else {
            final int ringColor = colors.length == 1 ? colors[0] : LandmarkStyle.DEFAULT_ROUTE_COLOR;
            fillRing(consumer, matrix, cx, cy, r * 0.48, rOut, 24, ringColor, alpha);
            fillDisc(consumer, matrix, cx, cy, r * 0.52, 16, CORE_WHITE, alpha);
        }
    }

    private static void drawPlatform(
            VertexConsumer consumer,
            Matrix4f matrix,
            DrawItem item,
            List<BadgeLabel> badgeLabels) {
        final double cx = item.sx;
        final double cy = item.sy;
        final int alpha = toAlpha(item.alpha);
        final int[] colors = item.routeColors;
        final int bodyColor = !item.landmark.hasRoutes()
                ? PLATFORM_EMPTY_COLOR
                : (colors.length == 1 ? colors[0] : PLATFORM_FALLBACK_COLOR);

        if (!item.badgeText.isEmpty()) {
            final double hw = item.badgeHalfW;
            final double hh = item.badgeHalfH;
            final double chamfer = Math.min(2.2, hh * 0.42);
            if (item.highlighted()) {
                final int haloColor = item.selected ? SELECTED_HALO_COLOR : HOVERED_HALO_COLOR;
                final int haloAlpha = toAlpha(item.alpha * (item.selected ? (170.0 / 255.0) : (145.0 / 255.0)));
                fillChamferedRect(consumer, matrix, cx, cy, hw + 1.8, hh + 1.8, chamfer + 0.6, haloColor, haloAlpha);
            }
            fillChamferedRect(consumer, matrix, cx, cy, hw, hh, chamfer, CASING_COLOR, alpha);
            fillChamferedRect(consumer, matrix, cx, cy, hw - 1.0, hh - 1.0, Math.max(0.8, chamfer - 0.5),
                    BADGE_BG_COLOR, alpha);
            final int accentColor = !item.landmark.hasRoutes()
                    ? PLATFORM_EMPTY_COLOR
                    : (colors.length > 0 ? colors[0] : PLATFORM_FALLBACK_COLOR);
            fillRect(consumer, matrix, cx - hw + 1.2, cy - hh + 1.4, cx - hw + 3.4, cy + hh - 1.4, accentColor, alpha);
            badgeLabels.add(new BadgeLabel(cx + 1.2, cy, item.badgeText, item.badgeTextScale, alpha));
            return;
        }

        final double r = item.radius;
        if (item.highlighted()) {
            final int haloColor = item.selected ? SELECTED_HALO_COLOR : HOVERED_HALO_COLOR;
            final int haloAlpha = toAlpha(item.alpha * (item.selected ? (170.0 / 255.0) : (145.0 / 255.0)));
            fillChamferedRect(consumer, matrix, cx, cy, r + 1.8, r + 1.8, (r + 1.8) * 0.34, haloColor, haloAlpha);
        }
        fillChamferedRect(consumer, matrix, cx, cy, r, r, r * 0.34, CASING_COLOR, alpha);
        final double stroke = clamp(r * 0.26, 0.9, 1.25);
        final double innerR = Math.max(1.0, r - stroke);
        fillChamferedRect(consumer, matrix, cx, cy, innerR, innerR, innerR * 0.28, bodyColor, alpha);
        final double pipR = Math.max(0.85, innerR * 0.36);
        final int pipColor = LandmarkStyle.isBrightColor(bodyColor) ? CASING_COLOR : CORE_WHITE;
        fillChamferedRect(consumer, matrix, cx, cy, pipR, pipR, pipR * 0.25, pipColor, alpha);
    }

    private static void drawDepot(VertexConsumer consumer, Matrix4f matrix, DrawItem item) {
        final double cx = item.sx;
        final double cy = item.sy;
        final double r = item.radius;
        final int alpha = toAlpha(item.alpha);

        if (item.highlighted()) {
            final int haloColor = item.selected ? SELECTED_HALO_COLOR : HOVERED_HALO_COLOR;
            final int haloAlpha = toAlpha(item.alpha * (item.selected ? (170.0 / 255.0) : (145.0 / 255.0)));
            fillDiamond(consumer, matrix, cx, cy, r + 2.2, haloColor, haloAlpha);
        }

        fillDiamond(consumer, matrix, cx, cy, r, CASING_COLOR, alpha);
        final int goldColor = item.landmark.hasRoutes() ? DEPOT_ACTIVE_COLOR : DEPOT_EMPTY_COLOR;
        fillDiamond(consumer, matrix, cx, cy, Math.max(1.4, r - 1.1), goldColor, alpha);
        fillDiamond(consumer, matrix, cx, cy, Math.max(0.9, r * 0.52), DEPOT_INNER_COLOR, alpha);
        fillDiamond(consumer, matrix, cx, cy, Math.max(0.6, r * 0.22), DEPOT_CENTER_COLOR, alpha);
    }

    private static void fillDisc(VertexConsumer consumer, Matrix4f matrix, double cx, double cy, double r,
            int segments, int rgb, int alpha) {
        if (r <= 0.05 || alpha <= 0) {
            return;
        }
        final int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
        final double step = (Math.PI * 2.0) / segments;
        final double base = -Math.PI * 0.5;
        for (int k = 0; k < segments; k += 2) {
            final double a0 = base + step * k;
            final double a1 = base + step * (k + 1);
            final double a2 = base + step * (k + 2);
            quad(consumer, matrix,
                    cx, cy,
                    cx + Math.cos(a0) * r, cy + Math.sin(a0) * r,
                    cx + Math.cos(a1) * r, cy + Math.sin(a1) * r,
                    cx + Math.cos(a2) * r, cy + Math.sin(a2) * r,
                    cr, cg, cb, alpha);
        }
    }

    private static void fillRing(VertexConsumer consumer, Matrix4f matrix, double cx, double cy,
            double rIn, double rOut, int segments, int rgb, int alpha) {
        if (rOut <= rIn || alpha <= 0) {
            return;
        }
        final int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
        final double step = (Math.PI * 2.0) / segments;
        final double base = -Math.PI * 0.5;
        for (int i = 0; i < segments; i++) {
            final double a0 = base + step * i;
            final double a1 = base + step * (i + 1);
            final double c0 = Math.cos(a0), s0 = Math.sin(a0);
            final double c1 = Math.cos(a1), s1 = Math.sin(a1);
            quad(consumer, matrix,
                    cx + c0 * rIn, cy + s0 * rIn,
                    cx + c0 * rOut, cy + s0 * rOut,
                    cx + c1 * rOut, cy + s1 * rOut,
                    cx + c1 * rIn, cy + s1 * rIn,
                    cr, cg, cb, alpha);
        }
    }

    private static void fillSegmentedRing(VertexConsumer consumer, Matrix4f matrix, double cx, double cy,
            double rIn, double rOut, int[] colors, int alpha) {
        if (rOut <= rIn || alpha <= 0 || colors.length == 0) {
            return;
        }
        final int segments = 24;
        final double step = (Math.PI * 2.0) / segments;
        final double base = -Math.PI * 0.5;
        for (int i = 0; i < segments; i++) {
            final int rgb = colors[(i * colors.length) / segments];
            final int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
            final double a0 = base + step * i;
            final double a1 = base + step * (i + 1);
            final double c0 = Math.cos(a0), s0 = Math.sin(a0);
            final double c1 = Math.cos(a1), s1 = Math.sin(a1);
            quad(consumer, matrix,
                    cx + c0 * rIn, cy + s0 * rIn,
                    cx + c0 * rOut, cy + s0 * rOut,
                    cx + c1 * rOut, cy + s1 * rOut,
                    cx + c1 * rIn, cy + s1 * rIn,
                    cr, cg, cb, alpha);
        }
    }

    private static void fillChamferedRect(VertexConsumer consumer, Matrix4f matrix, double cx, double cy,
            double halfW, double halfH, double chamfer, int rgb, int alpha) {
        if (halfW <= 0.05 || halfH <= 0.05 || alpha <= 0) {
            return;
        }
        final int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
        final double c = Math.max(0.0, Math.min(chamfer, Math.min(halfW, halfH) * 0.6));
        if (c < 0.05) {
            fillRect(consumer, matrix, cx - halfW, cy - halfH, cx + halfW, cy + halfH, rgb, alpha);
            return;
        }
        // Top trapezoid
        quad(consumer, matrix,
                cx - halfW + c, cy - halfH,
                cx + halfW - c, cy - halfH,
                cx + halfW, cy - halfH + c,
                cx - halfW, cy - halfH + c,
                cr, cg, cb, alpha);
        // Middle band
        quad(consumer, matrix,
                cx - halfW, cy - halfH + c,
                cx + halfW, cy - halfH + c,
                cx + halfW, cy + halfH - c,
                cx - halfW, cy + halfH - c,
                cr, cg, cb, alpha);
        // Bottom trapezoid
        quad(consumer, matrix,
                cx - halfW, cy + halfH - c,
                cx + halfW, cy + halfH - c,
                cx + halfW - c, cy + halfH,
                cx - halfW + c, cy + halfH,
                cr, cg, cb, alpha);
    }

    private static void fillRect(VertexConsumer consumer, Matrix4f matrix,
            double x1, double y1, double x2, double y2, int rgb, int alpha) {
        if (x2 <= x1 || y2 <= y1 || alpha <= 0) {
            return;
        }
        final int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
        quad(consumer, matrix, x1, y1, x2, y1, x2, y2, x1, y2, cr, cg, cb, alpha);
    }

    private static void fillDiamond(VertexConsumer consumer, Matrix4f matrix, double cx, double cy, double r,
            int rgb, int alpha) {
        if (r <= 0.05 || alpha <= 0) {
            return;
        }
        final int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF;
        quad(consumer, matrix, cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy, cr, cg, cb, alpha);
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix,
            double x1, double y1, double x2, double y2, double x3, double y3, double x4, double y4,
            int r, int g, int b, int alpha) {
        consumer.addVertex(matrix, (float) x1, (float) y1, 0.0f).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, (float) x2, (float) y2, 0.0f).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, (float) x3, (float) y3, 0.0f).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, (float) x4, (float) y4, 0.0f).setColor(r, g, b, alpha);
    }

    private static String canonicalStationId(String id) {
        if (id == null || !id.startsWith("station:")) {
            return "";
        }
        try {
            return Long.toUnsignedString(Long.parseUnsignedLong(id.substring(8), 16), 16);
        } catch (NumberFormatException ignored) {
            return "";
        }
    }

    private static int toAlpha(double alpha) {
        return Math.max(0, Math.min(255, (int) Math.round(alpha * 255.0)));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
