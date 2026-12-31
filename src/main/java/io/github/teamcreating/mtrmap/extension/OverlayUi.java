package io.github.teamcreating.mtrmap.extension;

import io.github.teamcreating.mtrmap.api.MtrMapApi.*;
import io.github.teamcreating.mtrmap.config.MTRMapConfig;
import io.github.teamcreating.mtrmap.config.PidsStyle;
import io.github.teamcreating.mtrmap.integration.TrainMapTooltip;
import io.github.teamcreating.mtrmap.integration.atlas.AtlasViewport;
import io.github.teamcreating.mtrmap.integration.journeymap.JourneyMapIntegration;
import io.github.teamcreating.mtrmap.mapdata.*;
import io.github.teamcreating.mtrmap.train.ClientTrainStream;
import net.minecraft.ChatFormatting;
import static io.github.teamcreating.mtrmap.extension.OverlayTheme.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import java.util.function.DoubleBinaryOperator;

/** Classic station tooltip, native arrival board, layer menu, and unified host-safe HUD. */
public final class OverlayUi {
    private record Button(int x, int y, int w, int h, Component label, boolean enabled, Runnable action) {
        boolean contains(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    }
    private record Target(double x, double y, String station, MapLandmark marker, double hitRadius) {}

    private static MapNavigation navigation;

    private static MapNavigation showNavigation() {
        stop();
        selected = null;
        layersMenuOpen = navigationChoices = false;
        JourneyMapIntegration.refreshToolbar();
        if (navigation == null) navigation = new MapNavigation(OverlayUi::closeNavigation);
        return navigation;
    }

    public static boolean toggleNavigation() {
        if (!valid()) return false;
        if (navigation == null) showNavigation();
        else closeNavigation();
        return true;
    }

    static void closeNavigation() {
        if (navigation != null) navigation.dispose();
        navigation = null;
    }

    public static void openNavigationDrawer(io.github.teamcreating.mtrmap.navigation.client.ui.framework.SlideDrawer drawer) {
        if (hasNavigation()) navigation.openDrawer(drawer);
        else if (Minecraft.getInstance().screen instanceof NavigationMapScreen map) map.openDrawer(drawer);
    }

    public static boolean hasNavigation() { return navigation != null && valid(); }
    public static boolean hasBoard() { return hasNavigation() && navigation.boardVisible(); }

    public static boolean navigateTo(String dim, String id) {
        if (!valid() || !Objects.equals(dim, dimension.replaceFirst(":", "/"))) return false;
        showNavigation().navigate(dim, id);
        return true;
    }

    public static boolean type(int codepoint, int modifiers) {
        if (!hasNavigation() || !navigation.typing()) return false;
        for (char c : Character.toChars(codepoint)) navigation.type(c, modifiers);
        return true;
    }

    private static final List<Button> buttons = new ArrayList<>();
    private static final List<Target> targets = new ArrayList<>(), choices = new ArrayList<>();
    private static Object screen;
    private static String dimension, selected;
    private static MapLandmark marker;
    private static boolean expanded, press, dragged, uiPress, navigationChoices, layersMenuOpen;
    private static double pressX, pressY;
    private static Button pressed;
    private static int width, height, panelX, panelY, panelW, panelH, anchorX, anchorY;
    private static int choiceAnchorX, choiceAnchorY, scroll, visibleRows, focus = -1;
    private static OverlayHostLayout.Rect layersRect = new OverlayHostLayout.Rect(0, 0, 0, 0);
    private static OverlayHostLayout.Layout hostLayout;
    private static long lastSeen, boardReceived, rowSecond = Long.MIN_VALUE;
    private static BoardSubscription subscription;
    private static Board board;
    private static Catalog targetCatalog;
    private static MapDataCache.DimensionData cachedColorData;
    private static Map<String, String> platformStations = Map.of(), routeDestinations = Map.of();
    private static LandmarkStyle.RouteColorIndex routeColorIndex = LandmarkStyle.RouteColorIndex.EMPTY;
    private static List<PidsBoardModel.Row> rows = List.of();
    private static List<Component> pendingTooltip;
    private static boolean paper, stationTip;
    private static int pendingTipX, pendingTipY;

    private static final int PAD = 8, ROW_HEIGHT = 22;
    private static final ResourceLocation ROUTE_GLYPH_ON = ResourceLocation.fromNamespaceAndPath("mtrmap", "textures/gui/route_glyph_on.png");
    private static final ResourceLocation ROUTE_GLYPH_OFF = ResourceLocation.fromNamespaceAndPath("mtrmap", "textures/gui/route_glyph_off.png");
    private static final ResourceLocation TRACK_GLYPH_ON = ResourceLocation.fromNamespaceAndPath("mtrmap", "textures/gui/track_glyph_on.png");
    private static final ResourceLocation TRACK_GLYPH_OFF = ResourceLocation.fromNamespaceAndPath("mtrmap", "textures/gui/track_glyph_off.png");
    private static final ResourceLocation LAYERS_GLYPH = ResourceLocation.fromNamespaceAndPath("mtrmap", "textures/gui/layers_glyph.png");

    private OverlayUi() {}

    private static Component text(String key, Object... args) { return Component.translatable("mtrmap.ui." + key, args); }
    private static String clean(String value) { return MtrNameFormat.format(value); }

    public static boolean live() { return valid() && (navigation != null || expanded && selected != null && MTRMapConfig.INSTANCE.enabled.get()); }
    public static boolean isLayersMenuOpen() { return valid() && layersMenuOpen; }
    public static void toggleLayersMenu() {
        if (!valid()) return;
        layersMenuOpen = !layersMenuOpen;
        if (layersMenuOpen) { navigationChoices = false; choices.clear(); }
        JourneyMapIntegration.refreshToolbar();
    }

    private static boolean valid() { return screen != null && Minecraft.getInstance().screen == screen && System.nanoTime() - lastSeen < 2_000_000_000L; }

    public static boolean blocks(double x, double y) {
        return valid() && (navigation != null && navigation.contains(x, y) || buttons.stream().anyMatch(b -> b.contains(x, y)) || layersMenuOpen || !choices.isEmpty() || navigationChoices
                || (hostLayout != null && hostLayout.statusPill().contains(x, y))
                || (selected != null && x >= panelX && x < panelX + panelW && y >= panelY && y < panelY + panelH));
    }

    public static boolean hasPoint(double x, double y) { return valid() && !uniqueNear(x, y).isEmpty(); }

    public static String selectedStationId() {
        return valid() && MTRMapConfig.INSTANCE.enabled.get() ? selected : null;
    }

    public static String hoveredLandmarkId(double x, double y) {
        if (!valid() || blocks(x, y) || !MTRMapConfig.INSTANCE.enabled.get()) return null;
        var near = uniqueNear(x, y);
        return near.isEmpty() || near.getFirst().marker == null ? null : near.getFirst().marker.id();
    }

    public static LandmarkStyle.RouteColorIndex routeColorIndex(MapDataCache.DimensionData data) {
        if (data != null && cachedColorData != data) {
            routeColorIndex = LandmarkStyle.RouteColorIndex.build(data, targetCatalog);
            cachedColorData = data;
        }
        return routeColorIndex;
    }

