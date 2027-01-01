package io.github.teamcreating.mtrmap.extension;

import io.github.teamcreating.mtrmap.MTRMap;
import io.github.teamcreating.mtrmap.mixin.client.MapKeyAccess;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import java.util.EnumMap;
import static io.github.teamcreating.mtrmap.extension.OverlayHostLayout.Host;

/** A request belongs to one world. Consume it only after the host actually renders its map. */
public final class NavigationMaps {
    private static Host lastHost;
    private static int pending;
    private static KeyMapping requested;
    private NavigationMaps() {}


    public static void open() {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (OverlayUi.toggleNavigation()) return;
        if (mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen) mc.setScreen(null);
        if (pending > 0 || mc.screen != null) return;
        var bindings = new EnumMap<Host, KeyMapping>(Host.class);
        for (var key : mc.options.keyMappings) {
            Host host = switch (key.getName()) {
                case "gui.xaero_open_map" -> Host.XAERO;
                case "key.journeymap.map_toggle_alt" -> Host.JOURNEYMAP;
                case "key.embersatlas.open_world_map" -> Host.EMBER;
                case "key.antique_atlas.open" -> Host.ANTIQUE;
                default -> null;
            };
            if (host != null) bindings.put(host, key);
        }
        Host host = NavigationPanelLayout.preferredHost(lastHost, bindings.keySet());
        if (host != null) {
            pending = 40;
            try {
                if (host == Host.XAERO) {
                    if (Xaero.open()) return;
                } else {
                    // Trigger only this binding, even if several maps share M.
                    requested = bindings.get(host);
                    var access = (MapKeyAccess) requested;
                    access.mtrmap$setClicks(access.mtrmap$clicks() + 1);
                    return;
                }
            } catch (RuntimeException | LinkageError e) {
                MTRMap.LOGGER.warn("Could not open {} for navigation", host, e);
            }
        }
        fallback();
    }

    static boolean rendered(Host host) {
        lastHost = host;
        if (pending == 0) return false;
        reset();
        return true;
    }

    public static void tick() {
        if (pending == 0) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) { reset(); return; }
        if (--pending == 0) {
            if (mc.screen == null) fallback();
            else reset();
        }
    }

    public static void reset() {
        pending = 0;
        if (requested != null) {
            requested.consumeClick();
            requested = null;
        }
    }

    private static void fallback() {
        reset();
        Minecraft.getInstance().setScreen(new NavigationMapScreen());
    }

    static void frame(java.util.List<io.github.teamcreating.mtrmap.navigation.core.Model.Station> stops, OverlayHostLayout.Rect panel) {
        if (lastHost != Host.XAERO) return;
        var mc = Minecraft.getInstance();
        if (!(mc.screen instanceof io.github.teamcreating.mtrmap.mixin.client.xaero.XaeroWorldMapAccessor camera)) return;
        var xs = stops.stream().mapToLong(s -> s.x()).summaryStatistics();
        var zs = stops.stream().mapToLong(s -> s.z()).summaryStatistics();
        var window = mc.getWindow();
        int inset = NavigationPanelLayout.mapInset(panel, window.getGuiScaledWidth());
        double scale = Math.min((window.getGuiScaledWidth() - Math.abs(inset) - 80.0) / Math.max(1, xs.getMax() - xs.getMin()),
                (window.getGuiScaledHeight() - 110.0) / Math.max(1, zs.getMax() - zs.getMin()));
        if (scale <= 0) return;
        scale = Math.clamp(scale, 0.02, 2.0);
        if (camera.getScale() <= 0) return;
        // Xaero recomputes the rendered scale from userScale on each frame.
        double target = scale * window.getGuiScale();
        double userScale = camera.mtrmap$getUserScale() * target / camera.getScale();
        io.github.teamcreating.mtrmap.mixin.client.xaero.XaeroWorldMapAccessor.mtrmap$setDestinationScale(userScale);
        camera.mtrmap$setUserScale(userScale);
        camera.setScale(target);
        camera.setCameraX((xs.getMin() + xs.getMax() - inset / scale) / 2.0);
        camera.setCameraZ((zs.getMin() + zs.getMax()) / 2.0);
    }

    private static final class Xaero {
        static boolean open() {
            var session = xaero.map.WorldMapSession.getCurrentSession();
            if (session == null || !session.isUsable()) return false;
            session.getControlsHandler().keyDown(xaero.map.controls.ControlsRegister.keyOpenMap, false, false);
            return Minecraft.getInstance().screen != null;
        }
    }
}
