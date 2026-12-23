package com.mothfet.onthefence.compat;

import com.mothfet.onthefence.block.HalfFenceBlock;
import fuzs.diagonalblocks.api.v2.DiagonalBlockTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

public class DiagonalFencesCompat  {
    public static void useHalfFenceFactory(ResourceLocation halfFenceId) {
        DiagonalBlockTypes.FENCE.registerBlockFactory(halfFenceId,
                block -> new DiagonalHalfFenceBlock((HalfFenceBlock) block));
    }

    @Nullable
    public static Block diagonalOf(Block block) {
        return DiagonalBlockTypes.FENCE.getBlockConversions().get(block);
    }
}
