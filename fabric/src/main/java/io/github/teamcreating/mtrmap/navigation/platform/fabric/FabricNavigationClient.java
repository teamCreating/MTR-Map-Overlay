package io.github.teamcreating.mtrmap.navigation.platform.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.teamcreating.mtrmap.navigation.client.NavigationClient;
import io.github.teamcreating.mtrmap.navigation.client.WalkingClient;
import io.github.teamcreating.mtrmap.navigation.network.*;
import net.minecraft.client.KeyMapping;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.command.v2.*;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import org.lwjgl.glfw.GLFW;

public final class FabricNavigationClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        var open = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mtrnav.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "category.mtrnav"));
        NavigationClient.openKey = () -> open.getTranslatedKeyMessage().getString();
        NavigationClient.isOpenKey = open::matches;
        NavigationClient.transport(() -> ClientPlayNetworking.canSend(NavRequest.TYPE), ClientPlayNetworking::send);
        NavigationClient.vehicleTransport(() -> ClientPlayNetworking.canSend(NavRequestV3.TYPE), ClientPlayNetworking::send);
        WalkingClient.transport(() -> ClientPlayNetworking.canSend(WalkingRequest.TYPE), ClientPlayNetworking::send, () -> ClientPlayNetworking.canSend(NavRequestV2.TYPE), ClientPlayNetworking::send);
        ClientPlayNetworking.registerGlobalReceiver(WalkingChunk.TYPE, (chunk, context) -> context.client().execute(() -> WalkingClient.chunk(chunk)));
        ClientPlayNetworking.registerGlobalReceiver(NavChunk.TYPE, (chunk, context) -> context.client().execute(() -> NavigationClient.chunk(chunk)));
        ClientTickEvents.END_CLIENT_TICK.register(client -> { NavigationClient.tick(); while (open.consumeClick()) NavigationClient.open(); });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> dispatcher.register(ClientCommandManager.literal("mtrnav").executes(context -> { NavigationClient.open(); return 1; })));
        HudRenderCallback.EVENT.register((graphics, delta) -> NavigationClient.renderHud(graphics));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> NavigationClient.reset());
    }
}
