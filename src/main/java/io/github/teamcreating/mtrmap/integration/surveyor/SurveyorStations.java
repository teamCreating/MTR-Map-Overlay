package io.github.teamcreating.mtrmap.integration.surveyor;

import io.github.teamcreating.mtrmap.MTRMap;
import io.github.teamcreating.mtrmap.config.MTRMapConfig;
import io.github.teamcreating.mtrmap.mapdata.MapDataCache;
import io.github.teamcreating.mtrmap.mapdata.MapLandmark;
import io.github.teamcreating.mtrmap.integration.surveyor.StationProjection.Options;
import io.github.teamcreating.mtrmap.integration.surveyor.StationProjection.Station;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.lang.reflect.Method;
import java.util.*;

/** Client-side projection into Surveyor 1.x. Only our global station keys are reconciled. */
public final class SurveyorStations {
    private static final String ROOT = "folk.sisby.surveyor.";
    private static final String PATH = "station/";
    private static final String PEER = "mtrsurveyor";
    private static SurveyorStations api;
    private static boolean checked;
    private static volatile boolean failed;
    private static Level previous;
    private static MapDataCache.DimensionData last;
    private static Options options;
    private static int cooldown;
    private static long nextAudit;

    // All references to Surveyor stay behind the loader check. Connector and Fabric use distinct MC mappings.
    private final Class<?> store = Class.forName(ROOT + "landmark.WorldLandmarks");
    private final Class<?> landmark = Class.forName(ROOT + "landmark.Landmark");
    private final Class<?> components = Class.forName(ROOT + "landmark.component.LandmarkComponentMap");
    private final Class<?> type = Class.forName(ROOT + "landmark.component.LandmarkComponentType");
    private final Class<?> types = Class.forName(ROOT + "landmark.component.LandmarkComponentTypes");
    private final UUID global = (UUID) store.getField("GLOBAL").get(null);
    private final Object pos = types.getField("POS").get(null), name = types.getField("NAME").get(null);
    private final Method of = store.getMethod("of", Level.class);
    private final Method entries = store.getMethod("asMap", UUID.class, Class.forName(ROOT + "SurveyorExploration"));
    private final Method read = landmark.getMethod("get", type);
    private final Method owner = landmark.getMethod("owner");
    private final Method id = landmark.getMethod("id");
    private final Method builder = components.getMethod("builder");
    private final Method add = builder.getReturnType().getMethod("add", type, Object.class);
    private final Method build = builder.getReturnType().getMethod("build");
    private final java.lang.reflect.Constructor<?> create = landmark.getConstructor(UUID.class, ResourceLocation.class, components);
    private final Method put = store.getMethod("putForBatch", Table.class, landmark);
    private final Method remove = store.getMethod("removeForBatch", Table.class, UUID.class, ResourceLocation.class);
    private final Method publish = store.getMethod("handleChanged", Table.class, boolean.class, UUID.class);
    private final boolean peer = MTRMap.isModLoaded(PEER);

    private SurveyorStations() throws ReflectiveOperationException {
        Class.forName(ROOT + "WorldSummary").getMethod("enableLandmarks").invoke(null);
    }

    public static void clear() {
        previous = null;
        last = null;
        options = null;
        cooldown = 0;
    }

