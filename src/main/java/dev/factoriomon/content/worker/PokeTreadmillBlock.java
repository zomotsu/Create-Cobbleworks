package dev.factoriomon.content.worker;

import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Poké Treadmill (PLAN_120 5): one Pokémon of the Pasture behind it runs towards {@link #HORIZONTAL_FACING}. The rear half
 * touches the Pasture, has the shaft across and the block entity; the front half only passes everything on to it.
 */
public class PokeTreadmillBlock extends HorizontalKineticBlock implements IBE<PokeTreadmillBlockEntity>, IProxyHoveringInformation {
    public static final BooleanProperty FRONT = BooleanProperty.create("front");
    /** Height of the belt, in blocks. */
    public static final double BELT = 13 / 16.0;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

    public PokeTreadmillBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FRONT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FRONT));
    }

    // The two halves

    /** The way from this half to the other one. */
    public static Direction toOtherHalf(BlockState state) {
        Direction facing = state.getValue(HORIZONTAL_FACING);
        return state.getValue(FRONT) ? facing.getOpposite() : facing;
    }

    public static BlockPos rear(BlockPos pos, BlockState state) {
        return state.getValue(FRONT) ? pos.relative(toOtherHalf(state)) : pos;
    }

    /** The block entity behind either half. */
    @Nullable
    public static PokeTreadmillBlockEntity treadmill(BlockGetter level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(rear(pos, state)) instanceof PokeTreadmillBlockEntity be ? be : null;
    }

    private static boolean isOtherHalf(BlockState state, BlockState other) {
        return other.is(state.getBlock()) && other.getValue(HORIZONTAL_FACING) == state.getValue(HORIZONTAL_FACING)
                && other.getValue(FRONT) != state.getValue(FRONT);
    }

    /** Away from a Pasture beside it, otherwise the way the player looks. Null when the front half has no room. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction look = context.getHorizontalDirection();
        for (Direction facing : new Direction[]{look, look.getClockWise(), look.getCounterClockWise(), look.getOpposite()}) {
            if (level.getBlockEntity(pos.relative(facing.getOpposite())) instanceof PokemonPastureBlockEntity && hasRoom(context, pos.relative(facing))) {
                return defaultBlockState().setValue(HORIZONTAL_FACING, facing);
            }
        }
        return hasRoom(context, pos.relative(look)) ? defaultBlockState().setValue(HORIZONTAL_FACING, look) : null;
    }

    private static boolean hasRoom(BlockPlaceContext context, BlockPos front) {
        Level level = context.getLevel();
        return level.getBlockState(front).canBeReplaced(context) && level.getWorldBorder().isWithinBounds(front);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            level.setBlock(pos.relative(toOtherHalf(state)), state.setValue(FRONT, true), Block.UPDATE_ALL);
            withBlockEntityDo(level, pos, be -> be.crew().placedBy(placer));
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (side == toOtherHalf(state) && !isOtherHalf(state, neighbour)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    /** Only the rear half drops the item, so in creative mode it goes quietly, like the foot of a bed. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(FRONT)) {
            BlockPos rear = rear(pos, state);
            if (isOtherHalf(state, level.getBlockState(rear))) {
                level.setBlock(rear, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** One half cannot turn on its own. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return InteractionResult.PASS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        return rear(pos, state);
    }

    // Kinetics

    @Override
    public Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getClockWise().getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return !state.getValue(FRONT) && face.getAxis() == getRotationAxis(state);
    }

    // The crew

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        PokeTreadmillBlockEntity be = level.isClientSide ? null : treadmill(level, pos, state);
        if (be != null) {
            be.crew().recheckSoon();
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        PokeTreadmillBlockEntity be = treadmill(level, pos, state);
        return be == null ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : be.crew().use(stack, player, hand);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Comparator at either half: how full the feed store is. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        PokeTreadmillBlockEntity be = treadmill(level, pos, state);
        return be == null ? 0 : be.crew().comparatorSignal();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(FRONT) ? null : IBE.super.newBlockEntity(pos, state);
    }

    @Override
    public Class<PokeTreadmillBlockEntity> getBlockEntityClass() {
        return PokeTreadmillBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PokeTreadmillBlockEntity> getBlockEntityType() {
        return FmBlocks.POKE_TREADMILL_BE.get();
    }
}
