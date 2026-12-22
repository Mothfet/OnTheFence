package com.mothfet.onthefence.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HalfFenceBlock extends FenceBlock {
    private final Block baseFence;

    public HalfFenceBlock(Block baseFence, Properties properties) {
        super(properties);
        this.baseFence = baseFence;
    }

    public Block getBaseFence() {
        return baseFence;
    }

    @Override
    public MutableComponent getName() {
        return Component.translatable("block.onthefence.half_fence", baseFence.getName());
    }

    @Override
    protected VoxelShape[] makeShapes(float nodeWidth, float extensionWidth, float nodeHeight, float extensionBottom, float extensionHeight) {
        if (nodeHeight == 24.0F) {
            return super.makeShapes(nodeWidth, extensionWidth, 16.0F, 0.0F, 16.0F);
        }
        if (extensionBottom == 6.0F) {
            return super.makeShapes(nodeWidth, extensionWidth, 8.0F, 4.0F, 7.0F);
        }
        return super.makeShapes(nodeWidth, extensionWidth, 8.0F, 0.0F, 8.0F);
    }

    // inherit flammability
    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return baseFence.defaultBlockState().getFlammability(level, pos, direction);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return baseFence.defaultBlockState().getFireSpreadSpeed(level, pos, direction);
    }

}
