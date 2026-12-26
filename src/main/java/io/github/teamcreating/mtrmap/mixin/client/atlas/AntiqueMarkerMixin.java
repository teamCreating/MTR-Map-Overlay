package io.github.teamcreating.mtrmap.mixin.client.atlas;

import io.github.teamcreating.mtrmap.integration.atlas.AtlasLayers;
import io.github.teamcreating.mtrmap.integration.surveyor.SurveyorStations;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** AA4 builds a fresh marker map per pass. Suppress our matching pins only during vector rendering. */
@Pseudo
@Mixin(targets = "folk.sisby.antique_atlas.WorldAtlasData", remap = false)
public abstract class AntiqueMarkerMixin {
    @Inject(method = "getAllMarkers(I)Ljava/util/Map;", at = @At("RETURN"), require = 0, remap = false)
    private void mtrmap$deduplicate(int tileChunks, CallbackInfoReturnable<Map<?, ?>> ci) {
        if (AtlasLayers.drawingAntique()) ci.getReturnValue().keySet().removeIf(SurveyorStations::owns);
    }
}
