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

import static io.github.teamcreating.mtrmap.extension.NavigationPanelLayout.HEADER;
import static io.github.teamcreating.mtrmap.extension.NavigationPanelLayout.FOOTER;

/** Hosts the same compact planner and board without replacing the underlying map screen. */
final class MapNavigation implements WorkspaceHost {
    private final JourneyPlanView plan = new JourneyPlanView(this);
    private final PidsBoardView board = new PidsBoardView(this);
    private UiView view = plan;
    private SlideDrawer drawer;
    private HudDragPreview preview;
    private UiRect panel = UiRect.EMPTY;
    private final NavigationPanelLayout.Position position = new NavigationPanelLayout.Position();
    private OverlayHostLayout.Rect viewport;
    private boolean headerPress;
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

    boolean collapsed() { return collapsed; }
    boolean captured() { return captured; }
    Model.Journey selectedJourney() { return plan.selection(); }
    ConnectionPlan selectedReference() { return plan.referenceSelection(); }

    OverlayHostLayout.Rect layout(OverlayHostLayout.Rect safe) {
        return position.bounds(safe, collapsed);
    }

    private double localX(double x) { return panel.x() + (x - panel.x()) / scale; }
    private double localY(double y) { return panel.y() + HEADER + (y - panel.y() - HEADER) / scale; }

    private UiRect tabBounds(Tab item) {
        int x = panel.x() + (panel.width() - 6) * item.ordinal() / views.length;
        int right = panel.x() + (panel.width() - 6) * (item.ordinal() + 1) / views.length;
        return new UiRect(x + 5, tabY + 4, right - x - 4, FOOTER - 9);
    }

    private Tab tabAt(double x, double y) {
        if (collapsed || y < tabY || !panel.contains(x, y)) return null;
        for (Tab item : Tab.values()) if (tabBounds(item).contains(x, y)) return item;
        return null;
    }

    private UiRect closeButton() { return new UiRect(panel.right() - 23, panel.y() + 3, 19, 18); }
    private UiRect foldButton() { return new UiRect(panel.right() - 46, panel.y() + 3, 19, 18); }
    private UiRect backButton() { return new UiRect(panel.x() + 5, panel.y() + 3, Math.min(100, panel.width() - 58), 18); }

    private void headerAction(GuiGraphics g, UiRect r, Component label, boolean paper, int mx, int my) {
        int ink = OverlayTheme.action(g, r.x(), r.y(), r.width(), r.height(), paper, true,
                drawer == null && r.contains(mx, my), false);
        int w = net.minecraft.client.Minecraft.getInstance().font.width(label);
        OverlayTheme.labelEllipsis(g, label, Math.max(r.x() + 4, r.centerX() - w / 2), r.centerY() - 4,
                r.width() - 6, ink);
    }

