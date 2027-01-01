package io.github.teamcreating.mtrmap.extension;

import io.github.teamcreating.mtrmap.api.MtrMapApi.Catalog;
import io.github.teamcreating.mtrmap.mapdata.MapDataCache;
import io.github.teamcreating.mtrmap.mapdata.MapLandmark;
import io.github.teamcreating.mtrmap.mapdata.MapRoute;
import io.github.teamcreating.mtrmap.mapdata.TrackRoutePalette;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/** Pure math, zoom scaling, LOD, contrast-safe route color resolution, and overlap rules for map landmarks. */
public final class LandmarkStyle {

    public static final double ZOOM_MIN = 0.08;
    public static final double ZOOM_MAX = 3.0;
    public static final double STATION_MICRO_DOT_MAX_SCALE = 0.18;

    public static final double PLATFORM_MIN_SCALE = 0.50;
    public static final double PLATFORM_FULL_ALPHA_SCALE = 0.75;
    public static final double PLATFORM_BADGE_MIN_SCALE = 1.50;

    public static final double DEPOT_MIN_SCALE = 0.16;
    public static final double DEPOT_FULL_ALPHA_SCALE = 0.28;

    public static final int DEFAULT_ROUTE_COLOR = 0x4A90E2;
    private static final int DARK_LIFT_TARGET = 0x8FA3BD;

    private static final double LOG_ZOOM_MIN = Math.log(ZOOM_MIN);
    private static final double LOG_ZOOM_SPAN = Math.log(ZOOM_MAX) - LOG_ZOOM_MIN;
    private static final double LOG_PLAT_MIN = Math.log(PLATFORM_MIN_SCALE);
    private static final double LOG_PLAT_SPAN = Math.log(2.5) - LOG_PLAT_MIN;

    private LandmarkStyle() {
    }

    public record StationFootprint(double x, double y, double radius) {
    }

    /** Normalized zoom parameter in [0, 1] across [0.08, 3.0] GUI px per block. */
    public static double zoomT(double scale) {
        if (!Double.isFinite(scale) || scale <= 0) {
            return 0.0;
        }
        return clamp((Math.log(Math.max(scale, 1.0E-4)) - LOG_ZOOM_MIN) / LOG_ZOOM_SPAN, 0.0, 1.0);
    }

    public static double baseStationRadius(double scale) {
        return lerp(5.5, 15.0, zoomT(scale)) * 0.5;
    }

    public static double stationRadius(double scale, int routeColorCount, boolean hasRoutes, boolean highlighted) {
        double radius = baseStationRadius(scale);
        if (!hasRoutes) {
            radius *= 0.80;
        } else if (routeColorCount >= 2) {
            radius *= 1.18;
        }
        if (highlighted) {
            radius *= 1.12;
        }
        return radius;
    }

    public static boolean isStationMicroDot(double scale) {
        return !Double.isFinite(scale) || scale < STATION_MICRO_DOT_MAX_SCALE;
    }

    public static double platformAlpha(double scale) {
        if (!Double.isFinite(scale) || scale < PLATFORM_MIN_SCALE) {
            return 0.0;
        }
        if (scale >= PLATFORM_FULL_ALPHA_SCALE) {
            return 1.0;
        }
        return clamp((scale - PLATFORM_MIN_SCALE) / (PLATFORM_FULL_ALPHA_SCALE - PLATFORM_MIN_SCALE), 0.0, 1.0);
    }

    public static double platformRadius(double scale, boolean highlighted) {
        final double tPlat = (!Double.isFinite(scale) || scale <= 0)
                ? 0.0
                : clamp((Math.log(Math.max(scale, 1.0E-4)) - LOG_PLAT_MIN) / LOG_PLAT_SPAN, 0.0, 1.0);
        double radius = lerp(4.8, 8.4, tPlat) * 0.5;
        if (highlighted) {
            radius *= 1.14;
        }
        return radius;
    }

    public static String platformBadgeText(MapLandmark landmark, double scale) {
        if (landmark == null || landmark.type() != MapLandmark.Type.PLATFORM
                || !Double.isFinite(scale) || scale < PLATFORM_BADGE_MIN_SCALE) {
            return "";
        }
        final String symbol = MtrNameFormat.format(landmark.symbol());
        if (symbol.isEmpty() || symbol.codePointCount(0, symbol.length()) > 4) {
            return "";
        }
        return symbol;
    }

    public static double depotAlpha(double scale) {
        if (!Double.isFinite(scale) || scale < DEPOT_MIN_SCALE) {
            return 0.0;
        }
        if (scale >= DEPOT_FULL_ALPHA_SCALE) {
            return 1.0;
        }
        return clamp((scale - DEPOT_MIN_SCALE) / (DEPOT_FULL_ALPHA_SCALE - DEPOT_MIN_SCALE), 0.0, 1.0);
    }

    public static double depotRadius(double scale, boolean highlighted) {
        double radius = baseStationRadius(scale) * 0.78;
        if (highlighted) {
            radius *= 1.12;
        }
        return radius;
    }

    public static boolean isPlatformOccludedByStation(double px, double py, List<StationFootprint> stations) {
        if (stations == null || stations.isEmpty()) {
            return false;
        }
        for (StationFootprint station : stations) {
            if (Math.hypot(px - station.x(), py - station.y()) < station.radius() + 1.5) {
                return true;
            }
        }
        return false;
    }