    private static List<Target> uniqueNear(double x, double y) {
        record Candidate(Target target, double dist, boolean isStation) {}
        var bestByStation = new LinkedHashMap<String, Candidate>();
        for (var t : targets) {
            double dist = Math.hypot(t.x - x, t.y - y);
            if (dist > t.hitRadius) continue;
            boolean isStation = t.marker != null && t.marker.type() == MapLandmark.Type.STATION;
            var prev = bestByStation.get(t.station);
            if (prev == null || (isStation && !prev.isStation) || (isStation == prev.isStation && dist < prev.dist)) {
                bestByStation.put(t.station, new Candidate(t, dist, isStation));
            }
        }
        return bestByStation.values().stream()
                .sorted(Comparator.comparingDouble(Candidate::dist))
                .limit(13)
                .map(Candidate::target)
                .toList();
    }

    public static void render(GuiGraphics g, String dim, MapDataCache.DimensionData data, double scale,
                              DoubleBinaryOperator projectX, DoubleBinaryOperator projectY, int mouseX, int mouseY, boolean markers) {
        render(g, dim, data, scale, projectX, projectY, mouseX, mouseY, markers, null, List.of());
    }

    public static void render(GuiGraphics g, String dim, MapDataCache.DimensionData data, double scale,
                              DoubleBinaryOperator projectX, DoubleBinaryOperator projectY, int mouseX, int mouseY, boolean markers,
                              MapCar hoveredCar, List<Component> routeTooltip) {
        render(g, dim, data, scale, projectX, projectY, mouseX, mouseY,
                markers ? OverlayHostLayout.Host.JOURNEYMAP : OverlayHostLayout.Host.XAERO, null, hoveredCar, routeTooltip);
    }

    public static void render(GuiGraphics g, String dim, MapDataCache.DimensionData data, double scale,
                              DoubleBinaryOperator projectX, DoubleBinaryOperator projectY, int mouseX, int mouseY,
                              OverlayHostLayout.Host host, AtlasViewport viewport, MapCar hoveredCar, List<Component> routeTooltip) {
        boolean markers = host == OverlayHostLayout.Host.JOURNEYMAP;
        var mc = Minecraft.getInstance();
        if (screen != mc.screen || !Objects.equals(dimension, dim)) { clear(); screen = mc.screen; dimension = dim; }
        if (screen == null) return;
        paper = host == OverlayHostLayout.Host.ANTIQUE;
        stationTip = false;
        boolean wasBlocked = blocks(mouseX, mouseY);
        lastSeen = System.nanoTime(); width = g.guiWidth(); height = g.guiHeight(); buttons.clear(); targets.clear();
        pendingTooltip = null;
        if (NavigationMaps.rendered(host)) showNavigation();

        var runtime = ClientOverlayRuntime.INSTANCE;
        var worldRef = runtime.world(dim.replaceFirst("/", ":")).orElse(null);
        var catalog = worldRef == null ? null : runtime.catalog(worldRef);
        syncMetadataCaches(data, catalog);

        var font = mc.font;
        if (MTRMapConfig.INSTANCE.enabled.get() && data != null) {
            var c = MTRMapConfig.INSTANCE;
            var stationFootprints = new ArrayList<LandmarkStyle.StationFootprint>();
            if (c.showStationLandmarks.get()) {
                for (var value : data.landmarks) {
                    if (value.type() != MapLandmark.Type.STATION) continue;
                    if (!value.hasRoutes() && !c.showEmptyStation.get()) continue;
                    double x = projectX.applyAsDouble(value.x(), value.z()), y = projectY.applyAsDouble(value.x(), value.z());
                    if (viewport != null && !viewport.contains(x, y)) continue;
                    if (x < -24 || x > width + 24 || y < -24 || y > height + 24) continue;
                    int[] colors = routeColorIndex.distinctRouteColors(value);
                    double radius = LandmarkStyle.stationRadius(scale, colors.length, value.hasRoutes(), false);
                    stationFootprints.add(new LandmarkStyle.StationFootprint(x, y, radius));
                    String id = canonicalLandmarkStationId(value);
                    if (id != null) {
                        targets.add(new Target(x, y, id, value, LandmarkStyle.hitRadius(radius)));
                        if (id.equals(selected) && (marker == null || value.id().equals(marker.id()))) marker = value;
                    }
                }
            }
            if (c.showPlatformLandmarks.get() && LandmarkStyle.platformAlpha(scale) > 0) {
                for (var value : data.landmarks) {
                    if (value.type() != MapLandmark.Type.PLATFORM) continue;
                    if (!value.hasRoutes() && !c.showEmptyStation.get()) continue;
                    double x = projectX.applyAsDouble(value.x(), value.z()), y = projectY.applyAsDouble(value.x(), value.z());
                    if (viewport != null && !viewport.contains(x, y)) continue;
                    if (x < -24 || x > width + 24 || y < -24 || y > height + 24) continue;
                    if (LandmarkStyle.isPlatformOccludedByStation(x, y, stationFootprints)) continue;
                    String badgeText = LandmarkStyle.platformBadgeText(value, scale);
                    double radius;
                    if (!badgeText.isEmpty()) {
                        float badgeScale = scale >= 2.2 ? 1.0f : 0.75f;
                        double badgeHalfW = Math.max(7.0, font.width(badgeText) * badgeScale * 0.5 + 5.0);
                        double badgeHalfH = badgeScale >= 0.99f ? 5.75 : 4.75;
                        radius = Math.max(badgeHalfW, badgeHalfH);
                    } else {
                        radius = LandmarkStyle.platformRadius(scale, false);
                    }
                    String id = canonicalLandmarkStationId(value);
                    if (id != null) {
                        targets.add(new Target(x, y, id, value, LandmarkStyle.hitRadius(radius)));
                        if (id.equals(selected) && (marker == null || value.id().equals(marker.id()))) marker = value;
                    }
                }
            }
        }

        if (markers && MTRMapConfig.INSTANCE.enabled.get()) {
            String hoveredId = null;
            if (!wasBlocked) {
                var near = uniqueNear(mouseX, mouseY);
                if (!near.isEmpty() && near.getFirst().marker != null) {
                    hoveredId = near.getFirst().marker.id();
                }
            }
            LandmarkRenderer.render(g, data, routeColorIndex, scale, projectX, projectY, width, height, selected, hoveredId);
        }

        // Compute host layout before drawing Layer 4 UI.
        var statusInfo = ClientTrainStream.statusInfo(dim);
        Component statusText = Component.translatable("mtrmap.train." + statusInfo.key(), statusInfo.trains());
        if (statusInfo.unlocatable() > 0 && (statusInfo.key().equals("global") || statusInfo.key().equals("slow"))) {
            statusText = statusText.copy().append(Component.translatable("mtrmap.train.unlocatable", statusInfo.unlocatable()));
        }
        int statusW = 14 + font.width(statusText) + 8;

        var registry = runtime.views();
        var activeFocus = registry.focus(dim.replaceFirst("/", ":"));
        boolean hasFocusPill = activeFocus.isPresent() || registry.overview();
        Component focusText = hasFocusPill ? (registry.overview() ? text("resume_focus") : text("focus", activeFocus.get().name())) : Component.empty();
        int focusW = hasFocusPill ? font.width(focusText) + 16 : 0;

        Component routesLbl = text("routes"), tracksLbl = text("tracks"), menuLbl = text("menu");
        int w0 = 22 + font.width(routesLbl) + 6;
        int w1 = 22 + font.width(tracksLbl) + 6;
        int w2 = 22 + font.width(menuLbl) + 6;
        int horizW = w0 + 4 + w1 + 4 + w2;
        int vertW = Math.max(w0, Math.max(w1, w2));
        int vertH = 20 * 3 + 4 * 2;
        var dock = OverlayHostLayout.Dock.parse(MTRMapConfig.INSTANCE.hudDock.get());
        hostLayout = OverlayHostLayout.compute(host,
                dock, width, height, statusW, focusW, horizW, vertW, vertH);

        g.pose().pushPose();
        try {
            if (markers) {
                // Separate JourneyMap landmark icons (z=600) from Layer 4 UI (z=1000).
                g.flush();
                g.pose().translate(0, 0, 400);
            }

            if (!markers) {
                if (paper && viewport != null && viewport.bookmark() != null) {
                    var tab = viewport.bookmark();
                    var slot = new OverlayHostLayout.Rect(tab.x(), tab.y(), tab.width(), tab.height());
                    var page = new OverlayHostLayout.Rect(viewport.left(), viewport.top(),
                            viewport.right() - viewport.left(), viewport.bottom() - viewport.top());
                    hostLayout = OverlayHostLayout.book(slot, page, width, height, statusW, focusW);
                    buttons.add(new Button(slot.x(), slot.y(), slot.w(), slot.h(), menuLbl, true, OverlayUi::toggleLayersMenu));
                    boolean over = slot.contains(mouseX, mouseY);
                    Manuscript.bookmark(g, slot, over || layersMenuOpen || focus == buttons.size() - 1);
                    if (over && !layersMenuOpen) queueTooltip(List.of(text("menu_tooltip")), mouseX, mouseY);
                } else renderMapDock(g, mouseX, mouseY, routesLbl, tracksLbl, menuLbl, w0, w1, w2, vertW);
            }

            renderStatusPill(g, data, statusInfo, statusText, mouseX, mouseY);

            if (hasFocusPill) {
                var fp = hostLayout.focusPill();
                boolean hovered = fp.contains(mouseX, mouseY) && !layersMenuOpen;
                if (paper) Manuscript.sheet(g, fp.x(), fp.y(), fp.w(), fp.h());
                else g.fill(fp.x(), fp.y(), fp.right(), fp.bottom(), hovered ? 0xF0251C38 : 0xEA161124);
                if (!paper) border(g, fp.x(), fp.y(), fp.w(), fp.h(), hovered ? 0xFFA27AE0 : 0xFF6B46A8);
                buttons.add(new Button(fp.x(), fp.y(), fp.w(), fp.h(), focusText, true, registry::toggleOverview));
                int tw = Math.min(fp.w() - 10, font.width(focusText));
                labelEllipsis(g, focusText, fp.x() + (fp.w() - tw) / 2, fp.y() + 4, fp.w() - 10, paper ? Manuscript.RED : 0xFFEAE2FF);
            }

            // Flush HUD controls/pills and advance Z so panel backgrounds never lose to batched dock glyphs.
            g.flush();
            g.pose().translate(0, 0, 50);

            if (navigation != null) {
                if (paper) io.github.teamcreating.mtrmap.navigation.client.ui.theme.UiDraw.withPaper(
                        () -> navigation.render(g, hostLayout.safePanelBounds(), mouseX, mouseY, true));
                else navigation.render(g, hostLayout.safePanelBounds(), mouseX, mouseY, false);
                g.flush();
                g.pose().translate(0, 0, 20);
            }
            if (selected != null && MTRMapConfig.INSTANCE.enabled.get()) {
                renderPanel(g, mouseX, mouseY);
            }

            // Flush panel and advance Z so choosers & layers popover sit cleanly above the pinned card.
            g.flush();
            g.pose().translate(0, 0, 50);

            if (!choices.isEmpty()) {
                renderStationChooser(g);
            }

            if (layersMenuOpen) {
                renderLayersMenu(g, markers || paper);
            }

            if (!blocks(mouseX, mouseY) && MTRMapConfig.INSTANCE.enabled.get()) {
                var candidates = uniqueNear(mouseX, mouseY);
                if (!candidates.isEmpty() && !Objects.equals(candidates.getFirst().station, selected)) {
                    var lines = new ArrayList<>(metadata(candidates.getFirst().marker));
                    var hint = candidates.size() > 1 ? text("overlap", candidates.size()) : text("station_hint");
                    lines.add(paper || candidates.size() > 1 ? hint : hint.copy().withStyle(ChatFormatting.GRAY));
                    stationTip = true;
                    queueTooltip(lines, mouseX, mouseY);
                } else if (candidates.isEmpty() && hoveredCar != null) {
                    queueTooltip(TrainMapTooltip.lines(hoveredCar), mouseX, mouseY);
                } else if (candidates.isEmpty() && routeTooltip != null && !routeTooltip.isEmpty()) {
                    queueTooltip(routeTooltip, mouseX, mouseY);
                }
            }

            if (pendingTooltip != null && !pendingTooltip.isEmpty()) {
                g.flush();
                g.pose().translate(0, 0, 200);
                if (paper) Manuscript.tooltip(g, pendingTooltip, pendingTipX, pendingTipY, stationTip);
                else g.renderComponentTooltip(font, pendingTooltip, pendingTipX, pendingTipY);
            }
        } finally {
            g.pose().popPose();
        }
    }

