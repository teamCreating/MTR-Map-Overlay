package io.github.teamcreating.mtrmap.mixin.client.atlas;

import io.github.teamcreating.mtrmap.integration.atlas.EmberAtlas;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After terrain, inside the reveal scissor and before native markers, radar and player. */
@Pseudo
@Mixin(targets = EmberAtlas.SCREEN, remap = false)
public abstract class EmberWorldMapMixin {
    @Inject(method = {"render", "method_25394", "m_88315_"}, require = 0, remap = false,
            at = @At(value = "INVOKE", target = "Ldev/tysontheember/embersatlas/client/worldmap/WorldMapScreen;markersShown()Z"))
    private void mtrmap$world(GuiGraphics graphics, int x, int y, float delta, CallbackInfo ci) {
        EmberAtlas.render(this, graphics, x, y);
    }
}
