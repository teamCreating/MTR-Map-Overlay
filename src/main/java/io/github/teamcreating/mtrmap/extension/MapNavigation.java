package io.github.teamcreating.mtrmap.extension;

import io.github.teamcreating.mtrmap.navigation.client.NavigationClient;
import io.github.teamcreating.mtrmap.navigation.client.OverlayBridge;
import io.github.teamcreating.mtrmap.navigation.client.UiBridge;
import io.github.teamcreating.mtrmap.navigation.client.ui.framework.*;
import io.github.teamcreating.mtrmap.navigation.client.ui.workspace.*;
import io.github.teamcreating.mtrmap.navigation.core.ui.UiRect;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Hosts the same compact planner and board without replacing the underlying map screen. */
final class MapNavigation implements WorkspaceHost {
    private final JourneyPlanView plan = new JourneyPlanView(this);
    private final PidsBoardView board = new PidsBoardView(this);
    private UiView view = plan;
    private SlideDrawer drawer;
    private UiRect panel = UiRect.EMPTY;
    private boolean collapsed, captured, keyboard;
    private String pendingOrigin = "", pendingDestination = "";
    private int pendingTicks;
    private double lastX, lastY;

    MapNavigation() {
        UiBridge.notifyNativeOpened();
        plan.onActivate();
        plan.setRightModeTopology(false);
    }

    @Override public boolean embedded() { return true; }
    boolean boardVisible() { return view == board; }
    boolean contains(double x, double y) { return drawer != null || panel.contains(x, y); }
    boolean typing() { return drawer != null ? drawer.isTyping() : keyboard && !collapsed && view.isTyping(); }

    void navigate(String dimension, String station) {
        switchTab(Tab.PLAN);
        pendingDestination = "";
        plan.openExternalDestination(dimension, station);
    }

    void tick() {
        if (view == plan && pendingTicks > 0) {
            var catalog = NavigationClient.catalog;
            if (catalog != null) {
                if (!pendingOrigin.isEmpty() && catalog.station(pendingOrigin) != null) {
                    plan.setStation(pendingOrigin, true);
                    pendingOrigin = "";
                }
                if (!pendingDestination.isEmpty() && catalog.station(pendingDestination) != null) {
                    plan.setStation(pendingDestination, false);
                    pendingDestination = "";
                }
            }
            if (--pendingTicks == 0 && (!pendingOrigin.isEmpty() || !pendingDestination.isEmpty())) {
                pendingOrigin = pendingDestination = "";
                NavigationClient.status = "mtrnav.station_refreshed";
            }
        }
        view.tick();
        if (drawer != null) drawer.tick();
    }

    void render(GuiGraphics g, OverlayHostLayout.Rect safe, int mx, int my, boolean paper) {
        var area = NavigationPanelLayout.fit(safe, collapsed, boardVisible());
        panel = new UiRect(area.x(), area.y(), area.w(), area.h());
        if (paper) Manuscript.sheet(g, area.x(), area.y(), area.w(), area.h());
        else OverlayTheme.frame(g, area.x(), area.y(), area.w(), area.h());
        int color = paper ? Manuscript.INK : OverlayTheme.TITLE;
        OverlayTheme.labelEllipsis(g, Component.translatable(boardVisible() ? "mtrnav.departures" : "mtrnav.query_tab"),
                area.x()+7, area.y()+6, area.w()-48, color);
        OverlayTheme.labelEllipsis(g, Component.literal(collapsed ? "+" : "−"), area.right()-35, area.y()+6, 14, color);
        OverlayTheme.labelEllipsis(g, Component.literal("×"), area.right()-16, area.y()+6, 14, color);
        if (collapsed) return;
        var ctx = new UiContext(mx, my, 0, System.nanoTime());
        view.layout(panel.trimTop(18));
        g.enableScissor(area.x(), area.y()+18, area.right(), area.bottom());
        try {
            view.render(g, drawer == null ? ctx : new UiContext(-1000, -1000, 0, ctx.nowNanos));
        } finally {
            g.disableScissor();
        }
        if (drawer != null) {
            drawer.layout(new UiRect(safe.x(), safe.y(), safe.w(), safe.h()));
            drawer.render(g, ctx);
        }
        ctx.flushTooltip(g, g.guiWidth());
    }

    boolean down(double x, double y, int button) {
        keyboard = contains(x, y);
        if (!keyboard) return false;
        lastX = x;
        lastY = y;
        captured = true;
        if (drawer != null) drawer.mouseClicked(x, y, button);
        else if (y < panel.y()+18) {
            if (button == 0) {
                if (x >= panel.right()-20) closeWorkspace();
                else collapsed = !collapsed;
            }
        } else if (!collapsed) view.mouseClicked(x, y, button);
        return true;
    }

    void pointer(double x, double y) {
        if (!captured || collapsed) return;
        if (drawer != null) drawer.mouseDragged(x, y, 0, x-lastX, y-lastY);
        else view.mouseDragged(x, y, 0, x-lastX, y-lastY);
        lastX = x;
        lastY = y;
    }

    boolean up(double x, double y, int button) {
        if (!captured) return false;
        captured = false;
        if (drawer != null) drawer.mouseReleased(x, y, button);
        else if (!collapsed) view.mouseReleased(x, y, button);
        return true;
    }

    boolean wheel(double x, double y, double amount) {
        if (!contains(x, y)) return false;
        if (drawer != null) drawer.mouseScrolled(x, y, 0, amount);
        else if (!collapsed) view.mouseScrolled(x, y, 0, amount);
        return true;
    }

    boolean key(int key, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (drawer != null) closeDrawer();
            else closeWorkspace();
            return true;
        }
        if (drawer != null) {
            drawer.keyPressed(key, 0, modifiers);
            return true;
        }
        return keyboard && !collapsed && (view.keyPressed(key, 0, modifiers) || view.isTyping());
    }

    void type(char value, int modifiers) {
        if (drawer != null) drawer.charTyped(value, modifiers);
        else view.charTyped(value, modifiers);
    }

    @Override public void switchTab(Tab tab) {
        if (tab == Tab.ACTIVE) { closeWorkspace(); return; }
        closeDrawer();
        collapsed = false;
        UiView next = tab == Tab.BOARD ? board : plan;
        if (view == next) return;
        view.onDeactivate();
        OverlayBridge.clearPreviewTarget();
        view = next;
        view.onActivate();
    }

    @Override public void openDrawer(SlideDrawer next) {
        drawer = next;
        next.setOnClose(() -> { if (drawer == next) drawer = null; });
    }

    @Override public void closeDrawer() { if (drawer != null) drawer.close(); }

    @Override public void openStationBoard(String id) {
        board.showStation(id);
        switchTab(Tab.BOARD);
    }

    @Override public void openPlanWithStation(String id, boolean origin) {
        switchTab(Tab.PLAN);
        plan.clearExternalDestination();
        if (origin) pendingOrigin = id;
        else pendingDestination = id;
        pendingTicks = 200;
    }

    @Override public void enterHudPreviewMode() { NavigationClient.open(); }
    @Override public void closeWorkspace() { OverlayUi.closeNavigation(); }

    void dispose() {
        closeDrawer();
        view.onDeactivate();
        OverlayBridge.clearPreviewTarget();
    }
}
