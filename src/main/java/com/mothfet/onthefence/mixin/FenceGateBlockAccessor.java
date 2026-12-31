package com.mothfet.onthefence.mixin;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.FenceGateBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FenceGateBlock.class)
public interface FenceGateBlockAccessor {
    @Accessor("openSound")
    SoundEvent onthefence$getOpenSound();

    @Accessor("closeSound")
    SoundEvent onthefence$getCloseSound();
}
