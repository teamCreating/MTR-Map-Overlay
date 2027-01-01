package io.github.teamcreating.mtrmap.extension;

import io.github.teamcreating.mtrmap.navigation.client.NavigationClient;
import io.github.teamcreating.mtrmap.navigation.client.ui.framework.UiContext;
import io.github.teamcreating.mtrmap.navigation.client.ui.workspace.TopologyCanvasPane;
import io.github.teamcreating.mtrmap.navigation.core.ui.UiRect;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The built-in map uses the same sidebar, session, shortcuts and selection as map hosts. */
public final class NavigationMapScreen extends Screen {
    private final MapNavigation panel = new MapNavigation(this::onClose);
    private final TopologyCanvasPane map = new TopologyCanvasPane(panel);

    public NavigationMapScreen() { super(Component.translatable("mtrnav.title")); }

    void openDrawer(io.github.teamcreating.mtrmap.navigation.client.ui.framework.SlideDrawer drawer) {
        panel.openDrawer(drawer);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() { panel.tick(); }
    @Override public void removed() { panel.dispose(); }

    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        var safe = new OverlayHostLayout.Rect(8, 8, width - 42, height - 16);
        var ctx = panel.contains(mx, my) ? new UiContext(-1000, -1000, delta, System.nanoTime())
                : new UiContext(mx, my, delta, System.nanoTime());
        map.layout(new UiRect(0, 0, width, height));
        var window = panel.layout(safe);
        map.setPanel(new UiRect(window.x(), window.y(), window.w(), window.h()),
                panel.collapsed() ? 0 : NavigationPanelLayout.mapInset(window, width));
        var trip = NavigationClient.tracking;
        map.render(g, ctx, trip == null ? panel.selectedJourney() : trip.journey(), trip == null ? panel.selectedReference() : null);
        ctx.flushTooltip(g, width);
        g.flush();
        g.pose().pushPose();
        g.pose().translate(0, 0, 150);
        try { panel.render(g, safe, mx, my, false); }
        finally { g.pose().popPose(); }
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        return panel.down(x, y, button) || map.mouseClicked(x, y, button);
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        return panel.up(x, y, button) || map.mouseReleased(x, y, button);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (panel.captured()) { panel.pointer(x, y); return true; }
        return map.mouseDragged(x, y, button);
    }
    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        return panel.wheel(x, y, dy) || map.mouseScrolled(x, y, dy);
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (!panel.typing() && NavigationClient.isOpenKey.test(key, scan)) { onClose(); return true; }
        return panel.key(key, modifiers) || super.keyPressed(key, scan, modifiers);
    }
    @Override public boolean charTyped(char value, int modifiers) {
        if (!panel.typing()) return false;
        panel.type(value, modifiers);
        return true;
    }
}
