package com.mothfet.onthefence.mixin;

import com.mothfet.onthefence.registry.OTFBlocks;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ForgeRegistry.class, remap = false)
public abstract class ForgeRegistryMixin<V> {

    @Shadow
    public abstract ResourceKey<Registry<V>> getRegistryKey();

    @SuppressWarnings("unchecked")
    @Inject(method = "freeze", at = @At("HEAD"))
    private void onthefence$beforeFreeze(CallbackInfo ci) {
        if (this.getRegistryKey().equals(Registries.BLOCK)) {
            OTFBlocks.registerHalfFences((IForgeRegistry<Block>) this);
        }
    }
}
