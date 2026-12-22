package com.mothfet.onthefence.mixin;

import com.mothfet.onthefence.registry.OTFTags;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FenceBlock.class)
public abstract class FenceBlockMixin {

    @Inject(method = "connectsTo", at = @At("HEAD"), cancellable = true)
    private void onthefence$noHalfToFullConnection(BlockState neighbour, boolean isSideSolid, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        if (!(self instanceof Block block) || !(neighbour.getBlock() instanceof FenceBlock)) return;

        boolean selfIsHalf = block.defaultBlockState().is(OTFTags.HALF_FENCES);
        boolean neighbourIsHalf = neighbour.is(OTFTags.HALF_FENCES);
        if (selfIsHalf != neighbourIsHalf) {
            cir.setReturnValue(false);
        }
    }
}


// todo: add lower half slab connection ??