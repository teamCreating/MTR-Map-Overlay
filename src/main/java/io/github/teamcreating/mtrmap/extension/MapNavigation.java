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
import io.github.teamcreating.mtrmap.navigation.core.Model;
import io.github.teamcreating.mtrmap.navigation.core.ConnectionPlan;
import io.github.teamcreating.mtrmap.navigation.client.ui.theme.UiIcons;

/** Hosts the same compact planner and board without replacing the underlying map screen. */
final class MapNavigation implements WorkspaceHost {
    private final JourneyPlanView plan = new JourneyPlanView(this);
    private final PidsBoardView board = new PidsBoardView(this);
    private UiView view = plan;
    private SlideDrawer drawer;
    private HudDragPreview preview;
    private UiRect panel = UiRect.EMPTY;
    private boolean collapsed, captured, keyboard;
    private String pendingOrigin = "", pendingDestination = "";
    private int pendingTicks;
    private Object lastFramed;
    private double lastX, lastY;

    private static final String[] LABELS = {"mtrnav.query_tab", "mtrnav.departures", "mtrnav.active_trip", "mtrnav.walk_short", "mtrnav.hud_settings"};
    private static final UiIcons[] ICONS = {UiIcons.ROUTE, UiIcons.BOARD, UiIcons.TRAIN, UiIcons.WALK, UiIcons.HUD};
    private final Runnable close;
    private final UiView[] views = {plan, board, new ActiveTripView(this), new WalkingNetworkView(this), new HudSettingsView(this)};
    private Tab tab = Tab.PLAN;
    private float scale = 1;
    private int tabY;
    private Tab pressedTab;

    MapNavigation(Runnable close) {
        this.close = close;
        UiBridge.notifyNativeOpened();
        plan.onActivate();
        if (NavigationClient.tracking != null) switchTab(Tab.ACTIVE);
        else if (NavigationClient.reminder != null) {
            var reminder = NavigationClient.reminder;
            openStationBoard(reminder.stationId());
            openDrawer(new io.github.teamcreating.mtrmap.navigation.client.ui.drawer.ReminderDrawer(
                    reminder.stationId(), reminder.event(), reminder.minutes()));
        }
    }

    boolean captured() { return captured; }
    Model.Journey selectedJourney() { return plan.selection(); }
    ConnectionPlan selectedReference() { return plan.referenceSelection(); }

    private OverlayHostLayout.Rect layout(OverlayHostLayout.Rect safe) {
        if (!collapsed && (tab == Tab.WALKING || tab == Tab.HUD || tab == Tab.ACTIVE)) {
            return new OverlayHostLayout.Rect(safe.x(), safe.y(), Math.min(safe.w(), tab == Tab.ACTIVE ? 342 : 520), Math.min(safe.h(), 420));
        }
        var rect = NavigationPanelLayout.fit(safe, collapsed, boardVisible());
        if (collapsed || view != plan || plan.showingDetails()) return rect;
        int rows = Math.max(NavigationClient.journeys.size(), NavigationClient.referencePlans.size());
        int height = rows == 0 ? (plan.showSearchStatus() ? 172 : 132) : 145 + 50 * Math.min(rows, 5);
        return new OverlayHostLayout.Rect(rect.x(), rect.y(), rect.w(), Math.min(rect.h(), height));
    }
    int mapInset(OverlayHostLayout.Rect safe) { return collapsed ? 0 : layout(safe).right(); }

    private double localX(double x) { return panel.x() + (x - panel.x()) / scale; }
    private double localY(double y) { return panel.y() + 18 + (y - panel.y() - 18) / scale; }

    private Tab tabAt(double x, double y) {
        if (collapsed || y < tabY || y >= panel.bottom() || !panel.contains(x, y)) return null;
        return Tab.values()[(int)((x - panel.x()) * views.length / panel.width())];
    }

    boolean boardVisible() { return view == board; }
    boolean contains(double x, double y) { return preview != null || drawer != null || panel.contains(x, y); }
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

