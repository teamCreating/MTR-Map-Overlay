package io.github.teamcreating.mtrmap.mixin.client;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface MapKeyAccess {
    @Accessor("clickCount") int mtrmap$clicks();
    @Accessor("clickCount") void mtrmap$setClicks(int clicks);
}
