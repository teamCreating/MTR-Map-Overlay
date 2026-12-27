package io.github.teamcreating.mtrmap.integration.atlas;

import io.github.teamcreating.mtrmap.mapdata.PlanarMapCache.Style;

import io.github.teamcreating.mtrmap.MTRMap;
import io.github.teamcreating.mtrmap.extension.OverlayHostLayout.Host;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Resolve the optional private camera API once. Never create a player waypoint. */
public final class EmberAtlas {
    public static final String SCREEN = "dev.tysontheember.embersatlas.client.worldmap.WorldMapScreen";
    private static EmberAtlas binding;
    private static boolean failed;
    private final Field dimension, zoom;
    private final Method x, z, markers, radius;

    private Method currentTheme, mapMode;
    private boolean themeUnavailable;

    // Read the effective mode after resource packs and server rules have resolved the theme.
    // The theme API is optional even when the camera binding is available.
    private Style style() {
        if (themeUnavailable) return Style.DEFAULT;
        try {
            if (currentTheme == null) {
                var themes = Class.forName("dev.tysontheember.embersatlas.client.Themes");
                currentTheme = themes.getMethod("current");
                mapMode = currentTheme.getReturnType().getMethod("mode");
            }
            var theme = currentTheme.invoke(null);
            if (theme == null || !(mapMode.invoke(theme) instanceof Enum<?> mode)) return Style.DEFAULT;
            return switch (mode.name()) {
                case "VANILLA" -> Style.PARCHMENT;
                case "ANTIQUE" -> Style.ANTIQUE;
                default -> Style.DEFAULT;
            };
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            themeUnavailable = true;
            MTRMap.LOGGER.warn("[MTRMap] Ember theme unavailable, using default overlay styling", ex);
            return Style.DEFAULT;
        }
    }

    private EmberAtlas(Class<?> screen) throws ReflectiveOperationException {
        dimension = screen.getDeclaredField("viewDimension");
        zoom = screen.getDeclaredField("zoom");
        x = screen.getDeclaredMethod("toScreenX", double.class);
        z = screen.getDeclaredMethod("toScreenZ", double.class);
        markers = screen.getDeclaredMethod("markersShown");
        radius = Class.forName("dev.tysontheember.embersatlas.client.ClientRules").getMethod("revealRadius");
        for (var member : List.of(dimension, zoom, x, z, markers)) member.setAccessible(true);
    }

    public static void render(Object screen, GuiGraphics g, int mx, int my) {
        if (failed) return;
        try {
            if (binding == null) binding = new EmberAtlas(screen.getClass());
            binding.draw(screen, g, mx, my);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            failed = true;
            MTRMap.LOGGER.warn("[MTRMap] Ember's Atlas integration disabled for this session", ex);
        }
    }

    private void draw(Object screen, GuiGraphics g, int mx, int my) throws ReflectiveOperationException {
        var dim = (ResourceLocation) dimension.get(null);
        if (dim == null || !(boolean) markers.invoke(screen)) return;
        double scale = zoom.getFloat(null);
        double ox = (double) x.invoke(screen, 0d), oy = (double) z.invoke(screen, 0d);
        int left = 0, top = 0, right = g.guiWidth(), bottom = g.guiHeight();
        int blocks = (int) radius.invoke(null);
        if (blocks > 0) {
            var player = Minecraft.getInstance().player;
            if (player == null || !dim.equals(player.level().dimension().location())) return;
            int px = (int) (double) x.invoke(screen, player.getX());
            int py = (int) (double) z.invoke(screen, player.getZ());
            int r = (int) (blocks * scale);
            left = Math.max(left, px - r);
            top = Math.max(top, py - r);
            right = Math.min(right, px + r);
            bottom = Math.min(bottom, py + r);
            if (right <= left || bottom <= top) return;
        }
        AtlasLayers.draw(Host.EMBER, g, dim, new AtlasViewport(ox, oy, scale, left, top, right, bottom, null, style()), mx, my);
    }
}