    // Only frame a new result once. Panning or zooming afterwards belongs to the player.
    void frameSelection(String dimension, OverlayHostLayout.Rect safe) {
        if (view != plan || collapsed || NavigationClient.tracking != null || dimension == null) return;
        var catalog = NavigationClient.catalog;
        if (catalog == null || !catalog.dimension().equals(dimension.replaceFirst(":", "/"))) return;
        var journey = selectedJourney();
        var reference = journey == null ? selectedReference() : null;
        Object result = journey != null ? journey : reference;
        if (lastFramed == result) return;
        lastFramed = result;
        if (result == null || io.github.teamcreating.mtrmap.navigation.client.ui.workspace.NewUiFixtures.enabled()) return;
        var ids = new java.util.HashSet<String>();
        if (journey != null) {
            ids.add(journey.originStationId());
            ids.add(journey.destinationStationId());
            for (var leg : journey.legs()) {
                ids.add(leg.fromStationId());
                ids.addAll(leg.viaStations());
                ids.add(leg.toStationId());
            }
        } else {
            ids.add(reference.origin());
            ids.add(reference.destination());
            for (var leg : reference.legs()) {
                ids.add(leg.fromStationId());
                ids.add(leg.toStationId());
            }
        }
        var located = UiBridge.locatedStations();
        if (located != null && !located.containsAll(ids)) return;
        var stations = ids.stream().map(catalog::station).filter(java.util.Objects::nonNull).toList();
        if (stations.size() == ids.size() && stations.size() > 1) NavigationMaps.frame(stations, mapInset(safe));
    }

