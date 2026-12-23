package com.mothfet.onthefence.mixin.compat;

import com.mothfet.onthefence.registry.OTFTags;
import fuzs.diagonalblocks.api.v2.impl.DiagonalFenceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DiagonalFenceBlock.class, remap = false)
public abstract class DiagonalFenceBlockMixin {

    @Inject(method = "attachesDiagonallyTo", at = @At("HEAD"), cancellable = true)
    private void onthefence$noHalfToFullDiagonal(BlockState neighbour, CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        if (self instanceof Block block && block.defaultBlockState().is(OTFTags.HALF_FENCES) != neighbour.is(OTFTags.HALF_FENCES)) {
            cir.setReturnValue(false);
        }
    }
}
