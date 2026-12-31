package io.github.teamcreating.mtrmap;

import io.github.teamcreating.mtrmap.config.MTRMapConfig;
import io.github.teamcreating.mtrmap.integration.journeymap.JourneyMapIntegration;
import io.github.teamcreating.mtrmap.network.ClientNetworkSync;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.Supplier;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/** Fabric client-side counterpart of the NeoForge /mtrmap command. */
public final class CommandRegistration {
    private CommandRegistration() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        LiteralArgumentBuilder<FabricClientCommandSource> mode = literal("mode")
                .then(literal("station").executes(ctx -> setMode(ctx.getSource(), "station", true, false)))
                .then(literal("platform").executes(ctx -> setMode(ctx.getSource(), "platform", false, true)))
                .then(literal("both").executes(ctx -> setMode(ctx.getSource(), "both", true, true)))
                .executes(ctx -> feedback(ctx.getSource(),
                        Component.translatable("mtrmap.command.mode_current", modeLabel(MTRMapConfig.INSTANCE.waypointMode.get()))));

        LiteralArgumentBuilder<FabricClientCommandSource> config = literal("config")
                .then(boolConfig("enabled", "mtrmap.ui.enabled", MTRMapConfig.INSTANCE.enabled::get,
                        MTRMapConfig.INSTANCE.enabled::set))
                .then(boolConfig("showStations", "mtrmap.ui.stations",
                        MTRMapConfig.INSTANCE.showStationLandmarks::get,
                        MTRMapConfig.INSTANCE.showStationLandmarks::set))
                .then(boolConfig("showPlatforms", "mtrmap.ui.platforms",
                        MTRMapConfig.INSTANCE.showPlatformLandmarks::get,
                        MTRMapConfig.INSTANCE.showPlatformLandmarks::set))
                .then(boolConfig("showDepots", "mtrmap.ui.depots",
                        MTRMapConfig.INSTANCE.showDepotLandmarks::get,
                        MTRMapConfig.INSTANCE.showDepotLandmarks::set))
                .then(boolConfig("routeLines", "mtrmap.ui.routes",
                        MTRMapConfig.INSTANCE.routeLinesEnabled::get,
                        MTRMapConfig.INSTANCE.routeLinesEnabled::set))
                .then(boolConfig("trackLines", "mtrmap.ui.tracks",
                        MTRMapConfig.INSTANCE.trackLinesEnabled::get,
                        MTRMapConfig.INSTANCE.trackLinesEnabled::set))
                .then(boolConfig("trainCars", "mtrmap.ui.trains",
                        MTRMapConfig.INSTANCE.trainCarsEnabled::get,
                        MTRMapConfig.INSTANCE.trainCarsEnabled::set));

        var pids = literal("pidsStyle").executes(ctx -> {
            ctx.getSource().sendFeedback(Component.translatable("mtrmap.ui.pids_style", Component.translatable("mtrmap.pids_style."+MTRMapConfig.INSTANCE.pidsStyle.get()))); return 1;
        });
        for (var style : io.github.teamcreating.mtrmap.config.PidsStyle.values()) pids.then(literal(style.key).executes(ctx -> {
            MTRMapConfig.setPidsStyle(style.key);
            ctx.getSource().sendFeedback(Component.translatable("mtrmap.ui.pids_style", Component.translatable("mtrmap.pids_style."+style.key))); return 1;
        }));
        config.then(pids);
        var dock = literal("hudDock").executes(ctx -> {
            var current = io.github.teamcreating.mtrmap.extension.OverlayHostLayout.Dock.parse(MTRMapConfig.INSTANCE.hudDock.get());
            ctx.getSource().sendFeedback(Component.translatable("mtrmap.ui.dock_position", Component.translatable("mtrmap.dock."+current.key))); return 1;
        });
        for (var d : io.github.teamcreating.mtrmap.extension.OverlayHostLayout.Dock.values()) dock.then(literal(d.key).executes(ctx -> {
            MTRMapConfig.setHudDock(d.key);
            ctx.getSource().sendFeedback(Component.translatable("mtrmap.ui.dock_position", Component.translatable("mtrmap.dock."+d.key))); return 1;
        }));
        config.then(dock);
        dispatcher.register(literal("mtrmap")
                .then(literal("navigation").executes(context -> { io.github.teamcreating.mtrmap.navigation.client.NavigationClient.open(); return 1; }))
                .then(mode)
                .then(config)
                .then(literal("syncRoutes").executes(ctx -> {
                    ClientNetworkSync.requestSync("manual /mtrmap syncRoutes");
                    return feedback(ctx.getSource(), Component.translatable("mtrmap.command.sync_requested"));
                }))
                .then(literal("syncLandmarks").executes(ctx -> {
                    if (!JourneyMapIntegration.isJourneyMapLoaded()) {
                        ctx.getSource().sendError(Component.translatable("mtrmap.command.journeymap_missing"));
                        return 0;
                    }
                    JourneyMapIntegration.requestSync();
                    return feedback(ctx.getSource(), Component.translatable("mtrmap.command.landmarks_requested"));
                }))
                .then(literal("testMarker").executes(ctx -> {
                    var result = JourneyMapIntegration.placeTestMarker();
                    if (!result.success()) {
                        ctx.getSource().sendError(result.message());
                        return 0;
                    }
                    return feedback(ctx.getSource(), result.message());
                })));
    }

    private static int setMode(FabricClientCommandSource source, String mode,
            boolean showStations, boolean showPlatforms) {
        MTRMapConfig.INSTANCE.waypointMode.set(mode);
        MTRMapConfig.INSTANCE.showStationLandmarks.set(showStations);
        MTRMapConfig.INSTANCE.showPlatformLandmarks.set(showPlatforms);
        JourneyMapIntegration.requestSync();
        return feedback(source, Component.translatable("mtrmap.command.mode_set", modeLabel(mode)));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> boolConfig(String name,
            String label, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        return literal(name)
                .then(argument("enabled", BoolArgumentType.bool()).executes(ctx -> {
                    boolean enabled = BoolArgumentType.getBool(ctx, "enabled");
                    setter.accept(enabled);
                    JourneyMapIntegration.requestSync();
                    return feedback(ctx.getSource(), Component.translatable("mtrmap.command.config_set", Component.translatable(label), boolLabel(enabled)));
                }))
                .executes(ctx -> feedback(ctx.getSource(), Component.translatable("mtrmap.command.config_current", Component.translatable(label), boolLabel(getter.get()))));
    }

    private static Component modeLabel(String value) { return Component.translatableWithFallback("mtrmap.mode."+value,value); }
    private static Component boolLabel(boolean value) { return Component.translatable("mtrmap.value."+(value?"enabled":"disabled")); }

    private static int feedback(FabricClientCommandSource source, Component message) {
        source.sendFeedback(message);
        return 1;
    }
}
