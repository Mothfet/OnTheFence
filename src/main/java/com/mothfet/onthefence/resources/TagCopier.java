package com.mothfet.onthefence.resources;

import com.mothfet.onthefence.registry.OTFBlocks;
import com.mothfet.onthefence.registry.OTFTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;
import java.util.function.Function;

public final class TagCopier {
    private TagCopier() {
    }

    public static <T> void copy(Map<ResourceLocation, Collection<T>> tags,
                                Function<ResourceLocation, Optional<? extends T>> lookup, boolean items) {
        Map<T, T> originalToHalf = new HashMap<>();
        List<T> allHalfFences = new ArrayList<>();

        OTFBlocks.getHalfFences().forEach((halfId, halfFence) -> {
            Optional<? extends T> half = lookup.apply(halfId);
            if (half.isEmpty()) return;
            allHalfFences.add(half.get());

            if (items && halfFence.getBaseFence().asItem() == Items.AIR) return;
            ResourceLocation originalId = items
                    ? ForgeRegistries.ITEMS.getKey(halfFence.getBaseFence().asItem())
                    : ForgeRegistries.BLOCKS.getKey(halfFence.getBaseFence());
            lookup.apply(originalId).ifPresent(original -> originalToHalf.put(original, half.get()));
        });
        if (allHalfFences.isEmpty()) return;

        tags.replaceAll((tagId, members) -> {
            List<T> extra = new ArrayList<>();
            for (T member : members) {
                T half = originalToHalf.get(member);
                if (half != null) extra.add(half);
            }
            if (extra.isEmpty()) return members;
            List<T> combined = new ArrayList<>(members);
            combined.addAll(extra);
            return combined;
        });

        if (!items) {
            tags.merge(OTFTags.HALF_FENCES.location(), allHalfFences, (existing, added) -> {
                List<T> combined = new ArrayList<>(existing);
                combined.addAll(added);
                return combined;
            });
        }
    }
}