    void render(GuiGraphics g, OverlayHostLayout.Rect safe, int mx, int my, boolean paper) {
        if (preview != null) { preview.render(g, mx, my); return; }
        var area = layout(safe);
        panel = new UiRect(area.x(), area.y(), area.w(), area.h());
        if (paper) Manuscript.sheet(g, area.x(), area.y(), area.w(), area.h());
        else OverlayTheme.frame(g, area.x(), area.y(), area.w(), area.h());
        int color = paper ? Manuscript.INK : OverlayTheme.TITLE;
        boolean detail = !collapsed && view == plan && plan.showingDetails();
        var heading = detail ? Component.literal("\u2190 ").append(Component.translatable("mtrnav.ui.list"))
                : Component.translatable(LABELS[tab.ordinal()]);
        OverlayTheme.labelEllipsis(g, heading,
                area.x()+7, area.y()+6, area.w()-48, color);
        OverlayTheme.labelEllipsis(g, Component.literal(collapsed ? "+" : "−"), area.right()-35, area.y()+6, 14, color);
        OverlayTheme.labelEllipsis(g, Component.literal("×"), area.right()-16, area.y()+6, 14, color);
        if (collapsed) return;
        g.fill(panel.x()+5, panel.y()+17, panel.right()-5, panel.y()+18, paper ? Manuscript.RULE : OverlayTheme.RULE);
        int minWidth = switch (tab) {
            case WALKING, HUD -> 500;
            case ACTIVE -> 320;
            default -> 232;
        };
        tabY = area.bottom() - 23;
        var content = panel.trimTop(18).trimBottom(23);
        if (content.isEmpty()) return;
        scale = Math.min(1f, Math.min(content.width() / (float)minWidth, content.height() / (view == plan && !plan.showingDetails() ? 90f : 245f)));
        var ctx = new UiContext(mx, my, 0, System.nanoTime());
        var inner = new UiContext((int)localX(mx), (int)localY(my), 0, ctx.nowNanos);
        view.layout(new UiRect(panel.x(), panel.y() + 18, (int)(content.width()/scale), (int)(content.height()/scale)));
        g.enableScissor(content.x(), content.y(), content.right(), content.bottom());
        g.pose().pushPose();
        try {
            g.pose().translate(panel.x(), panel.y()+18, 0);
            g.pose().scale(scale, scale, 1);
            g.pose().translate(-panel.x(), -panel.y()-18, 0);
            view.render(g, drawer == null ? inner : new UiContext(-1000, -1000, 0, ctx.nowNanos));
        } finally {
            g.pose().popPose();
            g.disableScissor();
        }
        if (drawer == null) ctx.inheritTooltip(inner);
        g.fill(panel.x()+5, tabY, panel.right()-5, tabY+1, paper ? Manuscript.RULE : OverlayTheme.RULE);
        var hovered = drawer == null ? tabAt(mx, my) : null;
        if (hovered != null) ctx.tooltip(Component.translatable(LABELS[hovered.ordinal()]).getString());
        for (Tab item : Tab.values()) {
            int x = panel.x() + panel.width() * item.ordinal() / views.length;
            int right = panel.x() + panel.width() * (item.ordinal()+1) / views.length;
            if (tab == item || hovered == item) {
                g.fill(x+2, tabY, right-2, panel.bottom()-2, paper ? Manuscript.SHADE : OverlayTheme.HOVER);
            }
            int ink = tab == item ? color : paper ? Manuscript.MUTED : OverlayTheme.TEXT;
            if (tab == item) g.fill(x+3, tabY, right-3, tabY+1, ink);
            ICONS[item.ordinal()].draw(g, (x+right)/2-6, tabY+5, 12, ink);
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
        if (preview != null) preview.mouseClicked(x, y, button);
        else if (drawer != null) drawer.mouseClicked(x, y, button);
        else if (button == 0 && (pressedTab = tabAt(x, y)) != null) return true;
        else if (y < panel.y()+18) {
            if (button == 0) {
                if (x >= panel.right()-20) closeWorkspace();
                else if (!collapsed && x < panel.right()-42 && view == plan && plan.showingDetails()) plan.backToList();
                else collapsed = !collapsed;
            }
        } else if (!collapsed) view.mouseClicked(localX(x), localY(y), button);
        return true;
    }

    void pointer(double x, double y) {
        if (!captured || collapsed || pressedTab != null) return;
        if (preview != null) preview.mouseDragged(x, y, 0);
        else if (drawer != null) drawer.mouseDragged(x, y, 0, x-lastX, y-lastY);
        else view.mouseDragged(localX(x), localY(y), 0, (x-lastX)/scale, (y-lastY)/scale);
        lastX = x;
        lastY = y;
    }

    boolean up(double x, double y, int button) {
        if (!captured) return false;
        captured = false;
        if (pressedTab != null) {
            Tab clicked = pressedTab;
            pressedTab = null;
            if (clicked == tabAt(x, y)) switchTab(clicked);
            return true;
        }
        if (preview != null) preview.mouseReleased(x, y, button);
        else if (drawer != null) drawer.mouseReleased(x, y, button);
        else if (!collapsed) view.mouseReleased(localX(x), localY(y), button);
        return true;
    }

    boolean wheel(double x, double y, double amount) {
        if (!contains(x, y)) return false;
        if (preview != null) preview.mouseScrolled(x, y, amount);
        else if (drawer != null) drawer.mouseScrolled(x, y, 0, amount);
        else if (!collapsed && y >= panel.y()+18 && y < tabY) view.mouseScrolled(localX(x), localY(y), 0, amount);
        return true;
    }

    boolean key(int key, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (preview != null) finishPreview();
            else if (drawer != null) closeDrawer();
            else if (!collapsed && tab != Tab.PLAN) switchTab(Tab.PLAN);
            else if (collapsed || !plan.backToList()) closeWorkspace();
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
        closeDrawer();
        collapsed = false;
        this.tab = tab;
        UiView next = views[tab.ordinal()];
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
        plan.backToList();
        plan.clearExternalDestination();
        if (origin) pendingOrigin = id;
        else pendingDestination = id;
        pendingTicks = 200;
    }

    @Override public void journeyStarted() { switchTab(Tab.ACTIVE); collapsed = true; }

    @Override public void enterHudPreviewMode() {
        preview = new HudDragPreview((HudSettingsView) views[Tab.HUD.ordinal()], this::finishPreview);
    }

    private void finishPreview() {
        UiBridge.savePreferences();
        preview = null;
    }
    @Override public void closeWorkspace() { close.run(); }

    void dispose() {
        if (preview != null) finishPreview();
        closeDrawer();
        view.onDeactivate();
        OverlayBridge.clearPreviewTarget();
    }
}
