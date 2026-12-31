package io.github.teamcreating.mtrmap.navigation.client;

import com.mojang.logging.LogUtils;
import io.github.teamcreating.mtrmap.navigation.client.ui.NavigationUi;
import io.github.teamcreating.mtrmap.navigation.core.ConnectionPlan;
import io.github.teamcreating.mtrmap.navigation.core.JourneyTracker;
import io.github.teamcreating.mtrmap.navigation.core.Model.*;
import io.github.teamcreating.mtrmap.navigation.client.overlay.OverlayApiAdapter;
import java.util.*;

/** Client-thread bridge between journey state and the map view registry. */
public final class OverlayBridge {
    private OverlayBridge() {}

    public interface HostBridge {
        String currentDimension();
        Catalog currentCatalog();
        String displayName();
        void openPlanTarget(String navDimension, String stationId);
        default void logInfo(String message) {}
        void logWarn(String message, Throwable error);
    }

    public interface ApiRuntime {
        boolean isClientPresent();
        boolean isWorldReady(String navDimension);
        HighlightStatus highlightStatus();
        void ensureNavigationRegistered();
        void syncState(String dimension, JourneyTracker.State tracking, Plan preview, Plan geometryPlan, boolean needsCatalog);
        Catalog catalog(String navDimension);
        List<List<WorldPoint>> curves(Plan plan);
        void resetSession();
    }

    public enum HighlightStatus { INACTIVE, WAITING, UNAVAILABLE, PARTIAL, READY }

    public record WorldPoint(double x, double z) {}

    public record Plan(String dimension, Journey journey, ConnectionPlan reference) {
        public Plan {
            Objects.requireNonNull(dimension);
            if ((journey == null) == (reference == null)) throw new IllegalArgumentException("Expected one plan");
        }
    }

    private static ApiRuntime runtime;
    private static Plan selectedPlan;
    private static boolean showCurves;
    private static Plan preview;

    public static boolean isAvailable() { return runtime().isClientPresent(); }

    public static HighlightStatus highlightStatus() {
        return runtime == null ? HighlightStatus.INACTIVE : runtime.highlightStatus();
    }

    public static boolean isWorldReady(String dimension) {
        return runtime != null && runtime.isWorldReady(dimension);
    }

    public static boolean isPreviewEnabled() {
        return preview != null;
    }

    public static void togglePreview() {
        preview = preview == null ? selectedPlan : null;
    }

    public static void selectPlan(String dimension, Journey journey, ConnectionPlan reference, boolean curves) {
        selectedPlan = journey == null && reference == null ? null : new Plan(dimension, journey, reference);
        showCurves = curves;
        if (preview != null) preview = selectedPlan;
    }

    public static void leavePlan() {
        selectedPlan = null;
        showCurves = false;
    }

    public static void clearPreviewTarget() {
        preview = null;
    }

    public static void tick(String dimension, JourneyTracker.State tracking) {
        ApiRuntime rt = runtime();
        if (rt == null) return;
        rt.ensureNavigationRegistered();
        if (tracking != null) clearPreviewTarget();
        rt.syncState(dimension, tracking, preview, showCurves ? selectedPlan : null, selectedPlan != null);
    }

    public static void resetSession() {
        clearPreviewTarget();
        leavePlan();
        if (runtime != null) runtime.resetSession();
    }

    public static Catalog catalog(String dimension) {
        if (dimension == null || dimension.isBlank()) return null;
        return runtime().catalog(dimension);
    }

    public static List<List<WorldPoint>> curves(String dimension, Journey journey, ConnectionPlan reference) {
        if (runtime == null || selectedPlan == null || !selectedPlan.dimension().equals(dimension)
                || selectedPlan.journey() != journey || selectedPlan.reference() != reference) return List.of();
        return runtime.curves(selectedPlan);
    }

    private static ApiRuntime runtime() {
        if (runtime == null) {
            runtime = new OverlayApiAdapter(new HostBridge() {
                @Override public String currentDimension() { return NavigationClient.currentDimension(); }
                @Override public Catalog currentCatalog() { return NavigationClient.catalog; }
                @Override public String displayName() { return NavigationClient.tr("mtrnav.title"); }
                @Override public void openPlanTarget(String navDimension, String stationId) {
                        NavigationUi.openPlanFromOverlay(navDimension, stationId);
                }
                @Override public void logInfo(String message) {
                        LogUtils.getLogger().info(message);
                }
                @Override public void logWarn(String message, Throwable error) {
                        LogUtils.getLogger().warn(message, error);
                }
            });
        }
        return runtime;
    }
}
