package io.github.teamcreating.mtrmap.mapdata;

/** Independent host views, shared lifecycle; no optional map classes are loaded by cache cleanup. */
public final class ClientPlanarScenes {
    public static final PlanarMapCache XAERO = new PlanarMapCache();
    public static final PlanarMapCache JOURNEYMAP = new PlanarMapCache();

    private static PlanarMapCache.Style emberStyle = PlanarMapCache.Style.DEFAULT;
    private static PlanarMapCache ember = new PlanarMapCache();

    /** Keep one bounded scene for Ember, including when the active style changes in place. */
    public static PlanarMapCache ember(PlanarMapCache.Style style) {
        if (style != emberStyle) {
            ember = new PlanarMapCache(PlanarMapCache.DEFAULT_MAX_QUADS, style);
            emberStyle = style;
        }
        return ember;
    }

    public static final PlanarMapCache ANTIQUE = new PlanarMapCache(PlanarMapCache.DEFAULT_MAX_QUADS, PlanarMapCache.Style.ANTIQUE);

    private ClientPlanarScenes() {
    }

    public static void clear() {
        XAERO.clear();
        JOURNEYMAP.clear();
        ember.clear();
        ANTIQUE.clear();
    }
}
