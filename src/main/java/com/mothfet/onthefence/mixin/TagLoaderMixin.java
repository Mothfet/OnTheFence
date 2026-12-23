package com.mothfet.onthefence.mixin;

import com.mothfet.onthefence.resources.TagCopier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

@Mixin(TagLoader.class)
public abstract class TagLoaderMixin<T> {
    @Shadow
    @Final
    private Function<ResourceLocation, Optional<? extends T>> idToValue;
    @Shadow
    @Final
    private String directory;

    @Inject(method = "build(Ljava/util/Map;)Ljava/util/Map;", at = @At("RETURN"))
    private void onthefence$copyFenceTags(Map<ResourceLocation, List<TagLoader.EntryWithSource>> builders,
                                          CallbackInfoReturnable<Map<ResourceLocation, Collection<T>>> cir) {
        if (directory.equals("tags/blocks")) {
            TagCopier.copy(cir.getReturnValue(), idToValue, false);
        } else if (directory.equals("tags/items")) {
            TagCopier.copy(cir.getReturnValue(), idToValue, true);
        }
    }
}