    public static double hitRadius(double renderedRadius) {
        return Math.max(6.5, renderedRadius + 2.5);
    }

    public static int drawPriority(MapLandmark landmark, int routeColorCount, boolean highlighted) {
        if (landmark == null) {
            return highlighted ? 10 : 0;
        }
        final int base = switch (landmark.type()) {
            case DEPOT -> 0;
            case PLATFORM -> 1;
            case STATION -> !landmark.hasRoutes() ? 2 : (routeColorCount >= 2 ? 4 : 3);
        };
        return base + (highlighted ? 10 : 0);
    }

    public static double relativeLuminance(int rgb) {
        final double r = linearizeChannel(((rgb >> 16) & 0xFF) / 255.0);
        final double g = linearizeChannel(((rgb >> 8) & 0xFF) / 255.0);
        final double b = linearizeChannel((rgb & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    public static int liftContrastIfDark(int rgb) {
        final int masked = rgb & 0xFFFFFF;
        if (relativeLuminance(masked) >= 0.08) {
            return masked;
        }
        return lerpColor(masked, DARK_LIFT_TARGET, 0.35);
    }

    public static boolean isBrightColor(int rgb) {
        return relativeLuminance(rgb & 0xFFFFFF) > 0.68;
    }

    private static double linearizeChannel(double c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static int lerpColor(int a, int b, double t) {
        final int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        final int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        final int r = Math.min(255, Math.max(0, (int) Math.round(lerp(ar, br, t))));
        final int g = Math.min(255, Math.max(0, (int) Math.round(lerp(ag, bg, t))));
        final int bl = Math.min(255, Math.max(0, (int) Math.round(lerp(ab, bb, t))));
        return (r << 16) | (g << 8) | bl;
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /** Cached lookup from formatted/base route names to RGB route colors. */
    public static final class RouteColorIndex {

        public static final RouteColorIndex EMPTY = new RouteColorIndex(Map.of());

        private final Map<String, Integer> byName;

        private RouteColorIndex(Map<String, Integer> byName) {
            this.byName = byName;
        }

        public static RouteColorIndex build(MapDataCache.DimensionData data, Catalog catalog) {
            final Map<String, Integer> colors = new HashMap<>();
            if (catalog != null) {
                for (var route : catalog.routes()) {
                    putRouteNames(colors, route.name(), route.color());
                }
            }
            if (data != null) {
                for (MapRoute route : data.routes) {
                    putRouteNames(colors, route.name, route.color);
                }
                for (List<TrackRoutePalette.Entry> entries : data.routePalette.values()) {
                    for (TrackRoutePalette.Entry entry : entries) {
                        putRouteNames(colors, entry.name(), entry.color());
                    }
                }
            }
            return colors.isEmpty() ? EMPTY : new RouteColorIndex(Map.copyOf(colors));
        }

        private static void putRouteNames(Map<String, Integer> colors, String rawName, int color) {
            if (rawName == null || rawName.isEmpty()) {
                return;
            }
            final int rgb = color & 0xFFFFFF;
            final String formatted = MtrNameFormat.format(rawName);
            if (!formatted.isEmpty()) {
                colors.putIfAbsent(formatted, rgb);
            }
            final String rawBase = rawName.split("\\|\\|", 2)[0].replace('|', ' ').trim();
            if (!rawBase.isEmpty()) {
                colors.putIfAbsent(rawBase, rgb);
            }
        }

        public Integer resolveRouteColor(String cleanedLabel) {
            if (cleanedLabel == null || cleanedLabel.isEmpty() || byName.isEmpty()) {
                return null;
            }
            final Integer exact = byName.get(cleanedLabel);
            if (exact != null) {
                return exact;
            }
            final int arrow = cleanedLabel.indexOf('→');
            if (arrow > 0) {
                final String prefix = cleanedLabel.substring(0, arrow).trim();
                final Integer byPrefix = byName.get(prefix);
                if (byPrefix != null) {
                    return byPrefix;
                }
                final int branch = prefix.indexOf(MtrNameFormat.BRANCH_GAP);
                if (branch > 0) {
                    final Integer byBase = byName.get(prefix.substring(0, branch).trim());
                    if (byBase != null) {
                        return byBase;
                    }
                }
            }
            final int branch = cleanedLabel.indexOf(MtrNameFormat.BRANCH_GAP);
            if (branch > 0) {
                final Integer byBase = byName.get(cleanedLabel.substring(0, branch).trim());
                if (byBase != null) {
                    return byBase;
                }
            }
            return null;
        }

        public int[] distinctRouteColors(MapLandmark landmark) {
            if (landmark == null || landmark.description().isEmpty()) {
                return new int[0];
            }
            final LinkedHashSet<Integer> distinct = new LinkedHashSet<>();
            for (String route : landmark.description().split(", ")) {
                final String cleaned = MtrNameFormat.format(route);
                if (cleaned.isEmpty()) {
                    continue;
                }
                final Integer rawColor = resolveRouteColor(cleaned);
                if (rawColor == null) {
                    continue;
                }
                distinct.add(liftContrastIfDark(rawColor));
                if (distinct.size() >= 4) {
                    break;
                }
            }
            final int[] result = new int[distinct.size()];
            int i = 0;
            for (int color : distinct) {
                result[i++] = color;
            }
            return result;
        }
    }
}
