package io.github.teamcreating.mtrmap.navigation.client.ui.workspace;

import io.github.teamcreating.mtrmap.navigation.client.ui.framework.SlideDrawer;

/**
 * Navigation and drawer host interface implemented by WorkspaceScreen.
 */
public interface WorkspaceHost {
    enum Tab { PLAN, BOARD, ACTIVE, WALKING, HUD }

    default boolean embedded() { return false; }
    void switchTab(Tab tab);
    void openDrawer(SlideDrawer drawer);
    void closeDrawer();
    void openStationBoard(String stationId);
    void openPlanWithStation(String stationId, boolean asOrigin);
    void enterHudPreviewMode();
    void closeWorkspace();
}
