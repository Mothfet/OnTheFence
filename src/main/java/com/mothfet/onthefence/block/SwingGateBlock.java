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
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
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
                : Component.translatable("block.onthefence.swing_gate", baseGate.getName());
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

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            BlockPos origin = origin(state, pos);
            BlockState originState = level.getBlockState(origin);
            if (!origin.equals(pos) && originState.is(this)) {
                if (!player.isCreative() && player.hasCorrectToolForDrops(originState)) {
                    dropResources(originState, level, origin, null, player, player.getMainHandItem());
                }
                level.setBlock(origin, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, origin, Block.getId(originState));
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    // -- opening --
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos origin = origin(state, pos);
        boolean opening = !state.getValue(OPEN);

        BlockPos blocker = swing(level, origin, state, player, opening);
        if (blocker != null) {
            level.playSound(player, pos, state.getSoundType(level, pos, player).getHitSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.onthefence.gate_blocked",
                        level.getBlockState(blocker).getBlock().getName()), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // a gate meeting this one in the middle swings with it, unless sneaking
        if (!player.isShiftKeyDown()) {
            BlockPos partnerOrigin = partner(level, origin, state);
            if (partnerOrigin != null) {
                BlockState partnerState = level.getBlockState(partnerOrigin);
                if (partnerState.getValue(OPEN) != opening) {
                    ((SwingGateBlock) partnerState.getBlock()).swing(level, partnerOrigin, partnerState, player, opening);
                }
            }
        }

        level.playSound(player, pos, opening ? openSound : closeSound, SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        level.gameEvent(player, opening ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    private BlockPos swing(Level level, BlockPos origin, BlockState state, Player player, boolean opening) {
        boolean back = state.getValue(SWUNG_BACK);
        if (opening) {
            Direction facing = state.getValue(FACING);
            Vec3 offset = player.position().subtract(Vec3.atCenterOf(origin));
            back = offset.x * facing.getStepX() + offset.z * facing.getStepZ() > 0;
            BlockPos blocker = blockedAt(level, origin, state, back);
            if (blocker != null) return blocker;
        }
        setAll(level, origin, state, opening, state.getValue(POWERED), back);
        return null;
    }

    @Nullable
    private static BlockPos partner(Level level, BlockPos origin, BlockState state) {
        Direction along = along(state);
        BlockPos besideLatch = origin.relative(along, 2);
        BlockState neighbour = level.getBlockState(besideLatch);
        if (!(neighbour.getBlock() instanceof SwingGateBlock)) return null;
        if (neighbour.getValue(HALF) != DoubleBlockHalf.LOWER || neighbour.getValue(PART) != 1) return null;
        if (along(neighbour) != along.getOpposite()) return null;
        return origin(neighbour, besideLatch);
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
        if (powered != open && (!powered || blockedAt(level, origin, state, back) == null)) {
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
    @Nullable
    private static BlockPos blockedAt(Level level, BlockPos origin, BlockState state, boolean back) {
        Direction facing = state.getValue(FACING);
        Direction out = back ? facing.getOpposite() : facing;
        Direction along = along(state);
        SwingGateLayout layout = SwingGateLayout.at(level, along, origin);

        int firstColumn = Math.floorDiv((int) Math.floor(layout.leafStart()), 16);
        int lastColumn = Math.floorDiv((int) Math.ceil(layout.leafEnd()) - 1, 16);
        // open, the leaf reaches leafLength - 9 px past the gate's own block
        int rows = Math.max(1, (int) Math.ceil((layout.leafLength() - 9) / 16.0));

        for (int column = firstColumn; column <= lastColumn; column++) {
            for (int row = 1; row <= rows; row++) {
                BlockPos lower = origin.relative(along, column).relative(out, row);
                if (blocksSwing(level, lower, false)) return lower;
                if (blocksSwing(level, lower.above(), true)) return lower.above();
            }
        }
        return null;
    }

    // prevent carpet/low snow from blocking gate
    private static final VoxelShape LOWER_SWING = Block.box(0, 4, 0, 16, 16, 16);
    private static final VoxelShape UPPER_SWING = Block.box(0, 0, 0, 16, 8, 16);

    private static boolean blocksSwing(Level level, BlockPos pos, boolean upper) {
        VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
        return Shapes.joinIsNotEmpty(shape, upper ? UPPER_SWING : LOWER_SWING, BooleanOp.AND);
    }

    // -- shapes --
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return gateShape(state, level, pos, 24);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return outlineShape(state, level, pos);
    }
    private static VoxelShape outlineShape(BlockState state, BlockGetter level, BlockPos pos) {
        SwingGateLayout layout = SwingGateLayout.of(level, state, pos);
        double start = layout.leafStart();
        double length = layout.leafLength();

        VoxelShape shape = Shapes.empty();
        if (layout.hingePost()) shape = Shapes.or(shape, toBlock(state, 0, 4, 6, 10, 0, 24, false));
        if (layout.latchPost()) shape = Shapes.or(shape, toBlock(state, 28, 32, 6, 10, 0, 24, false));

        if (!state.getValue(OPEN)) {
            shape = Shapes.or(shape, toBlock(state, start, layout.leafEnd(), 7, 9, 4, 17, false));
        } else if (state.getValue(SWUNG_BACK)) {
            shape = Shapes.or(shape, toBlock(state, start, start + 2, 9 - length, 9, 4, 17, false));
        } else {
            shape = Shapes.or(shape, toBlock(state, start, start + 2, 7, 7 + length, 4, 17, false));
        }
        return shape;
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    private static VoxelShape gateShape(BlockState state, BlockGetter level, BlockPos pos, double leafTop) {
        SwingGateLayout layout = SwingGateLayout.of(level, state, pos);
        double start = layout.leafStart();
        double length = layout.leafLength();

        VoxelShape shape = Shapes.empty();
        if (layout.hingePost()) shape = Shapes.or(shape, toBlock(state, 0, 4, 6, 10, 0, 24));
        if (layout.latchPost()) shape = Shapes.or(shape, toBlock(state, 28, 32, 6, 10, 0, 24));

        if (!state.getValue(OPEN)) {
            shape = Shapes.or(shape, toBlock(state, start, layout.leafEnd(), 6, 10, 0, leafTop));
        } else if (state.getValue(SWUNG_BACK)) {
            shape = Shapes.or(shape, toBlock(state, start, start + 4, 10 - length, 10, 0, leafTop));
        } else {
            shape = Shapes.or(shape, toBlock(state, start, start + 4, 6, 6 + length, 0, leafTop));
        }
        return shape;
    }

    private static VoxelShape toBlock(BlockState state, double u0, double u1, double f0, double f1, double y0, double y1) {
        return toBlock(state, u0, u1, f0, f1, y0, y1, true);
    }

    private static VoxelShape toBlock(BlockState state, double u0, double u1, double f0, double f1, double y0, double y1, boolean share) {
        int part = state.getValue(PART);
        boolean upper = state.getValue(HALF) == DoubleBlockHalf.UPPER;
        double bottom = upper ? 16 : 0;

        if (share) {
            u0 = Math.max(u0, part == 0 ? -16 : 16);
            u1 = Math.min(u1, part == 0 ? 16 : 48);
            y0 = Math.max(y0, bottom);
            y1 = Math.min(y1, bottom + 16);
            if (u0 >= u1 || y0 >= y1) return Shapes.empty();
        }

        u0 -= part * 16;
        u1 -= part * 16;
        y0 -= bottom;
        y1 -= bottom;

        Direction along = along(state);
        Direction facing = state.getValue(FACING);
        boolean alongPositive = along.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        boolean facingPositive = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        double a0 = alongPositive ? u0 : 16 - u1;
        double a1 = alongPositive ? u1 : 16 - u0;
        double c0 = facingPositive ? f0 : 16 - f1;
        double c1 = facingPositive ? f1 : 16 - f0;

        return along.getAxis() == Direction.Axis.X
                ? Block.box(a0, y0, c0, a1, y1, c1)
                : Block.box(c0, y0, a0, c1, y1, a1);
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