    private static String canonicalLandmarkStationId(MapLandmark value) {
        try {
            if (value.type() == MapLandmark.Type.STATION && value.id().startsWith("station:")) {
                return canonical(value.id().substring(8));
            }
            if (value.type() == MapLandmark.Type.PLATFORM && value.id().startsWith("platform:")) {
                return platformStations.get(canonical(value.id().substring(9)));
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }

    private static void syncMetadataCaches(MapDataCache.DimensionData data, Catalog catalog) {
        boolean catalogChanged = catalog != null && (targetCatalog == null || catalog.revision() != targetCatalog.revision()
                || catalog.platforms() != targetCatalog.platforms());
        if (catalogChanged) {
            var pIndex = new HashMap<String, String>();
            catalog.platforms().forEach(p -> pIndex.put(p.id(), p.stationId()));
            platformStations = Map.copyOf(pIndex);

            var stationNames = new HashMap<String, String>();
            catalog.stations().forEach(s -> stationNames.put(s.id(), clean(s.name())));

            var dests = new HashMap<String, String>();
            for (var route : catalog.routes()) {
                if (!route.stops().isEmpty()) {
                    var last = route.stops().getLast();
                    String d = clean(last.destination());
                    if (d.isEmpty()) d = stationNames.getOrDefault(last.stationId(), "");
                    if (!d.isEmpty()) dests.put(route.id(), d);
                }
            }
            routeDestinations = Map.copyOf(dests);
            targetCatalog = catalog;
        }
        if (catalogChanged || cachedColorData != data) {
            routeColorIndex = LandmarkStyle.RouteColorIndex.build(data, targetCatalog);
            cachedColorData = data;
        }
    }

    private static void renderMapDock(GuiGraphics g, int mouseX, int mouseY,
                                        Component routesLbl, Component tracksLbl, Component menuLbl,
                                        int w0, int w1, int w2, int vertW) {
        var area = hostLayout.dockArea();
        boolean horiz = hostLayout.dockHorizontal();
        var c = MTRMapConfig.INSTANCE;
        boolean overlayOn = c.enabled.get();

        int x0 = area.x(), y0 = area.y(), bw0 = horiz ? w0 : vertW;
        int x1 = horiz ? x0 + w0 + 4 : area.x(), y1 = horiz ? y0 : y0 + 24, bw1 = horiz ? w1 : vertW;
        int x2 = horiz ? x1 + w1 + 4 : area.x(), y2 = horiz ? y0 : y1 + 24, bw2 = horiz ? w2 : vertW;

        drawDockButton(g, x0, y0, bw0, 20, routesLbl, c.routeLinesEnabled.get(), overlayOn, false,
                c.routeLinesEnabled.get() ? ROUTE_GLYPH_ON : ROUTE_GLYPH_OFF, mouseX, mouseY,
                text("toggle_routes"), () -> {
                    c.routeLinesEnabled.set(!c.routeLinesEnabled.get());
                    MTRMapConfig.save();
                    JourneyMapIntegration.refreshToolbar();
                });
        drawDockButton(g, x1, y1, bw1, 20, tracksLbl, c.trackLinesEnabled.get(), overlayOn, false,
                c.trackLinesEnabled.get() ? TRACK_GLYPH_ON : TRACK_GLYPH_OFF, mouseX, mouseY,
                text("toggle_tracks"), () -> {
                    c.trackLinesEnabled.set(!c.trackLinesEnabled.get());
                    MTRMapConfig.save();
                    JourneyMapIntegration.refreshToolbar();
                });
        drawDockButton(g, x2, y2, bw2, 20, menuLbl, layersMenuOpen, true, true,
                LAYERS_GLYPH, mouseX, mouseY, text("menu_tooltip"), OverlayUi::toggleLayersMenu);
    }

    private static void drawDockButton(GuiGraphics g, int x, int y, int w, int h, Component lbl,
                                       boolean active, boolean overlayEnabled, boolean accentPurple,
                                       ResourceLocation glyph, int mouseX, int mouseY, Component tip, Runnable action) {
        var b = new Button(x, y, w, h, lbl, true, action);
        buttons.add(b);
        boolean hovered = b.contains(mouseX, mouseY) || focus == buttons.size() - 1;
        int bg = !overlayEnabled ? 0xCC111419 : hovered ? 0xF21E2632 : 0xEB141A22;
        int borderColor = hovered ? 0xFFFFFFFF
                : !overlayEnabled ? 0xFF3A3F47
                : active ? (accentPurple ? 0xFF7B57B8 : 0xFF4CA873) : 0xFF454E5B;
        int barColor = !overlayEnabled ? 0xFF4E5560
                : accentPurple ? (active ? 0xFF8C62D6 : 0xFF5D4B82)
                : (active ? 0xFF38C46D : 0xFFB83E54);

        g.fill(x, y, x + w, y + h, bg);
        border(g, x, y, w, h, borderColor);
        g.fill(x + 1, y + 1, x + 3, y + h - 1, barColor);
        GuiTexture.drawDockGlyph(g, glyph, x + 5, y + (h - 12) / 2);
        int txtColor = !overlayEnabled ? 0xFF7A808A : active || hovered ? 0xFFF0F4F8 : 0xFFB0B8C4;
        labelEllipsis(g, lbl, x + 20, y + (h - 8) / 2, w - 24, txtColor);

        if (b.contains(mouseX, mouseY) && !layersMenuOpen && pendingTooltip == null) {
            queueTooltip(List.of(tip), mouseX, mouseY + 12);
        }
    }

    private static void renderStatusPill(GuiGraphics g, MapDataCache.DimensionData data,
                                         ClientTrainStream.StatusInfo info, Component statusText, int mouseX, int mouseY) {
        var sp = hostLayout.statusPill();
        boolean hovered = sp.contains(mouseX, mouseY) && !layersMenuOpen && choices.isEmpty() && !navigationChoices
                && !(selected != null && mouseX >= panelX && mouseX < panelX + panelW && mouseY >= panelY && mouseY < panelY + panelH);
        int bg = hovered ? 0xE618202B : 0xCC11161F;
        int borderColor = hovered ? 0xFF7B8FA6 : info.error() ? 0xFFB84A4A : info.warning() ? 0xFF9C7A3C : 0xFF344456;
        int dotColor = !info.enabled() ? 0xFF7D8590 : info.error() ? 0xFFE05252 : info.warning() ? 0xFFE2A83B : 0xFF39C16C;
        int textColor = !info.enabled() ? 0xFF9AA3AE : info.error() ? 0xFFFF8E8E : info.warning() ? 0xFFFFCA74 : 0xFFD9E6F2;

        if (paper) {
            Manuscript.sheet(g, sp.x(), sp.y(), sp.w(), sp.h());
            textColor = info.error() ? Manuscript.RED : Manuscript.INK;
            dotColor = 0xFF000000 | AtlasInk.pigment(dotColor);
        } else {
            g.fill(sp.x(), sp.y(), sp.right(), sp.bottom(), bg);
            border(g, sp.x(), sp.y(), sp.w(), sp.h(), borderColor);
        }
        g.fill(sp.x() + 5, sp.y() + 5, sp.x() + 9, sp.y() + 9, dotColor);
        labelEllipsis(g, statusText, sp.x() + 12, sp.y() + 3, sp.w() - 16, textColor);

        if (hovered && pendingTooltip == null) {
            boolean synced = MapDataCache.hasServerData(dimension);
            String netKey = synced ? "status_network_full" : "status_network_nearby";
            var lines = new ArrayList<Component>();
            lines.add(text("status_title").copy().withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
            lines.add(text(netKey, data.routes.size(), data.landmarks.size()).copy().withStyle(ChatFormatting.GRAY));
            lines.add((info.enabled() ? statusText : text("status_trains_off")).copy().withStyle(info.warning() ? ChatFormatting.GOLD : ChatFormatting.AQUA));
            queueTooltip(lines, mouseX, sp.y() - 4);
        }
    }

    private static void renderLayersMenu(GuiGraphics g, boolean markers) {
        var c = MTRMapConfig.INSTANCE;
        var bounds = hostLayout.safePanelBounds();
        int rowCount = markers ? 10 : 11; // layers, navigation, style and optional dock
        int maxMenuH = Math.max(120, bounds.h());
        int rowH = Math.min(18, Math.max(13, (maxMenuH - 18) / rowCount));
        int menuH = rowCount * rowH + 18; // +5 top pad + 2*4 dividers + 5 bottom pad
        int menuW = Math.min(204, Math.max(156, width - 16));
        int mx, my;
        if (paper) {
            var slot = hostLayout.dockArea();
            mx = Math.min(width - menuW - 4, slot.right() + 3);
            my = Math.max(4, Math.min(height - menuH - 4, slot.y() - 4));
        } else if (markers) {
            mx = Math.max(bounds.x(), bounds.right() - menuW - 2);
            my = Math.max(bounds.y(), Math.min(bounds.bottom() - menuH, (height - menuH) / 2));
        } else {
            var area = hostLayout.dockArea();
            mx = Math.max(4, Math.min(width - menuW - 4, area.right() - menuW));
            my = area.bottom() + 4;
            if (my + menuH > height - 20) my = Math.max(4, area.y() - menuH - 4);
        }
        layersRect = new OverlayHostLayout.Rect(mx, my, menuW, menuH);
        if (paper) Manuscript.sheet(g, mx, my, menuW, menuH); else g.fill(mx, my, mx + menuW, my + menuH, 0xFF120E1C);
        if (!paper) border(g, mx, my, menuW, menuH, 0xFF6B46A8);

        int y = my + 5;
        y = menuToggle(g, mx + 4, y, menuW - 8, rowH, text("enabled"), c.enabled.get(), () -> {
            c.enabled.set(!c.enabled.get()); MTRMapConfig.save(); JourneyMapIntegration.requestSync(); JourneyMapIntegration.refreshToolbar();
        });
        g.fill(mx + 6, y + 1, mx + menuW - 6, y + 2, paper ? Manuscript.RULE : 0xFF39304B); y += 4;
        y = menuToggle(g, mx + 4, y, menuW - 8, rowH, text("routes"), c.routeLinesEnabled.get(), () -> {
            c.routeLinesEnabled.set(!c.routeLinesEnabled.get()); MTRMapConfig.save(); JourneyMapIntegration.refreshToolbar();
        });
        y = menuToggle(g, mx + 4, y, menuW - 8, rowH, text("tracks"), c.trackLinesEnabled.get(), () -> {
            c.trackLinesEnabled.set(!c.trackLinesEnabled.get()); MTRMapConfig.save(); JourneyMapIntegration.refreshToolbar();
        });
        y = menuToggle(g, mx + 4, y, menuW - 8, rowH, text("trains"), c.trainCarsEnabled.get(), () -> {
            c.trainCarsEnabled.set(!c.trainCarsEnabled.get()); MTRMapConfig.save();
        });
        y = menuToggle(g, mx + 4, y, menuW - 8, rowH, text("stations"), c.showStationLandmarks.get(), () -> {
            c.showStationLandmarks.set(!c.showStationLandmarks.get()); MTRMapConfig.save(); JourneyMapIntegration.requestSync();
        });
        y = menuToggle(g, mx + 4, y, menuW - 8, rowH, text("platforms"), c.showPlatformLandmarks.get(), () -> {
            c.showPlatformLandmarks.set(!c.showPlatformLandmarks.get()); MTRMapConfig.save(); JourneyMapIntegration.requestSync();
        });
        y = menuToggle(g, mx + 4, y, menuW - 8, rowH, text("depots"), c.showDepotLandmarks.get(), () -> {
            c.showDepotLandmarks.set(!c.showDepotLandmarks.get()); MTRMapConfig.save(); JourneyMapIntegration.requestSync();
        });
        y = menuToggle(g, mx + 4, y, menuW - 8, rowH, text("empty"), c.showEmptyStation.get(), () -> {
            c.showEmptyStation.set(!c.showEmptyStation.get()); MTRMapConfig.save(); JourneyMapIntegration.requestSync();
        });
        g.fill(mx + 6, y + 1, mx + menuW - 6, y + 2, paper ? Manuscript.RULE : 0xFF39304B); y += 4;

        action(g, mx + 4, y, menuW - 8, rowH, text("navigate"), true, () -> showNavigation().switchTab(MapNavigation.Tab.PLAN));
        y += rowH;
        var currentStyle = PidsStyle.parse(c.pidsStyle.get());
        Component styleLabel = text("pids_style", Component.translatable("mtrmap.pids_style." + currentStyle.key));
        action(g, mx + 4, y, menuW - 8, rowH, styleLabel, true, () -> {
            MTRMapConfig.setPidsStyle(currentStyle == PidsStyle.BRITISH ? PidsStyle.EUROPEAN.key : PidsStyle.BRITISH.key);
        });
        y += rowH;

        if (!markers) {
            var currentDock = OverlayHostLayout.Dock.parse(c.hudDock.get());
            Component dockLabel = text("dock_position", Component.translatable("mtrmap.dock." + currentDock.key));
            action(g, mx + 4, y, menuW - 8, rowH, dockLabel, true, () -> {
                MTRMapConfig.setHudDock(currentDock == OverlayHostLayout.Dock.TOP_RIGHT
                        ? OverlayHostLayout.Dock.LEFT.key : OverlayHostLayout.Dock.TOP_RIGHT.key);
            });
        }
        // Adjust exact height in case of dividers
        int actualBottom = y + (markers ? 5 : rowH + 5);
        if (actualBottom != my + menuH) {
            layersRect = new OverlayHostLayout.Rect(mx, my, menuW, actualBottom - my);
        }
    }

    private static int menuToggle(GuiGraphics g, int x, int y, int w, int h, Component labelText, boolean on, Runnable toggle) {
        var b = new Button(x, y, w, h, labelText, true, toggle);
        buttons.add(b);
        var mc = Minecraft.getInstance();
        double mx = mc.mouseHandler.xpos() / mc.getWindow().getGuiScale(), my = mc.mouseHandler.ypos() / mc.getWindow().getGuiScale();
        if (b.contains(mx, my) || focus == buttons.size() - 1) g.fill(x, y, x + w, y + h, paper ? 0x409B4C1B : 0x60483868);
        int boxX = x + 4, boxY = y + (h - 10) / 2;
        g.fill(boxX, boxY, boxX + 10, boxY + 10, paper ? Manuscript.LIGHT : on ? 0xFF28523A : 0xFF1F1C2A);
        border(g, boxX, boxY, 10, 10, paper ? Manuscript.MUTED : on ? 0xFF49C97B : 0xFF605870);
        if (on) g.fill(boxX + 3, boxY + 3, boxX + 7, boxY + 7, paper ? Manuscript.RED : 0xFF68F09B);
        labelEllipsis(g, labelText, boxX + 15, y + (h - 8) / 2, w - 22, paper ? (on ? Manuscript.INK : Manuscript.MUTED) : on ? 0xFFEAECEF : 0xFF9A9AA6);
        return y + h;
    }

    private static void renderStationChooser(GuiGraphics g) {
        int w = Math.min(248, width - 32);
        int rowCount = Math.min(choices.size(), Math.max(1, (height - 80) / 20));
        int h = rowCount * 20 + 8;
        var bounds = hostLayout.safePanelBounds();
        int x = Math.max(bounds.x(), Math.min(bounds.right() - w, choiceAnchorX));
        int y = Math.max(bounds.y(), Math.min(bounds.bottom() - h, choiceAnchorY));
        if (paper) Manuscript.sheet(g, x, y, w, h); else g.fill(x, y, x + w, y + h, 0xFF120E1C);
        if (!paper) border(g, x, y, w, h, 0xFF6B46A8);
        int rowY = y + 4;
        for (var target : List.copyOf(choices).subList(0, rowCount)) {
            String title = clean(target.marker.name());
            if (!target.marker.description().isEmpty()) {
                title = title + " · " + clean(target.marker.description().split(", ", 2)[0]);
            }
            action(g, x + 4, rowY, w - 8, 20, Component.literal(title), true, () -> select(target));
            rowY += 20;
        }
    }

    private static List<Component> metadata(MapLandmark value) {
        if (value == null) return List.of();
        var result = new ArrayList<Component>();
        var title = Component.literal(clean(value.name()));
        result.add(paper ? Manuscript.heading(title)
                : title.withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        if (value.type() == MapLandmark.Type.PLATFORM) {
            var platform = text("platform_label", clean(value.symbol()));
            result.add(paper ? platform : platform.copy().withStyle(ChatFormatting.GRAY));
        }
        if (!value.description().isEmpty()) {
            if (!paper) result.add(text("routes_label").copy().withStyle(ChatFormatting.GRAY));
            for (String route : value.description().split(", ")) {
                String cleaned = clean(route);
                if (cleaned.isEmpty()) continue;
                Integer color = routeColorIndex.resolveRouteColor(cleaned);
                if (paper) {
                    int dye = color == null ? AtlasInk.OAK : AtlasInk.pigment(color);
                    result.add(Component.literal("◆ ").withColor(dye)
                            .append(Component.literal(cleaned).withColor(AtlasInk.INK)));
                } else if (color != null) {
                    result.add(Component.literal("■ ").withStyle(s -> s.withColor(0xFFFFFF & color))
                            .append(Component.literal(cleaned).withStyle(ChatFormatting.WHITE)));
                } else {
                    result.add(Component.literal("• " + cleaned).withStyle(ChatFormatting.WHITE));
                }
                if (result.size() >= 8) break;
            }
        }
        return result;
    }

    private static void action(GuiGraphics g, int x, int y, int w, int h, Component value, boolean enabled, Runnable action) {
        var button = new Button(x, y, w, h, value, enabled, action); buttons.add(button);
        var mc = Minecraft.getInstance(); double mx = mc.mouseHandler.xpos() / mc.getWindow().getGuiScale(), my = mc.mouseHandler.ypos() / mc.getWindow().getGuiScale();
        if (button.contains(mx, my) || focus == buttons.size() - 1) g.fill(x, y, x + w, y + h, paper ? 0x409B4C1B : enabled ? HOVER : 0x20202020);
        labelEllipsis(g, value, x + 3, y + (h - 9) / 2, w - 6, paper ? (enabled ? Manuscript.INK : 0xFF876E50) : enabled ? 0xDDDDDD : 0x777777);
    }

    private static void renderPanel(GuiGraphics g, int mouseX, int mouseY) {
        var font = Minecraft.getInstance().font;
        var lines = metadata(marker);
        var bounds = hostLayout.safePanelBounds();
        boolean compact = expanded && (height < 260 || paper && bounds.h() < 220);
        int maxW = Math.max(170, bounds.w());
        panelW = expanded ? Math.min(360, maxW) : Math.min(maxW, Math.max(164, lines.stream().mapToInt(font::width).max().orElse(130) + 22));
        if (paper && expanded) panelW = Math.min(panelW, Math.max(298, bounds.w() / 2));
        int metadataHeight = (compact ? 29 : 8 + lines.size() * 11) + (paper ? 6 : 0);
        rebuildRows();
        int rowHeight = paper && rows.stream().noneMatch(row -> row.scheduled() || row.terminating()) ? 17 : ROW_HEIGHT;
        int available = Math.max(80, bounds.h());
        int tableFixed = 32 + (board != null && board.status() != Status.READY ? 12 : 0);
        visibleRows = expanded ? Math.max(1, Math.min(6, (available - metadataHeight - tableFixed - 43) / rowHeight)) : 0;
        if (paper && expanded) visibleRows = Math.min(visibleRows, Math.max(3, rows.size()));
        panelH = metadataHeight + (expanded ? tableFixed + visibleRows * rowHeight : 5) + 42;
        panelX = Math.max(bounds.x(), Math.min(bounds.right() - panelW, anchorX));
        panelY = Math.max(bounds.y(), Math.min(bounds.bottom() - panelH, anchorY));
        if (paper) {
            // Prefer below the station when neither page has room alongside it.
            if (anchorX + panelW > bounds.right()) {
                if (anchorX - 24 - panelW >= bounds.x()) panelX = anchorX - 24 - panelW;
                else if (anchorY + 22 + panelH <= bounds.bottom()) panelY = anchorY + 22;
                else if (anchorY - panelH >= bounds.y()) panelY = anchorY - panelH;
            }
            Manuscript.sheet(g, panelX, panelY, panelW, panelH);
            Manuscript.ribbon(g, panelX + panelW - 30, panelY);
        } else frame(g, panelX, panelY, panelW, panelH);

        int left = panelX + PAD, content = panelW - PAD * 2;
        if (paper) Manuscript.rule(g, left, panelY + 19, content);
        if (compact) {
            labelEllipsis(g, lines.isEmpty() ? Component.literal("") : lines.getFirst(), left, panelY + 8, content - (paper ? 28 : 16), 0xFFFF55);
            labelEllipsis(g, text("routes_summary", marker == null ? "" : clean(marker.description())), left, panelY + (paper ? 25 : 19), content, paper ? Manuscript.MUTED : 0xA0A0A0);
        } else {
            for (int i = 0; i < lines.size(); i++) {
                labelEllipsis(g, lines.get(i), left, panelY + 8 + i * 11 + (paper && i > 0 ? 6 : 0),
                        content - (paper ? (i == 0 ? 28 : 0) : 15), paper ? Manuscript.INK : i == 0 ? 0xFFFF55 : 0xDDDDDD);
            }
        }
        action(g, panelX + panelW - 18, panelY + 3, 14, 14, Component.literal("×"), true, () -> { selected = null; stop(); });

        int y = panelY + metadataHeight;
        g.fill(left, y, panelX + panelW - PAD, y + 1, paper ? Manuscript.RULE : 0xFF49424F);
        if (expanded) renderBoard(g, left, y + 6, content, mouseX, mouseY, rowHeight);

        int footer = panelY + panelH - 22;
        String station = selected;
        int third = content / 3;
        action(g, left, footer - 18, third, 17, Component.translatable("mtrnav.origin"), true,
                () -> showNavigation().openPlanWithStation(station, true));
        action(g, left + third, footer - 18, third, 17, Component.translatable("mtrnav.destination"), true,
                () -> showNavigation().openPlanWithStation(station, false));
        action(g, left + third * 2, footer - 18, third, 17, Component.translatable("mtrnav.reminder_short"), true,
                () -> showNavigation().openStationBoard(station));
        g.fill(left, footer, panelX + panelW - PAD, footer + 1, paper ? Manuscript.RULE : 0xFF49424F);
        action(g, left - 2, footer + 2, content / 2, 18, text(expanded ? "collapse" : "expand"), true, () -> { expanded = !expanded; scroll = 0; stop(); });

        var runtime = ClientOverlayRuntime.INSTANCE;
        var world = runtime.world(dimension.replaceFirst("/", ":")).orElse(null);
        var providers = runtime.navigation(world, selected);
        if (providers.isEmpty()) navigationChoices = false;
        int navX = left + content / 2;
        int navW = content - content / 2 + 2;
        boolean local = world == null && station != null;
        action(g, navX, footer + 2, navW, 18, text("navigate"), local || !providers.isEmpty(), () -> {
            if (local) {
                showNavigation().navigate(dimension.replaceFirst(":", "/"), station);
                return;
            }
            if (providers.size() == 1) navigate(providers.getFirst());
            else navigationChoices = !navigationChoices;
        });
        if (!local && providers.isEmpty() && !layersMenuOpen && mouseX >= navX && mouseX < navX + navW && mouseY >= footer + 2 && mouseY < footer + 20) {
            queueTooltip(List.of(text("navigation_unavailable")), mouseX, footer - 6);
        }
        if (navigationChoices) {
            g.flush();
            g.pose().pushPose();
            try {
                g.pose().translate(0, 0, 30);
                int choiceW = Math.max(navW, Math.min(panelW - 8, 176));
                int choiceX = Math.min(panelX + panelW - choiceW - 4, Math.max(panelX + 4, navX + navW - choiceW));
                int choiceH = Math.min(Math.max(28, panelH - 28), providers.size() * 20 + 8);
                int choiceY = Math.max(bounds.y(), footer - choiceH - 2);
                if (paper) Manuscript.sheet(g, choiceX, choiceY, choiceW, choiceH); else g.fill(choiceX, choiceY, choiceX + choiceW, choiceY + choiceH, 0xFF130E1D);
                if (!paper) border(g, choiceX, choiceY, choiceW, choiceH, 0xFF6B46A8);
                int rowY = choiceY + 4;
                for (var provider : providers) {
                    if (rowY + 20 > choiceY + choiceH - 2) break;
                    var p = provider;
                    action(g, choiceX + 4, rowY, choiceW - 8, 18, Component.literal(p.name()), true, () -> navigate(p));
                    rowY += 20;
                }
                g.flush();
            } finally {
                g.pose().popPose();
            }
        }
    }

    private static void navigate(NavigationRegistry.Provider provider) {
        navigationChoices = false;
        ClientOverlayRuntime.INSTANCE.world(dimension.replaceFirst("/", ":")).ifPresent(world -> ClientOverlayRuntime.INSTANCE.navigate(provider, world, selected));
    }

    private static Component eta(PidsBoardModel.Row row) {
        return switch (row.eta()) {
            case MINUTES -> text("minutes", row.value());
            case SECONDS -> text("seconds", row.value());
            case ARRIVED -> text("arrived");
            case MISSING -> Component.literal("—");
        };
    }

    private static void renderBoard(GuiGraphics g, int left, int y, int content, int mouseX, int mouseY, int rowHeight) {
        var theme = PidsStyle.parse(MTRMapConfig.INSTANCE.pidsStyle.get());
        var font = Minecraft.getInstance().font;
        boolean hasScroll = rows.size() > visibleRows && visibleRows > 0;
        int tableW = hasScroll ? content - 6 : content;

        var count = Component.literal((Math.min(scroll + 1, rows.size())) + "–" + Math.min(rows.size(), scroll + visibleRows) + " / " + rows.size());
        int countWidth = rows.size() > visibleRows ? font.width(count) + 6 : 0;
        if (paper) g.fill(left - 2, y - 2, left + content + 2, y + 10, Manuscript.RED);
        labelEllipsis(g, text("next_arrivals"), left, y, content - countWidth, paper ? Manuscript.LIGHT : theme.destination);
        if (countWidth > 0) labelEllipsis(g, count, left + content - countWidth + 6, y, countWidth - 6, paper ? Manuscript.LIGHT : 0x77727E);
        y += 13;
        if (board != null && board.status() != Status.READY) {
            labelEllipsis(g, text("short." + board.status().name().toLowerCase(Locale.ROOT)), left, y, content, paper ? Manuscript.MUTED : 0xA6A1AA);
            y += 12;
        }
        var cols = PidsBoardModel.columns(tableW);
        if (paper && !rows.isEmpty()) {
            int platformWidth = font.width(text("platform_short"));
            int destWidth = font.width(text("destination")), lineWidth = font.width(text("line"));
            for (int i = scroll; i < Math.min(rows.size(), scroll + visibleRows); i++) {
                var row = rows.get(i);
                platformWidth = Math.max(platformWidth, font.width(clean(row.platform())));
                destWidth = Math.max(destWidth, font.width(clean(row.destination())));
                lineWidth = Math.max(lineWidth, font.width(clean(row.route())) + 8);
            }
            cols = PidsBoardModel.bookColumns(tableW, destWidth, lineWidth, platformWidth);
        }
        g.fill(left - 2, y - 2, left + tableW + 2, y + 11, paper ? Manuscript.SHADE : 0xFF000000 | theme.header);
        labelEllipsis(g, text("destination"), left, y, cols.destinationWidth(), paper ? Manuscript.INK : 0xC8CAD0);
        labelEllipsis(g, text("line"), left + cols.line(), y, cols.lineWidth(), paper ? Manuscript.INK : 0xC8CAD0);
        labelEllipsis(g, text("platform_short"), left + cols.platform(), y, cols.platformWidth(), paper ? Manuscript.INK : 0xC8CAD0);
        var in = text("in");
        labelEllipsis(g, in, left + tableW - Math.min(cols.etaWidth(), font.width(in)), y, cols.etaWidth(), paper ? Manuscript.INK : 0xC8CAD0);
        y += 13;
        if (rows.isEmpty()) {
            String state = board == null ? (io.github.teamcreating.mtrmap.network.MTRNetworkClient.canSendOverlay() ? "loading" : "unsupported")
                    : board.status() == Status.READY ? "no_service" : "state." + board.status().name().toLowerCase(Locale.ROOT);
            labelEllipsis(g, text(state), left, y, content, paper ? Manuscript.MUTED : 0xAAA5AE);
            return;
        }
        scroll = Math.min(scroll, Math.max(0, rows.size() - visibleRows));
        for (int i = scroll; i < Math.min(rows.size(), scroll + visibleRows); i++) {
            var row = rows.get(i);
            int top = y + (i - scroll) * rowHeight;
            if (theme.stripes && i % 2 == 0) g.fill(left - 2, top - 1, left + tableW + 2, top + rowHeight - 1, paper ? Manuscript.LIGHT : 0xFF171B22);
            g.fill(left, top + rowHeight - 2, left + tableW, top + rowHeight - 1, paper ? Manuscript.RULE : 0xFF29252F);

            String destStr = clean(row.destination());
            if (destStr.isEmpty()) destStr = "—";
            int destColor = row.eta() == PidsBoardModel.Eta.MISSING ? theme.secondary : theme.destination;
            if (paper) destColor = row.eta() == PidsBoardModel.Eta.MISSING ? Manuscript.MUTED : Manuscript.INK;
            labelEllipsis(g, Component.literal(destStr), left, top + 2, cols.destinationWidth(), destColor);

            if (paper) Manuscript.diamond(g, left + cols.line() + 2, top + 6, 0xFF000000 | AtlasInk.pigment(row.color()));
            else g.fill(left + cols.line(), top + 3, left + cols.line() + 5, top + 8, 0xFF000000 | row.color());
            labelEllipsis(g, Component.literal(clean(row.route())), left + cols.line() + 8, top + 2, cols.lineWidth() - 8, paper ? Manuscript.MUTED : theme.secondary);

            var platform = Component.literal(clean(row.platform()));
            int platW = Math.min(cols.platformWidth(), font.width(platform));
            labelEllipsis(g, platform, left + cols.platform() + Math.max(0, (cols.platformWidth() - platW) / 2), top + 2, cols.platformWidth(), paper ? Manuscript.INK : theme.destination);

            var time = eta(row);
            labelEllipsis(g, time, left + tableW - Math.min(cols.etaWidth(), font.width(time)), top + 2, cols.etaWidth(), paper ? Manuscript.RED : 0xFFD34E);

            if (row.scheduled() || row.terminating()) {
                labelEllipsis(g, text(row.terminating() ? "terminating" : "scheduled_short"), left, top + 12, tableW, paper ? Manuscript.MUTED : 0x918C96);
            }
            if (mouseX >= left && mouseX < left + tableW && mouseY >= top && mouseY < top + rowHeight
                    && !navigationChoices && !layersMenuOpen && pendingTooltip == null) {
                var details = new ArrayList<Component>();
                String titleText = destStr.equals("—") ? clean(row.route()) : destStr;
                details.add(Component.literal(titleText).withStyle(ChatFormatting.YELLOW));
                details.add(Component.literal(clean(row.route())));
                details.add(text("platform_label", clean(row.platform())));
                details.add(eta(row));
                if (row.eta() == PidsBoardModel.Eta.MISSING) details.add(text("no_prediction", clean(row.platform())));
                if (row.terminating()) details.add(text("terminating"));
                if (row.scheduled()) details.add(text("scheduled"));
                queueTooltip(details, mouseX, mouseY);
            }
        }
        if (hasScroll) {
            int trackX = left + content - 3;
            int trackH = visibleRows * rowHeight - 2;
            g.fill(trackX, y, trackX + 2, y + trackH, paper ? Manuscript.SHADE : 0xFF241E2E);
            int thumbH = Math.max(8, (int) Math.round(trackH * ((double) visibleRows / rows.size())));
            int maxOffset = Math.max(1, rows.size() - visibleRows);
            int thumbY = y + (int) Math.round((trackH - thumbH) * ((double) scroll / maxOffset));
            g.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, paper ? Manuscript.MUTED : 0xFF7B57B8);
        }
    }

    private static void queueTooltip(List<Component> lines, int x, int y) {
        pendingTooltip = lines;
        pendingTipX = x;
        pendingTipY = y;
    }

    private static void rebuildRows() {
        long second = System.nanoTime() / 1_000_000_000L;
        if (second == rowSecond) return;
        rowSecond = second;
        long now = board == null ? 0 : board.serverNow() + (board.status() == Status.STALE ? 0 : Math.max(0, System.nanoTime() - boardReceived) / 1_000_000);
        rows = PidsBoardModel.rows(board, now, routeDestinations);
    }

    private static String canonical(String id) { return Long.toUnsignedString(Long.parseUnsignedLong(id, 16), 16); }

    private static void select(Target target) {
        selected = target.station; marker = target.marker; expanded = false;
        choices.clear(); navigationChoices = false; layersMenuOpen = false; scroll = 0;
        anchorX = (int) target.x + 12; anchorY = (int) target.y - 10; stop();
    }

    public static boolean down(double x, double y, int button) {
        if (!valid() || button != 0) return false;
        if (navigation != null && !layersMenuOpen && choices.isEmpty() && !navigationChoices
                && !(selected != null && x >= panelX && x < panelX + panelW && y >= panelY && y < panelY + panelH)
                && navigation.down(x, y, button)) {
            selected = null;
            stop();
            return true;
        }
        press = true; dragged = false; pressX = x; pressY = y;
        pressed = buttons.stream().filter(b -> b.contains(x, y)).reduce((a, b) -> b).orElse(null);
        uiPress = blocks(x, y);
        return uiPress;
    }

    public static void pointer(double x, double y) {
        if (navigation != null) navigation.pointer(x, y);
        if (press && Math.hypot(x - pressX, y - pressY) > 4) dragged = true;
    }

    public static boolean up(double x, double y, int button) {
        if (hasNavigation() && navigation.up(x, y, button)) return true;
        if (!valid() || button != 0 || !press) return false;
        pointer(x, y); press = false; boolean consumed = uiPress;
        if (!dragged) {
            if (pressed != null && pressed.contains(x, y) && pressed.enabled) {
                focus = buttons.indexOf(pressed);
                pressed.action.run();
            } else if (uiPress && (layersMenuOpen || !choices.isEmpty() || navigationChoices)) {
                if (layersMenuOpen && !layersRect.contains(x, y)) {
                    layersMenuOpen = false;
                    JourneyMapIntegration.refreshToolbar();
                }
                choices.clear();
                navigationChoices = false;
            } else if (!uiPress && MTRMapConfig.INSTANCE.enabled.get()) {
                var unique = uniqueNear(x, y);
                if (unique.size() == 1) select(unique.getFirst());
                else if (unique.size() > 1) {
                    choices.clear();
                    choices.addAll(unique);
                    choiceAnchorX = (int) x + 10;
                    choiceAnchorY = (int) y - 6;
                }
            }
        }
        pressed = null;
        return consumed;
    }

    public static boolean wheel(double x, double y, double amount) {
        if (!blocks(x, y)) return false;
        if (navigation != null && selected == null && !layersMenuOpen && choices.isEmpty() && navigation.wheel(x, y, amount)) return true;
        if (selected != null && expanded && x >= panelX && x < panelX + panelW && y >= panelY && y < panelY + panelH) {
            scroll = Math.max(0, Math.min(Math.max(0, rows.size() - visibleRows), scroll - (int) Math.signum(amount) * 3));
        }
        return true;
    }

    public static boolean key(int key, int modifiers) {
        if (!valid()) return false;
        if ((navigation == null || !navigation.typing()) && io.github.teamcreating.mtrmap.navigation.client.NavigationClient.isOpenKey.test(key, 0)) return toggleNavigation();
        if (navigation != null && selected == null && !layersMenuOpen && choices.isEmpty() && navigation.key(key, modifiers)) return true;
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (layersMenuOpen || !choices.isEmpty() || navigationChoices) {
                layersMenuOpen = false; choices.clear(); navigationChoices = false;
                JourneyMapIntegration.refreshToolbar();
                return true;
            }
            if (selected != null) { selected = null; stop(); return true; }
            return false;
        }
        if (key == GLFW.GLFW_KEY_TAB && (selected != null || layersMenuOpen || !choices.isEmpty())) {
            if (!buttons.isEmpty()) {
                focus = Math.floorMod(focus + ((modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? -1 : 1), buttons.size());
                Minecraft.getInstance().getNarrator().sayNow(buttons.get(focus).label);
            }
            return true;
        }
        if ((selected != null || layersMenuOpen || !choices.isEmpty())
                && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_SPACE) && focus >= 0 && focus < buttons.size()) {
            var b = buttons.get(focus);
            if (b.enabled) b.action.run();
            return true;
        }
        if (selected != null && expanded && (key == GLFW.GLFW_KEY_PAGE_DOWN || key == GLFW.GLFW_KEY_PAGE_UP)) {
            scroll = Math.max(0, Math.min(Math.max(0, rows.size() - visibleRows), scroll + (key == GLFW.GLFW_KEY_PAGE_DOWN ? visibleRows : -visibleRows)));
            return true;
        }
        return false;
    }

    public static void tick() {
        if (hasNavigation()) {
            navigation.tick();
            if (navigation != null && hostLayout != null) navigation.frameSelection(dimension, hostLayout.safePanelBounds());
        }
        if (!valid() || !MTRMapConfig.INSTANCE.enabled.get()) {
            if (subscription != null) stop();
            if (!valid() && screen != null) clear();
            return;
        }
        if (!expanded || selected == null) return;
        if (subscription == null) ClientOverlayRuntime.INSTANCE.world(dimension.replaceFirst("/", ":")).ifPresent(world -> {
            subscription = ClientOverlayRuntime.INSTANCE.watchStation(world, selected, value -> { board = value; boardReceived = System.nanoTime(); rowSecond = Long.MIN_VALUE; });
            board = subscription.latest(); rowSecond = Long.MIN_VALUE;
        });
    }

    private static void stop() {
        if (subscription != null) { subscription.close(); subscription = null; }
        board = null; rows = List.of(); rowSecond = Long.MIN_VALUE;
    }

    public static void clear() {
        closeNavigation();
        paper = stationTip = false;
        stop(); screen = null; dimension = selected = null; marker = null;
        targetCatalog = null; cachedColorData = null; platformStations = Map.of(); routeDestinations = Map.of(); routeColorIndex = LandmarkStyle.RouteColorIndex.EMPTY;
        expanded = press = uiPress = navigationChoices = layersMenuOpen = false;
        buttons.clear(); targets.clear(); choices.clear(); scroll = 0; focus = -1; pendingTooltip = null;
    }
}