    public static void tick() {
        if (!checked) {
            checked = true;
            if (MTRMap.isModLoaded("surveyor")) {
                try {
                    api = new SurveyorStations();
                } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
                    disable(ex);
                }
            }
        }
        if (api == null || failed) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || mc.player == null || mc.getConnection() == null) return;
        if (level == previous && --cooldown > 0) return;
        cooldown = 10;
        var dim = level.dimension().location();
        String key = dim.getNamespace() + "/" + dim.getPath();
        var config = MTRMapConfig.INSTANCE;
        var flags = new Options(config.enabled.get() && config.showStationLandmarks.get(),
                config.showEmptyStation.get(), api.peer);
        boolean full = MapDataCache.hasServerData(key);
        var data = MapDataCache.get(key);
        // A remote provider may send its landmarks after our snapshot, without changing MTR data.
        long now = System.nanoTime();
        if (previous == level && data == last && flags.equals(options) && !api.retry && now < nextAudit) return;
        nextAudit = now + java.util.concurrent.TimeUnit.MINUTES.toNanos(1);
        previous = level;
        last = data;
        options = flags;
        api.retry = false;
        var server = mc.getSingleplayerServer();
        if (server == null) {
            api.sync(level, data.landmarks, flags, full);
        } else {
            // Surveyor shares the integrated server's WorldSummary with the client.
            var dimension = level.dimension();
            server.execute(() -> api.sync(server.getLevel(dimension), data.landmarks, flags, full));
        }
    }

    private volatile boolean retry;
    private boolean reported;

    private static void disable(Throwable ex) {
        failed = true;
        MTRMap.LOGGER.warn("[MTRMap] Surveyor station integration disabled for this session", ex);
    }

    /** Only replace matching global station pins while their vector symbol is actually enabled. */
    public static boolean covered(Object value, Set<String> stations) {
        if (api == null || failed || !api.landmark.isInstance(value)) return false;
        try {
            if (!api.global.equals(api.owner.invoke(value))) return false;
            var location = (ResourceLocation) api.id.invoke(value);
            String id = owned(location) ? location.getPath().substring(PATH.length()) : peerStation(location);
            return id != null && stations.contains(id);
        } catch (ReflectiveOperationException ex) {
            disable(ex);
            return false;
        }
    }

    private static String peerStation(ResourceLocation id) {
        String path = id.getPath();
        return id.getNamespace().equals(PEER) && path.contains("_station/")
                ? path.substring(path.lastIndexOf('/') + 1) : null;
    }

    private static boolean owned(ResourceLocation id) {
        return id.getNamespace().equals(MTRMap.MOD_ID) && id.getPath().startsWith(PATH);
    }

    private static ResourceLocation key(String id) {
        return ResourceLocation.fromNamespaceAndPath(MTRMap.MOD_ID, PATH + id);
    }

    private void sync(Level level, List<MapLandmark> source, Options flags, boolean full) {
        try {
            Object world = of.invoke(null, level);
            if (world == null) {
                retry = true;
                return;
            }
            var existing = new HashMap<String, Station>();
            var supplied = new HashSet<String>();
            var all = (Map<?, ?>) entries.invoke(world, global, null);
            for (var entry : all.entrySet()) {
                var location = (ResourceLocation) entry.getKey();
                String path = location.getPath();
                String external = peerStation(location);
                if (external != null) {
                    supplied.add(external);
                } else if (owned(location)) {
                    var point = (BlockPos) read.invoke(entry.getValue(), pos);
                    var label = (Component) read.invoke(entry.getValue(), name);
                    existing.put(path.substring(PATH.length()), point == null || label == null ? null
                            : new Station(point.getX(), point.getY(), point.getZ(), label.getString()));
                }
            }
            var delta = StationProjection.diff(source, existing, supplied, flags, full);
            var changes = HashBasedTable.create();
            for (String station : delta.removals()) remove.invoke(world, changes, global, key(station));
            for (var entry : delta.updates().entrySet()) {
                var value = entry.getValue();
                Object b = builder.invoke(null);
                add.invoke(b, pos, new BlockPos(value.x(), value.y(), value.z()));
                add.invoke(b, name, Component.literal(value.name()));
                put.invoke(world, changes, create.newInstance(global, key(entry.getKey()), build.invoke(b)));
            }
            // Local change events update frontends without broadcasting player waypoints.
            if (!changes.isEmpty()) publish.invoke(world, changes, true, null);
            if (!reported && (!changes.isEmpty() || flags.peer() || !existing.isEmpty())) {
                MTRMap.LOGGER.info("[MTRMap] Surveyor station sync: {} existing, {} changes, peer={}",
                        existing.size(), changes.size(), flags.peer());
                reported = true;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            disable(ex);
        }
    }
}
