package com.mothfet.onthefence.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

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

    public static float[] halfHeights(float nodeHeight, float extensionBottom) {
        if (nodeHeight == 24.0F) return new float[]{16.0F, 0.0F, 16.0F};
        if (extensionBottom == 6.0F) return new float[]{8.0F, 4.0F, 7.0F};
        return new float[]{0.8F, 0.0F, 8.0F};
    }

    @Override
    protected VoxelShape[] makeShapes(float nodeWidth, float extensionWidth, float nodeHeight, float extensionBottom, float extensionHeight) {
        float[] h = halfHeights(nodeHeight, extensionBottom);
        return super.makeShapes(nodeWidth, extensionWidth, h[0], h[1], h[2]);
    }

    // connecting to other blocks
    private static final Map<Direction, VoxelShape> RAIL_SHAPES = Map.of(
            Direction.NORTH, Block.box(7, 4, 15, 9, 7, 16),
            Direction.SOUTH, Block.box(7, 4, 0, 9, 7, 1),
            Direction.WEST, Block.box(15, 4, 7, 16, 7, 9),
            Direction.EAST, Block.box(0, 4, 7, 1, 7, 9));

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : withRailConnections(state, context.getLevel(), context.getClickedPos());
    }

    public static BlockState withRailConnections(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighbourPos = pos.relative(direction);
            state = withRailConnection(state, level, neighbourPos, level.getBlockState(neighbourPos), direction);
        }
        return state;
    }

    public static BlockState withRailConnection(BlockState state, BlockGetter level, BlockPos neighbourPos, BlockState neighbour, Direction direction) {
        BooleanProperty side = PROPERTY_BY_DIRECTION.get(direction);
        if (!state.getValue(side) && !isExceptionForConnection(neighbour) && railLandsOnSolid(level, neighbourPos, neighbour, direction)) {
            return state.setValue(side, true);
        }
        return state;
    }

    private static boolean railLandsOnSolid(BlockGetter level, BlockPos neighbourPos, BlockState neighbour, Direction direction) {
        VoxelShape shape = neighbour.getCollisionShape(level, neighbourPos);
        return !shape.isEmpty() && !Shapes.joinIsNotEmpty(RAIL_SHAPES.get(direction), shape, BooleanOp.ONLY_FIRST);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour,
                                  LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        state = super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
        if (direction.getAxis().isHorizontal()) {
            state = withRailConnection(state, level, neighbourPos, neighbour, direction);
        }
        return state;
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
