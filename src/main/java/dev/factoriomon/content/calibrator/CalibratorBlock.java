package dev.factoriomon.content.calibrator;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.foundation.block.IBE;
import dev.factoriomon.registry.FmBlocks;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Ball Calibrator (DESIGN.md 3.1). The front faces {@link #HORIZONTAL_FACING}. The shaft enters from the back
 * ({@code bottom_shaft=false}, horizontal axis) or from below ({@code bottom_shaft=true}, vertical axis); placement
 * picks whichever has a shaft next to it, the wrench switches (side face: back ⇄ bottom, top face: turn).
 */
public class CalibratorBlock extends HorizontalKineticBlock implements IBE<CalibratorBlockEntity> {
    public static final BooleanProperty BOTTOM_SHAFT = BooleanProperty.create("bottom_shaft");
    /** Frame with an opening on top for the input; the collision box is a full block so items land on it. */
    private static final VoxelShape SHAPE = Shapes.block();

    public CalibratorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BOTTOM_SHAFT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(BOTTOM_SHAFT));
    }

    // Shaft

    public static Direction shaftSide(BlockState state) {
        return state.getValue(BOTTOM_SHAFT) ? Direction.DOWN : state.getValue(HORIZONTAL_FACING).getOpposite();
    }

    /** Axis of the gimbal ring: perpendicular to the shaft. */
    public static Axis ringAxis(BlockState state) {
        return state.getValue(BOTTOM_SHAFT) ? state.getValue(HORIZONTAL_FACING).getAxis() : Axis.Y;
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return shaftSide(state).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == shaftSide(state);
    }

    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        return oldState.getBlock() == newState.getBlock() && shaftSide(oldState) == shaftSide(newState);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction toPlayer = context.getHorizontalDirection().getOpposite();
        Direction side = getPreferredHorizontalFacing(context);
        if (side != null) {
            // A shaft next to us: put the back against it.
            return defaultBlockState().setValue(HORIZONTAL_FACING, side.getOpposite()).setValue(BOTTOM_SHAFT, false);
        }
        BlockState below = level.getBlockState(pos.below());
        boolean shaftBelow = below.getBlock() instanceof IRotate rotate && rotate.hasShaftTowards(level, pos.below(), below, Direction.UP);
        return defaultBlockState().setValue(HORIZONTAL_FACING, toPlayer).setValue(BOTTOM_SHAFT, shaftBelow);
    }

    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction face) {
        if (face.getAxis() == Axis.Y) {
            return state.setValue(HORIZONTAL_FACING, state.getValue(HORIZONTAL_FACING).getClockWise());
        }
        return state.cycle(BOTTOM_SHAFT);
    }

    /** 1.1.0: whoever places it gets the advancements of its balls. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        withBlockEntityDo(level, pos, be -> be.usedBy(placer));
    }

    // Interaction

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        CalibratorBlockEntity be = getBlockEntity(level, pos);
        if (be == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return be.use(player, hand, stack);
    }

    /** Items thrown on top go into the input, as on Create's Millstone. */
    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityAfterFallOn(level, entity);
        if (entity.level().isClientSide || !(entity instanceof ItemEntity item) || !entity.isAlive()) {
            return;
        }
        CalibratorBlockEntity be = null;
        for (BlockPos p : Iterate.hereAndBelow(entity.blockPosition())) {
            if (be == null) {
                be = getBlockEntity(level, p);
            }
        }
        if (be == null) {
            return;
        }
        ItemStack rest = be.insertInput(item.getItem(), false);
        if (rest.isEmpty()) {
            item.discard();
        } else if (rest.getCount() < item.getItem().getCount()) {
            item.setItem(rest);
        }
    }

    // Misc

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Comparator: fill level of the output buffer. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        CalibratorBlockEntity be = getBlockEntity(level, pos);
        return be == null ? 0 : be.comparatorSignal();
    }

    @Override
    public Class<CalibratorBlockEntity> getBlockEntityClass() {
        return CalibratorBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CalibratorBlockEntity> getBlockEntityType() {
        return FmBlocks.CALIBRATOR_BE.get();
    }
}
