package com.mothfet.onthefence.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class SwingGateBlock extends FenceGateBlock {

    // part 0: hinge, part 1: latch
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    // hinge side, as seen from player who placed it
    public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;
    // true when opened toward the back
    public static final BooleanProperty SWUNG_BACK = BooleanProperty.create("swung_back");

    @Nullable
    private final Block baseGate;
    @Nullable
    private final String metalName;
    private final SoundEvent openSound;
    private final SoundEvent closeSound;

    public SwingGateBlock(Block baseGate, Properties properties, SoundEvent openSound, SoundEvent closeSound) {
        this(baseGate, null, properties, openSound, closeSound);
    }

    public SwingGateBlock(String metalName, Properties properties, SoundEvent openSound, SoundEvent closeSound) {
        this(null, metalName, properties, openSound, closeSound);
    }

    private SwingGateBlock(@Nullable Block baseGate, @Nullable String metalName, Properties properties, SoundEvent openSound, SoundEvent closeSound) {
        super(properties, openSound, closeSound);
        this.baseGate = baseGate;
        this.metalName = metalName;
        this.openSound = openSound;
        this.closeSound = closeSound;
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false)
                .setValue(POWERED, false)
                .setValue(IN_WALL, false)
                .setValue(PART, 0)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(HINGE, DoorHingeSide.LEFT)
                .setValue(SWUNG_BACK, false));
    }

    @Nullable
    public Block getBaseGate() {return baseGate;}
    @Nullable
    public String getMetalName() {return metalName;}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, POWERED, IN_WALL, PART, HALF, HINGE, SWUNG_BACK);
    }

    @Override
    public MutableComponent getName() {
        return baseGate == null
                ? Component.translatable("block.onthefence." + metalName + "_swing_gate")
                : Component.translatable("block.onthefence." + baseGate.getName() + "_swing_gate");
    }

    // -- layout --
    // from hinge toward latch
    public static Direction along(BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(HINGE) == DoorHingeSide.RIGHT ? facing.getCounterClockWise() : facing.getClockWise();
    }
    // lower hinge block
    public static BlockPos origin(BlockState state, BlockPos pos) {
        BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        return lower.relative(along(state), -state.getValue(PART));
    }
    private static BlockPos partPos(BlockPos origin, Direction along, int part, DoubleBlockHalf half) {
        BlockPos pos = origin.relative(along, part);
        return half == DoubleBlockHalf.UPPER ? pos.above() : pos;
    }
    private boolean isPart(BlockState other, BlockState state, int part, DoubleBlockHalf half) {
        return other.is(this)
                && other.getValue(FACING) == state.getValue(FACING)
                && other.getValue(HINGE) == state.getValue(HINGE)
                && other.getValue(PART) == part
                && other.getValue(HALF) == half;
    }

    // -- placement --
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction facing = context.getHorizontalDirection();

        // hinge on side player aims at (like door)
        Direction right = facing.getClockWise();
        Vec3 hit = context.getClickLocation().subtract(Vec3.atCenterOf(pos));
        double aim = hit.x * right.getStepX() + hit.z * right.getStepZ();
        DoorHingeSide hinge = aim > 0 ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT;

        BlockState state = defaultBlockState().setValue(FACING, facing).setValue(HINGE, hinge);
        Direction along = along(state);

        boolean powered = false;
        for (int part = 0; part <= 1; part++) {
            for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
                BlockPos target = partPos(pos, along, part, half);
                if (target.getY() >= level.getMaxBuildHeight()
                    || !level.getWorldBorder().isWithinBounds(target)
                    || !level.getBlockState(target).canBeReplaced(context)) {
                    return null;
                }
                powered |= level.hasNeighborSignal(target);
            }
        }
        return state.setValue(POWERED, powered).setValue(OPEN, powered);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        Direction along = along(state);
        // lower row first
        level.setBlock(partPos(pos, along, 1, DoubleBlockHalf.LOWER), state.setValue(PART, 1), Block.UPDATE_ALL);
        level.setBlock(partPos(pos, along, 0, DoubleBlockHalf.UPPER), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        level.setBlock(partPos(pos, along, 1, DoubleBlockHalf.UPPER), state.setValue(PART, 1).setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    // -- breaking --
    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        int part = state.getValue(PART);
        DoubleBlockHalf half = state.getValue(HALF);
        Direction along = along(state);

        if (direction == (half == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN)) {
            DoubleBlockHalf other = half == DoubleBlockHalf.LOWER ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER;
            if (!isPart(neighbour, state, part, other)) return Blocks.AIR.defaultBlockState();
        } else if (part == 0 && direction == along) {
            if (!isPart(neighbour, state, 1, half)) return Blocks.AIR.defaultBlockState();
        } else if (part == 1 && direction == along.getOpposite()) {
            if (!isPart(neighbour, state, 0, half)) return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    // -- opening --
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos origin = origin(state, pos);
        boolean opening = !state.getValue(OPEN);
        boolean back = state.getValue(SWUNG_BACK);

        if (opening) {
            // swing away from player
            Direction facing = state.getValue(FACING);
            Vec3 offset = player.position().subtract(Vec3.atCenterOf(origin));
            back = offset.x * facing.getStepX() + offset.z * facing.getStepZ() > 0;

            if (!canSwing(level, origin, state, back)) {
                level.playSound(player, pos, state.getSoundType(level, pos, player).getHitSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        setAll(level, origin, state, opening, state.getValue(POWERED), back);
        level.playSound(player, pos, opening ? openSound : closeSound, SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        level.gameEvent(player, opening ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide) return;

        BlockPos origin = origin(state, pos);
        Direction along = along(state);
        boolean powered = false;
        for (int part = 0; part <= 1; part++) {
            for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
                powered |= level.hasNeighborSignal(partPos(origin, along, part, half));
            }
        }
        if (powered == state.getValue(POWERED)) return;

        boolean open = state.getValue(OPEN);
        boolean back = state.getValue(SWUNG_BACK);
        if (powered != open && (!powered || canSwing(level, origin, state, back))) {
            open = powered;
            level.playSound(null, pos, open ? openSound : closeSound, SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
            level.gameEvent(null, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        }
        setAll(level, origin, state, open, powered, back);
    }

    private void setAll(Level level, BlockPos origin, BlockState state, boolean open, boolean powered, boolean back) {
        Direction along = along(state);
        for (int part = 0; part <= 1; part++) {
            for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
                BlockPos target = partPos(origin, along, part, half);
                BlockState current = level.getBlockState(target);
                if (current.is(this)) {
                    level.setBlock(target, current.setValue(OPEN, open).setValue(POWERED, powered).setValue(SWUNG_BACK, back),
                            Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
                }
            }
        }
    }

    // move bitch. get out the way
    private static boolean canSwing(Level level, BlockPos origin, BlockState state, boolean back) {
        Direction facing = state.getValue(FACING);
        Direction out = back ? facing.getOpposite() : facing;
        Direction along = along(state);
        for (int part = 0; part <= 1; part++) {
            for (int distance = 1; distance <= 2; distance++) {
                BlockPos lower = origin.relative(along, part).relative(out, distance);
                if (blocksSwing(level, lower, false) || blocksSwing(level, lower.above(), true)) return false;
            }
        }
        return true;
    }

    private static boolean blocksSwing(Level level, BlockPos pos, boolean upper) {
        VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
        if (shape.isEmpty()) return false;
        return !upper || shape.min(Direction.Axis.Y) < 0.5;
    }

    // this gate is on FIIIRRREEEE
    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return baseGate == null ? 0 : baseGate.getFlammability(baseGate.defaultBlockState(), level, pos, direction);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return baseGate == null ? 0 : baseGate.getFireSpreadSpeed(baseGate.defaultBlockState(), level, pos, direction);
    }
}
