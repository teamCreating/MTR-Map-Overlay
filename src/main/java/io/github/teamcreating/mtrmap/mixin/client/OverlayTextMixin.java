package io.github.teamcreating.mtrmap.mixin.client;

import io.github.teamcreating.mtrmap.extension.OverlayUi;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forward committed Unicode text only while an embedded EditBox owns focus. */
@Mixin(KeyboardHandler.class)
public abstract class OverlayTextMixin {
    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void mtrmap$character(long window, int codePoint, int modifiers, CallbackInfo ci) {
        var client = Minecraft.getInstance();
        if (window == client.getWindow().getWindow() && client.getOverlay() == null
                && OverlayUi.type(codePoint, modifiers)) ci.cancel();
    }
}