    boolean boardVisible() { return view == board; }
    boolean contains(double x, double y) { return position.dragging() || preview != null || drawer != null || panel.contains(x, y); }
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
        if (stations.size() == ids.size() && stations.size() > 1) NavigationMaps.frame(stations, layout(safe));
    }

    void render(GuiGraphics g, OverlayHostLayout.Rect safe, int mx, int my, boolean paper) {
        if (preview != null) { preview.render(g, mx, my); return; }
        viewport = safe;
        var area = layout(safe);
        panel = new UiRect(area.x(), area.y(), area.w(), area.h());
        if (paper) Manuscript.sheet(g, area.x(), area.y(), area.w(), area.h());
        else OverlayTheme.frame(g, area.x(), area.y(), area.w(), area.h());
        int color = paper ? Manuscript.INK : OverlayTheme.TITLE;
        boolean detail = !collapsed && view == plan && plan.showingDetails();
        if (detail) headerAction(g, backButton(), Component.literal("← ").append(Component.translatable("mtrnav.ui.list")), paper, mx, my);
        else OverlayTheme.labelEllipsis(g, Component.translatable(LABELS[tab.ordinal()]),
                panel.x() + 8, panel.y() + 8, collapsed ? panel.width() - 58 : panel.width() / 2 - 22, color);
        int gripX = detail ? Math.max(panel.centerX(), backButton().right() + 15) : panel.centerX();
        if (!collapsed && gripX + 12 < foldButton().x()) {
            int ink = position.dragging() ? color : paper ? Manuscript.RULE : OverlayTheme.EDGE;
            for (int dy = 10; dy <= 13; dy += 3) g.fill(gripX - 10, panel.y() + dy, gripX + 10, panel.y() + dy + 1, ink);
        }
        headerAction(g, foldButton(), Component.literal(collapsed ? "+" : "−"), paper, mx, my);
        headerAction(g, closeButton(), Component.literal("×"), paper, mx, my);
        if (collapsed) return;
        g.fill(panel.x()+5, panel.y()+HEADER-1, panel.right()-5, panel.y()+HEADER, paper ? Manuscript.RULE : OverlayTheme.RULE);
        tabY = area.bottom() - FOOTER;
        var content = panel.trimTop(HEADER).trimBottom(FOOTER);
        if (content.isEmpty()) return;
        scale = NavigationPanelLayout.contentScale(area);
        var ctx = new UiContext(mx, my, 0, System.nanoTime());
        var inner = new UiContext((int)localX(mx), (int)localY(my), 0, ctx.nowNanos);
        view.layout(new UiRect(panel.x(), content.y(), (int)(content.width()/scale), (int)(content.height()/scale)));
        g.enableScissor(content.x(), content.y(), content.right(), content.bottom());
        g.pose().pushPose();
        try {
            g.pose().translate(panel.x(), content.y(), 0);
            g.pose().scale(scale, scale, 1);
            g.pose().translate(-panel.x(), -content.y(), 0);
            view.render(g, drawer == null ? inner : new UiContext(-1000, -1000, 0, ctx.nowNanos));
        } finally {
            g.pose().popPose();
            g.disableScissor();
        }
        if (drawer == null) ctx.inheritTooltip(inner);
        g.fill(panel.x()+5, tabY, panel.right()-5, tabY+1, paper ? Manuscript.RULE : OverlayTheme.RULE);
        var hovered = drawer == null ? tabAt(mx, my) : null;
        for (Tab item : Tab.values()) {
            var r = tabBounds(item);
            int ink = OverlayTheme.action(g, r.x(), r.y(), r.width(), r.height(), paper, true,
                    hovered == item, tab == item);
            var label = Component.translatable("mtrnav.tab." + item.name().toLowerCase(java.util.Locale.ROOT));
            int w = net.minecraft.client.Minecraft.getInstance().font.width(label);
            boolean showText = w + 6 <= r.width();
            if (!showText && hovered == item) ctx.tooltip(Component.translatable(LABELS[item.ordinal()]).getString());
            boolean showIcon = !showText || w + 22 <= r.width();
            int x = r.centerX() - ((showText ? w : 0) + (showIcon ? (showText ? 16 : 12) : 0)) / 2;
            if (showIcon) ICONS[item.ordinal()].draw(g, x, r.centerY() - 6, 12, ink);
            if (showText) g.drawString(net.minecraft.client.Minecraft.getInstance().font, label,
                    x + (showIcon ? 16 : 0), r.centerY() - 4, ink, false);
        }
        if (drawer != null) {
            drawer.layout(new UiRect(safe.x(), safe.y(), safe.w(), safe.h()));
            drawer.render(g, ctx);
        }
        ctx.flushTooltip(g, g.guiWidth());
    }

    boolean down(double x, double y, int button) {
        if (position.dragging()) return true;
        keyboard = contains(x, y);
        if (!keyboard) return false;
        lastX = x;
        lastY = y;
        captured = true;
        headerPress = false;
        if (preview != null) preview.mouseClicked(x, y, button);
        else if (drawer != null) drawer.mouseClicked(x, y, button);
        else if (button == 0 && (pressedTab = tabAt(x, y)) != null) return true;
        else if (y < panel.y() + HEADER) {
            headerPress = true;
            if (button == 0) {
                if (closeButton().contains(x, y)) closeWorkspace();
                else if (foldButton().contains(x, y)) collapsed = !collapsed;
                else if (!collapsed && view == plan && plan.showingDetails() && backButton().contains(x, y)) plan.backToList();
                else position.grab(layout(viewport), x, y);
            }
        } else if (!collapsed && y < tabY) view.mouseClicked(localX(x), localY(y), button);
        return true;
    }

    void pointer(double x, double y) {
        if (headerPress) {
            position.move(viewport, collapsed, x, y);
            return;
        }
        if (!captured || collapsed || pressedTab != null) return;
        if (preview != null) preview.mouseDragged(x, y, 0);
        else if (drawer != null) drawer.mouseDragged(x, y, 0, x-lastX, y-lastY);
        else view.mouseDragged(localX(x), localY(y), 0, (x-lastX)/scale, (y-lastY)/scale);
        lastX = x;
        lastY = y;
    }

    boolean up(double x, double y, int button) {
        if (!captured) return false;
        if (position.dragging() && button != 0) return true;
        captured = false;
        if (headerPress) {
            position.move(viewport, collapsed, x, y);
            position.release();
            headerPress = false;
            return true;
        }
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
        if (position.dragging()) return true;
        if (!contains(x, y)) return false;
        if (preview != null) preview.mouseScrolled(x, y, amount);
        else if (drawer != null) drawer.mouseScrolled(x, y, 0, amount);
        else if (!collapsed && y >= panel.y() + HEADER && y < tabY) view.mouseScrolled(localX(x), localY(y), 0, amount);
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
        position.release();
        if (preview != null) finishPreview();
        closeDrawer();
        view.onDeactivate();
        OverlayBridge.clearPreviewTarget();
    }
}
