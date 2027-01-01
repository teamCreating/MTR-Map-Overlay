package io.github.teamcreating.mtrmap.navigation.client.ui.workspace;

import io.github.teamcreating.mtrmap.navigation.client.ui.framework.SlideDrawer;

/**
 * Navigation and drawer host interface shared by all maps.
 */
public interface WorkspaceHost {
    enum Tab { PLAN, BOARD, ACTIVE, WALKING, HUD }

    void switchTab(Tab tab);
    default void journeyStarted() { switchTab(Tab.ACTIVE); }
    void openDrawer(SlideDrawer drawer);
    void closeDrawer();
    void openStationBoard(String stationId);
    void openPlanWithStation(String stationId, boolean asOrigin);
    void enterHudPreviewMode();
    void closeWorkspace();
}
