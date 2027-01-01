package io.github.teamcreating.mtrmap.navigation.client;

import com.mojang.logging.LogUtils;
import io.github.teamcreating.mtrmap.navigation.core.SurfaceMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/** Resolve files once per world session on the client thread. Decode off the render thread. */
public final class OfflineTerrain {
    private static CompletableFuture<SurfaceMap> pending;

    private OfflineTerrain() {}

    public static void reset() { pending = null; }

    public static SurfaceMap current() {
        if (pending == null) {
            var mc = Minecraft.getInstance();
            if (mc.level == null) return SurfaceMap.EMPTY;
            Path root;
            if (mc.getSingleplayerServer() != null) {
                root = mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).resolve("mtrnav");
            } else if (mc.getCurrentServer() != null) {
                String address = mc.getCurrentServer().ip.strip().toLowerCase(Locale.ROOT);
                if (address.contains("*")) return SurfaceMap.EMPTY;
                root = mc.gameDirectory.toPath().resolve("config/mtrnav/maps")
                        .resolve("server-" + URLEncoder.encode(address, StandardCharsets.UTF_8));
            } else return SurfaceMap.EMPTY;
            var dimension = mc.level.dimension().location();
            Path file = root.resolve(dimension.getNamespace()).resolve(dimension.getPath() + ".mtn").normalize();
            if (!file.startsWith(root.normalize())) return SurfaceMap.EMPTY;
            pending = CompletableFuture.supplyAsync(() -> {
                try {
                    return SurfaceMap.read(file);
                } catch (NoSuchFileException missing) {
                    return SurfaceMap.EMPTY;
                } catch (IOException | RuntimeException invalid) {
                    LogUtils.getLogger().warn("[MTR Navigation] Cannot read surface map {}", file, invalid);
                    return SurfaceMap.EMPTY;
                }
            });
        }
        return pending.getNow(SurfaceMap.EMPTY);
    }
}
