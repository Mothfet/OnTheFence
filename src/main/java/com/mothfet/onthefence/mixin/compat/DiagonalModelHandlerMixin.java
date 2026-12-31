package com.mothfet.onthefence.mixin.compat;

import com.mothfet.onthefence.compat.DiagonalHalfFenceBlock;
import fuzs.diagonalblocks.client.handler.DiagonalModelHandler;
import fuzs.puzzleslib.api.event.v1.core.EventResultHolder;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

@Mixin(value = DiagonalModelHandler.class, remap = false)
public abstract class DiagonalModelHandlerMixin {

    // prevent diagonal blocks from overwriting the diagonal model we've already made
    @Inject(method = "onModifyUnbakedModel", at = @At("HEAD"), cancellable = true)
    private static void onthefence$skipHalfFences(ResourceLocation modelLocation, Supplier<UnbakedModel> unbakedModel,
                                                  Function<ResourceLocation, UnbakedModel> modelGetter,
                                                  BiConsumer<ResourceLocation, UnbakedModel> modelAdder,
                                                  CallbackInfoReturnable<EventResultHolder<UnbakedModel>> cir) {
        ResourceLocation blockId = new ResourceLocation(modelLocation.getNamespace(), modelLocation.getPath());
        if (BuiltInRegistries.BLOCK.get(blockId) instanceof DiagonalHalfFenceBlock) {
            cir.setReturnValue(EventResultHolder.pass());
        }
    }
}