package io.github.teamcreating.mtrmap.integration.atlas;

import io.github.teamcreating.mtrmap.MTRMap;
import io.github.teamcreating.mtrmap.config.MTRMapConfig;
import io.github.teamcreating.mtrmap.extension.LandmarkRenderer;
import io.github.teamcreating.mtrmap.extension.OverlayHostLayout.Host;
import io.github.teamcreating.mtrmap.extension.OverlayUi;
import io.github.teamcreating.mtrmap.extension.ViewRenderer;
import io.github.teamcreating.mtrmap.integration.PlanarSceneRenderer;
import io.github.teamcreating.mtrmap.mapdata.ClientPlanarScenes;
import io.github.teamcreating.mtrmap.mapdata.MapCar;
import io.github.teamcreating.mtrmap.mapdata.MapLandmark;
import java.util.HashSet;
import java.util.Set;
import io.github.teamcreating.mtrmap.mapdata.MapDataCache;
import io.github.teamcreating.mtrmap.train.ClientTrainStream;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumSet;
import java.util.List;

/** Draw the world inside the host's clip, then draw interactive controls after native widgets. */
public final class AtlasLayers {
    private static final EnumSet<Host> verified = EnumSet.noneOf(Host.class);
    private static Frame frame;

    private record Frame(Screen screen, Host host, String dimension, MapDataCache.DimensionData data,
                         AtlasViewport view, int mouseX, int mouseY, MapCar car, List<Component> routes) {}

    private AtlasLayers() {}

    private static List<MapLandmark> lastMarkers;
    private static boolean lastEmpty;
    private static final Set<String> stations = new HashSet<>();

    public static void clear() {
        frame = null;
        lastMarkers = null;
        stations.clear();
    }

    public static boolean isAtlas(Screen screen) {
        String type = screen.getClass().getName();
        return type.equals(EmberAtlas.SCREEN) || type.equals(AntiqueAtlas.SCREEN);
    }

    static void draw(Host host, GuiGraphics g, ResourceLocation dimension, AtlasViewport v, int mx, int my) {
        var mc = Minecraft.getInstance();
        var config = MTRMapConfig.INSTANCE;
        if (mc.screen == null || mc.level == null) return;
        String key = dimension.getNamespace() + "/" + dimension.getPath();
        var data = ViewRenderer.data(MapDataCache.get(key));
        MapCar hover = null;
        List<Component> routes = List.of();
        if (config.enabled.get()) {
            double minX = v.worldX(v.left() - 16), minZ = v.worldZ(v.top() - 16);
            double maxX = v.worldX(v.right() + 16), maxZ = v.worldZ(v.bottom() + 16);
            List<MapCar> cars = config.trainCarsEnabled.get() && ViewRenderer.trains(key)
                    ? ClientTrainStream.cars(key, minX, minZ, maxX, maxZ, v.scale()) : List.of();
            var cache = host == Host.EMBER ? ClientPlanarScenes.ember(v.style()) : ClientPlanarScenes.ANTIQUE;
            var scene = cache.get(data, data.tracks, data.routePalette, data.trackPatterns, cars,
                    config.trackLinesEnabled.get(), config.routeLinesEnabled.get(), v.scale(), minX, minZ, maxX, maxZ);
            int width = g.guiWidth(), height = g.guiHeight();
            g.flush();
            PlanarSceneRenderer.drawScene(g, g.pose().last().pose(), scene, v.scale(),
                    v.worldX(width / 2.0), v.worldZ(height / 2.0), width, height);
            RenderSystem.disableCull();
            try { g.flush(); } finally { RenderSystem.enableCull(); }
            LandmarkRenderer.render(g, data, OverlayUi.routeColorIndex(data), v.scale(), v::x, v::y, width, height,
                    OverlayUi.selectedStationId(), OverlayUi.hoveredLandmarkId(mx, my), v.style().paper());
            g.flush();
            if (v.contains(mx, my) && !OverlayUi.blocks(mx, my) && !OverlayUi.hasPoint(mx, my)) {
                double x = v.worldX(mx), z = v.worldZ(my);
                hover = scene.pick(x, z);
                if (hover == null && config.routeLinesEnabled.get()) {
                    routes = PlanarSceneRenderer.pickRouteTooltip(data, x, z, v.scale());
                }
            }
            if (!data.isEmpty() && verified.add(host)) {
                MTRMap.LOGGER.info("[MTRMap] {} overlay active in {} ({} tracks, {} routes, {} landmarks)",
                        host, key, data.tracks.size(), data.routes.size(), data.landmarks.size());
            }
        }
        frame = new Frame(mc.screen, host, key, data, v, mx, my, hover, routes);
    }

    public static void finish(Screen screen, GuiGraphics g) {
        var f = frame;
        frame = null;
        if (f == null || f.screen != screen) {
            OverlayUi.clear();
            return;
        }
        g.flush();
        g.pose().pushPose();
        try {
            g.pose().translate(0, 0, 2000);
            OverlayUi.render(g, f.dimension, f.data, f.view.scale(), f.view::x, f.view::y,
                    f.mouseX, f.mouseY, f.host, f.view, f.car, f.routes);
            g.flush();
        } finally {
            g.pose().popPose();
        }
    }

    /** AA requests a fresh pin collection for hover and paint. Reuse one index across both passes. */
    public static Set<String> antiqueStations() {
        var config = MTRMapConfig.INSTANCE;
        if (frame == null || frame.host != Host.ANTIQUE || frame.screen != Minecraft.getInstance().screen
                || !config.enabled.get() || !config.showStationLandmarks.get()) return Set.of();
        boolean empty = config.showEmptyStation.get();
        if (frame.data.landmarks != lastMarkers || empty != lastEmpty) {
            lastMarkers = frame.data.landmarks;
            lastEmpty = empty;
            stations.clear();
            for (var mark : lastMarkers) {
                if (mark.type() == MapLandmark.Type.STATION && (empty || mark.hasRoutes()) && mark.id().startsWith("station:")) {
                    stations.add(mark.id().substring("station:".length()).toLowerCase(java.util.Locale.ROOT));
                }
            }
        }
        return stations;
    }
}
