package com.mothfet.onthefence.compat;

import com.mothfet.onthefence.block.HalfFenceBlock;
import fuzs.diagonalblocks.api.v2.impl.ForgeDiagonalFenceBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DiagonalHalfFenceBlock extends ForgeDiagonalFenceBlock {
    private final HalfFenceBlock halfFence;

    public DiagonalHalfFenceBlock(HalfFenceBlock halfFence) {
        super(halfFence);
        this.halfFence = halfFence;
    }

    @Override
    public MutableComponent getName() {
        return halfFence.getName();
    }

    @Override
    protected VoxelShape[] makeShapes(float nodeWidth, float extensionWidth, float nodeHeight, float extensionBottom, float extensionHeight) {
        float[] h = HalfFenceBlock.halfHeights(nodeHeight, extensionBottom);
        return super.makeShapes(nodeWidth, extensionWidth, h[0], h[1], h[2]);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : HalfFenceBlock.withRailConnections(state, context.getLevel(), context.getClickedPos());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        state = super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
        return direction.getAxis().isHorizontal()
                ? HalfFenceBlock.withRailConnection(state, level, neighbourPos, neighbour, direction)
                : state;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return halfFence.getFlammability(halfFence.defaultBlockState(), level, pos, direction);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return halfFence.getFireSpreadSpeed(halfFence.defaultBlockState(), level, pos, direction);
    }


}
