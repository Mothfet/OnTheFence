package com.mothfet.onthefence.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

// gate size based on surrounding block(s)
public record SwingGateLayout(int hingeReach, int latchReach) {
    public static final int OWN_POST = -4;

    public static SwingGateLayout of(BlockGetter level, BlockState state, BlockPos pos) {
        return at(level, SwingGateBlock.along(state), SwingGateBlock.origin(state, pos));
    }

    public static SwingGateLayout at(BlockGetter level, Direction along, BlockPos origin) {
        return new SwingGateLayout(
                reach(level, origin.relative(along.getOpposite()), along.getOpposite(), false),
                reach(level, origin.relative(along, 2), along, true));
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

    private static int reach(BlockGetter level, BlockPos lowerPos, Direction outward, boolean latch) {
        BlockPos upperPos = lowerPos.above();
        BlockState lower = level.getBlockState(lowerPos);
        BlockState upper = level.getBlockState(upperPos);

        // another swing gate: only read its state; asking for its shape would ask this one back, forever (ask me how I found that out..)
        if (lower.getBlock() instanceof SwingGateBlock || upper.getBlock() instanceof SwingGateBlock) {
            return latch && meetsGate(lower, outward) ? 0 : OWN_POST;
        }

        if (lower.getCollisionShape(level, lowerPos).isEmpty() || upper.getCollisionShape(level, upperPos).isEmpty()) return OWN_POST;

        boolean solid = covers(lower.getOcclusionShape(level, lowerPos), edgeSlice(outward, 16))
                && covers(upper.getOcclusionShape(level, upperPos), edgeSlice(outward, 8));
        return solid ? 0 : OWN_POST;
    }

    private static VoxelShape edgeSlice(Direction outward, double height) {
        double from = outward.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0 : 15;
        return outward.getAxis() == Direction.Axis.X
                ? Block.box(from, 0, 7, from + 1, height, 9)
                : Block.box(7, 0, from, 9, height, from + 1);
    }

    private static boolean covers(VoxelShape shape, VoxelShape box) {
        return !Shapes.joinIsNotEmpty(box, shape, BooleanOp.ONLY_FIRST);
    }

    private static boolean meetsGate(BlockState neighbour, Direction outward) {
        if (!(neighbour.getBlock() instanceof SwingGateBlock)) return false;
        if (neighbour.getValue(SwingGateBlock.HALF) != DoubleBlockHalf.LOWER) return false;
        Direction along = SwingGateBlock.along(neighbour);
        return neighbour.getValue(SwingGateBlock.PART) == 0 ? along == outward : along == outward.getOpposite();
    }
}