package io.github.teamcreating.mtrmap.integration.journeymap;

import io.github.teamcreating.mtrmap.MTRMap;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;

import javax.annotation.ParametersAreNonnullByDefault;

/** Shared lifecycle for the loader-discovered JourneyMap v2 entry point. */
@ParametersAreNonnullByDefault
public abstract class JourneyMapPluginSupport implements IClientPlugin {
    private static IClientAPI clientAPI = null;

    @Override
    public void initialize(IClientAPI api) {
        clientAPI = api;
        JourneyMapToolbar.register();
        JourneyMapForegroundRenderer.register();
        MTRMap.LOGGER.info("[{}] JourneyMap v2 API initialized!", MTRMap.MOD_NAME);
    }

    @Override
    public String getModId() {
        return MTRMap.MOD_ID;
    }

    public static IClientAPI getAPI() {
        return clientAPI;
    }
}
