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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class WideGateBlock extends FenceGateBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    private static final VoxelShape UPPER_X_AXIS = Block.box(6, 0, 0, 10, 8, 16);
    private static final VoxelShape UPPER_Z_AXIS = Block.box(0, 0, 6, 16, 8, 10);

    @Nullable
    private final Block baseGate;
    private final GateStyle style;
    private final int width;
    private final SoundEvent openSound;
    private final SoundEvent closeSound;

    public WideGateBlock(@Nullable Block baseGate, GateStyle style, Properties properties, SoundEvent openSound, SoundEvent closeSound) {
        super(properties, openSound, closeSound);
        this.baseGate = baseGate;
        this.style = style;
        this.width = style == GateStyle.SWING ? 2 : 3;
        this.openSound = openSound;
        this.closeSound = closeSound;
        registerDefaultState(defaultBlockState().setValue(PART, 0)
                .setValue(HINGE, DoorHingeSide.LEFT).setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Nullable
    public Block getBaseGate() {return baseGate;}
    public int getWidth() {return width;}
    public GateStyle getStyle() {return style;}


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PART, HINGE, HALF);
    }

    @Override
    public MutableComponent getName() {
        if (baseGate == null) return super.getName();
        return Component.translatable("block.onthefence." + style.getSerializedName() + "_gate", baseGate.getName());
    }

    // -- parts --

    private static Direction along(BlockState state) {
        return state.getValue(FACING).getClockWise();
    }

    // the lower block of part 0
    private static BlockPos origin(BlockState state, BlockPos pos) {
        BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        return lower.relative(along(state).getOpposite(), state.getValue(PART));
    }

    private boolean isPart(BlockState other, BlockState state, int part, DoubleBlockHalf half) {
        return other.is(this) && other.getValue(FACING) == state.getValue(FACING)
                && other.getValue(PART) == part && other.getValue(HALF) == half;
    }

    // -- placing --

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction facing = context.getHorizontalDirection();
        Direction along = facing.getClockWise();

        // swing: the hinge end goes on the half of the block the player aims at (like doors)
        // double: centred on the clicked block
        DoorHingeSide hinge = DoorHingeSide.LEFT;
        int clickedPart = 1;
        if (style == GateStyle.SWING) {
            Vec3 hit = context.getClickLocation();
            double aim = along.getStepX() * (hit.x - pos.getX() - 0.5) + along.getStepZ() * (hit.z - pos.getZ() - 0.5);
            hinge = aim > 0 ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT;
            clickedPart = hinge == DoorHingeSide.LEFT ? 0 : width - 1;
        }

        // every block of the gate, both rows, has to be free
        BlockPos origin = pos.relative(along.getOpposite(), clickedPart);
        if (origin.getY() + 1 >= level.getMaxBuildHeight()) return null;
        for (int part = 0; part < width; part++) {
            BlockPos lower = origin.relative(along, part);
            for (BlockPos partPos : new BlockPos[]{lower, lower.above()}) {
                if (partPos.equals(pos)) continue;
                if (!level.getBlockState(partPos).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(partPos)) {
                    return null;
                }
            }
        }
        return defaultBlockState().setValue(FACING, facing).setValue(HINGE, hinge).setValue(PART, clickedPart);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        BlockPos origin = origin(state, pos);
        Direction along = along(state);
        // lower row first, then the upper row
        for (int part = 0; part < width; part++) {
            if (part == state.getValue(PART)) continue;
            level.setBlock(origin.relative(along, part), state.setValue(PART, part), 3);
        }
        for (int part = 0; part < width; part++) {
            level.setBlock(origin.relative(along, part).above(),
                    state.setValue(PART, part).setValue(HALF, DoubleBlockHalf.UPPER), 3);
        }
    }

    // -- breaking --

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour,
                                  LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        Direction along = along(state);
        int part = state.getValue(PART);
        DoubleBlockHalf half = state.getValue(HALF);
        boolean intact = true;
        if (direction == along && part < width - 1) {
            intact = isPart(neighbour, state, part + 1, half);
        } else if (direction == along.getOpposite() && part > 0) {
            intact = isPart(neighbour, state, part - 1, half);
        } else if (direction == Direction.UP && half == DoubleBlockHalf.LOWER) {
            intact = isPart(neighbour, state, part, DoubleBlockHalf.UPPER);
        } else if (direction == Direction.DOWN && half == DoubleBlockHalf.UPPER) {
            intact = isPart(neighbour, state, part, DoubleBlockHalf.LOWER);
        }
        return intact ? state : Blocks.AIR.defaultBlockState();
    }

    // -- opening --

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos origin = origin(state, pos);
        boolean open = !state.getValue(OPEN);
        if (open && !canSwingOpen(level, state, origin)) {
            level.playSound(player, pos, state.getSoundType().getHitSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        setAll(level, state, origin, open, state.getValue(POWERED));
        playToggleSound(level, player, pos, open);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        if (level.isClientSide) return;
        BlockPos origin = origin(state, pos);
        Direction along = along(state);
        boolean powered = false;
        for (int part = 0; part < width && !powered; part++) {
            BlockPos lower = origin.relative(along, part);
            powered = level.hasNeighborSignal(lower) || level.hasNeighborSignal(lower.above());
        }
        if (powered == state.getValue(POWERED)) return;

        boolean open = state.getValue(OPEN);
        if (powered != open && (!powered || canSwingOpen(level, state, origin))) {
            open = powered;
            playToggleSound(level, null, pos, open);
        }
        setAll(level, state, origin, open, powered);
    }

    private void setAll(Level level, BlockState state, BlockPos origin, boolean open, boolean powered) {
        Direction along = along(state);
        for (int part = 0; part < width; part++) {
            for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
                BlockPos partPos = origin.relative(along, part);
                if (half == DoubleBlockHalf.UPPER) partPos = partPos.above();
                BlockState partState = level.getBlockState(partPos);
                if (isPart(partState, state, part, half)) {
                    level.setBlock(partPos, partState.setValue(OPEN, open).setValue(POWERED, powered), 10);
                }
            }
        }
    }
    private void playToggleSound(Level level, @Nullable Player player, BlockPos pos, boolean open) {
        level.playSound(player, pos, open ? openSound : closeSound, SoundSource.BLOCKS,
                1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
    }

    // -- obstacles --

    private boolean canSwingOpen(Level level, BlockState state, BlockPos origin) {
        for (BlockPos spot : swingSpace(state, origin)) {
            if (!level.getBlockState(spot).getCollisionShape(level, spot).isEmpty()) return false;
        }
        return true;
    }

    private List<BlockPos> swingSpace(BlockState state, BlockPos origin) {
        Direction facing = state.getValue(FACING);
        Direction along = facing.getClockWise();
        int[] hingeParts = style == GateStyle.SWING
                ? new int[]{state.getValue(HINGE) == DoorHingeSide.LEFT ? 0 : width - 1} // one panel from the hinge end
                : new int[]{0, width - 1}; // a leaf from each end post
        List<BlockPos> space = new ArrayList<>();
        for (int hingePart : hingeParts) {
            for (int out = 1; out <= 2; out++) { // both styles swing out up to 2 blocks
                space.add(origin.relative(along, hingePart).relative(facing, out));
            }
        }
        return space;
    }

    // -- flammability --
    // THIS GATE IS ON FIIIIRREEEEEE

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return baseGate == null ? 0 : baseGate.defaultBlockState().getFlammability(level, pos, direction);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return baseGate == null ? 0 : baseGate.defaultBlockState().getFireSpreadSpeed(level, pos, direction);
    }

    // -- shapes -- (lower half: vanilla gate shapes; upper half: the 8 px of post above the lower block)

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER) return super.getShape(state, level, pos, context);
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? UPPER_X_AXIS : UPPER_Z_AXIS;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // the lower half's collision already reaches 24 px
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER) return super.getCollisionShape(state, level, pos, context);
        return Shapes.empty();
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER) return super.getOcclusionShape(state, level, pos);
        return Shapes.empty();
    }
}
