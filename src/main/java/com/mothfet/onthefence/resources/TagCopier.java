package com.mothfet.onthefence.resources;

import com.mothfet.onthefence.registry.OTFBlocks;
import com.mothfet.onthefence.registry.OTFTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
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

        OTFBlocks.getSwingGates().forEach((gateId, swingGate) -> {
            Optional<? extends T> ours = lookup.apply(gateId);
            Block baseGate = swingGate.getBaseGate();
            if (ours.isEmpty() || baseGate == null) return;
            if (items && baseGate.asItem() == Items.AIR) return;
            ResourceLocation baseId = items
                    ? ForgeRegistries.ITEMS.getKey(baseGate.asItem())
                    : ForgeRegistries.BLOCKS.getKey(baseGate);
            lookup.apply(baseId).ifPresent(original -> originalToHalf.put(original, ours.get()));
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
            addTo(tags, lookup, "mineable/pickaxe", OTFBlocks.IRON_SWING_GATE, OTFBlocks.GOLD_SWING_GATE);
            addTo(tags, lookup, "needs_stone_tool", OTFBlocks.IRON_SWING_GATE);
            addTo(tags, lookup, "needs_iron_tool", OTFBlocks.GOLD_SWING_GATE);
            // avoid conflict with quark double-gates/doors
            addTo(tags, lookup, "quark:non_double_door", OTFBlocks.getSwingGates().keySet().toArray(new ResourceLocation[0]));

            tags.merge(OTFTags.HALF_FENCES.location(), allHalfFences, (existing, added) -> {
                List<T> combined = new ArrayList<>(existing);
                combined.addAll(added);
                return combined;
            });
        }
    }

    private static <T> void addTo(Map<ResourceLocation, Collection<T>> tags, Function<ResourceLocation, Optional<? extends T>> lookup,
                                  String vanillaTag, ResourceLocation... ids) {
        List<T> added = new ArrayList<>();
        for (ResourceLocation id : ids) lookup.apply(id).ifPresent(added::add);
        tags.merge(new ResourceLocation(vanillaTag), added, (existing, more) -> {
            List<T> combined = new ArrayList<>(existing);
            combined.addAll(more);
            return combined;
        });
    }
}