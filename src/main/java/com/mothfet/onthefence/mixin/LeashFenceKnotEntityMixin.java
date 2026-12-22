package com.mothfet.onthefence.mixin;

import com.mothfet.onthefence.registry.OTFTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LeashFenceKnotEntity.class)
public abstract class LeashFenceKnotEntityMixin extends HangingEntity {

    protected LeashFenceKnotEntityMixin(EntityType<? extends HangingEntity> type, Level level) {
        super(type, level);
    }

    @Inject(method = "recalculateBoundingBox", at = @At("TAIL"))
    private void onthefence$lowerOnHalfFence(CallbackInfo ci) {
        if (this.pos == null || !this.level().isLoaded(this.pos)) return;

        if (this.level().getBlockState(this.pos).is(OTFTags.HALF_FENCES)) {
            double drop = 0.5;
            this.setPosRaw(this.getX(), this.getY() - drop, this.getZ());
            this.setBoundingBox(this.getBoundingBox().move(0.0, -drop, 0.0));
        }
    }
}
