package com.mothfet.onthefence.registry;

import com.mothfet.onthefence.OnTheFence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public class OTFTags {
    public static final TagKey<Block> HALF_FENCES = BlockTags.create(new ResourceLocation(OnTheFence.MODID, "half_fences"));
}
