package com.mothfet.onthefence.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

// how far each end of the leaf reaches, in pixels past the gate's own 2 blocks
public record SwingGateLayout(int hingeReach, int latchReach) {
    // furthest a leaf reaches into a neighbour
    public static final int MAX_REACH = 8;
    // nothing solid beside it: the leaf stops at the gate's own post, 4px inside
    public static final int OWN_POST = -4;

    public static SwingGateLayout of(BlockGetter level, BlockState state, BlockPos pos) {
        return at(level, SwingGateBlock.along(state), SwingGateBlock.origin(state, pos));
    }

    public static SwingGateLayout at(BlockGetter level, Direction along, BlockPos origin) {
        return new SwingGateLayout(
                reach(level, origin.relative(along.getOpposite()), along.getOpposite()),
                reach(level, origin.relative(along, 2), along));
    }

    public boolean hingePost() {
        return hingeReach == OWN_POST;
    }

    public boolean latchPost() {
        return latchReach == OWN_POST;
    }

    // leaf ends, along the gate from the hinge's outer edge
    public double leafStart() {
        return -hingeReach;
    }

    public double leafEnd() {
        return 32 + latchReach;
    }

    public double leafLength() {
        return leafEnd() - leafStart();
    }

    // a solid column from the ground to 1.5 blocks, in line with the leaf
    private static int reach(BlockGetter level, BlockPos lowerPos, Direction outward) {
        BlockPos upperPos = lowerPos.above();
        BlockState lower = level.getBlockState(lowerPos);
        BlockState upper = level.getBlockState(upperPos);
        // another swing gate would ask this one back, forever
        if (lower.getBlock() instanceof SwingGateBlock || upper.getBlock() instanceof SwingGateBlock) return OWN_POST;

        VoxelShape lowerShape = lower.getCollisionShape(level, lowerPos);
        VoxelShape upperShape = upper.getCollisionShape(level, upperPos);
        if (lowerShape.isEmpty() || upperShape.isEmpty()) return OWN_POST;

        for (int depth = 0; depth <= MAX_REACH; depth++) {
            if (covers(lowerShape, slice(outward, depth, 16)) && covers(upperShape, slice(outward, depth, 8))) return depth;
        }
        return OWN_POST;
    }

    private static VoxelShape slice(Direction outward, int depth, double height) {
        double from = outward.getAxisDirection() == Direction.AxisDirection.POSITIVE ? depth : 16 - depth - 1;
        return outward.getAxis() == Direction.Axis.X
                ? Block.box(from, 0, 7, from + 1, height, 9)
                : Block.box(7, 0, from, 9, height, from + 1);
    }

    private static boolean covers(VoxelShape shape, VoxelShape box) {
        return !Shapes.joinIsNotEmpty(box, shape, BooleanOp.ONLY_FIRST);
    }
}