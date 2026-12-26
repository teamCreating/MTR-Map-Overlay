package io.github.teamcreating.mtrmap.mixin.client.atlas;

import io.github.teamcreating.mtrmap.integration.atlas.AtlasLayers;
import io.github.teamcreating.mtrmap.integration.surveyor.SurveyorStations;
import java.util.HashMap;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** AA4 builds a fresh marker map per pass. Suppress overlapping station pins only during vector rendering. */
@Pseudo
@Mixin(targets = "folk.sisby.antique_atlas.WorldAtlasData", remap = false)
public abstract class AntiqueMarkerMixin {
    @Inject(method = "getAllMarkers(I)Ljava/util/Map;", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void mtrmap$deduplicate(int tileChunks, CallbackInfoReturnable<Map<?, ?>> ci) {
        var ids = AtlasLayers.antiqueStations();
        if (ids.isEmpty()) return;
        // Filter a copy only. A future AA version may reuse or freeze the returned map.
        var markers = new HashMap<>(ci.getReturnValue());
        if (markers.keySet().removeIf(value -> SurveyorStations.covered(value, ids))) ci.setReturnValue(markers);
    }
}
