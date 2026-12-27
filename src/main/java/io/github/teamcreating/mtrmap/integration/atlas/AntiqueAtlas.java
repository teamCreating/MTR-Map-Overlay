package io.github.teamcreating.mtrmap.integration.atlas;

import io.github.teamcreating.mtrmap.mapdata.PlanarMapCache.Style;

import io.github.teamcreating.mtrmap.MTRMap;
import io.github.teamcreating.mtrmap.extension.OverlayHostLayout.Host;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/** Bind AA4's optional public overlay interface in the host loader's namespace (including Connector). */
public final class AntiqueAtlas {
    private static final String GUI = "folk.sisby.antique_atlas.gui.";
    public static final String SCREEN = GUI + "AtlasScreen";
    private static boolean initialized;
    private boolean failed;

    private final Class<?> renderer = Class.forName(GUI + "AtlasRenderer");
    private final Class<?> overlay = Class.forName(GUI + "AtlasOverlay");
    private final Class<?> context = Class.forName(overlay.getName() + "$AtlasScreenRenderContext");
    private final Method screen = context.getMethod("screen"), graphics = context.getMethod("context");
    private final Method mouseX = context.getMethod("mouseX"), mouseY = context.getMethod("mouseY");
    private final Method dim = renderer.getMethod("dim"), scale = renderer.getMethod("getPixelsPerBlock");
    private final Method x = renderer.getMethod("worldXToScreenX", double.class);
    private final Method z = renderer.getMethod("worldZToScreenY", double.class);
    private final Method bookX = renderer.getMethod("bookX"), bookY = renderer.getMethod("bookY");
    private final Method width = renderer.getMethod("mapWidth"), height = renderer.getMethod("mapHeight");
    private final int borderX = renderer.getField("MAP_BORDER_WIDTH").getInt(null);
    private final int borderY = renderer.getField("MAP_BORDER_HEIGHT").getInt(null);
    private final Field state = Class.forName(SCREEN).getField("state");
    private final Field modal = state.getDeclaringClass().getField("markerModal");
    private final Method parent = modal.getType().getMethod("getParent");
    private final Field bookmarks = state.getDeclaringClass().getField("markerBookmarks");
    private final Field list = state.getDeclaringClass().getField("markerScrollBox");
    private final Method listX = list.getType().getMethod("getGuiX"), listY = list.getType().getMethod("getGuiY");
    private final Method viewport = list.getType().getMethod("getViewportSize");
    private final Class<?> tab = Class.forName(GUI + "BookmarkButton");
    private final int tabW = tab.getField("WIDTH").getInt(null), tabH = tab.getField("HEIGHT").getInt(null);
    private final int gap = renderer.getField("BOOKMARK_SPACING").getInt(null);
    private final int arrow = list.getType().getField("ARROW_SIZE").getInt(null);
    private final Object normal = renderer.getField("NORMAL").get(null);
    private final Method is = state.getType().getMethod("is", Class.forName(GUI + "core.ScreenState$State"));

    private AntiqueAtlas() throws ReflectiveOperationException {}

    public static void initialize() {
        if (initialized) return;
        initialized = true;
        if (!MTRMap.isModLoaded("antique_atlas")) return;
        try {
            new AntiqueAtlas().register();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ex) {
            MTRMap.LOGGER.warn("[MTRMap] Antique Atlas overlay API unavailable", ex);
        }
    }

    private void register() throws ReflectiveOperationException {
        Object listener = Proxy.newProxyInstance(overlay.getClassLoader(), new Class<?>[]{overlay},
                (proxy, method, args) -> switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> MTRMap.MOD_ID;
                    case "onScreenRender" -> { render(args[0]); yield null; }
                    default -> null; // No handheld or initialization overlay.
                });
        renderer.getMethod("registerOverlay", ResourceLocation.class, overlay).invoke(null,
                ResourceLocation.fromNamespaceAndPath(MTRMap.MOD_ID, "network"), listener);
    }

    private void render(Object ctx) {
        if (failed) return;
        try {
            Object map = screen.invoke(ctx);
            if (!(boolean) is.invoke(state.get(map), normal) || parent.invoke(modal.get(map)) != null) return;
            var g = (GuiGraphics) graphics.invoke(ctx);
            int bx = (int) bookX.invoke(map), by = (int) bookY.invoke(map);
            int left = bx + borderX, top = by + borderY;
            Object box = list.get(map);
            var slot = AtlasViewport.Bookmark.place((int) listX.invoke(box), (int) listY.invoke(box), tabW, tabH,
                    gap, ((java.util.List<?>) bookmarks.get(map)).size(), (int) viewport.invoke(box), arrow);
            var view = new AtlasViewport((double) x.invoke(map, 0d), (double) z.invoke(map, 0d),
                    (double) scale.invoke(map), left, top, left + (int) width.invoke(map), top + (int) height.invoke(map), slot, Style.ANTIQUE);
            var dimension = ((ResourceKey<?>) dim.invoke(map)).location();
            // AtlasScreen enters this callback in book space, with its map scissor already active.
            g.pose().pushPose();
            try {
                g.pose().translate(-bx, -by, 0);
                AtlasLayers.draw(Host.ANTIQUE, g, dimension, view, (int) mouseX.invoke(ctx), (int) mouseY.invoke(ctx));
            } finally {
                g.pose().popPose();
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            failed = true;
            MTRMap.LOGGER.warn("[MTRMap] Antique Atlas drawing disabled for this session", ex);
        }
    }
}
