package dev.factoriomon.content.worker;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Poké Dynamo (PLAN_110): Pokémon of the Pasture touching it turn the shaft at {@link #HORIZONTAL_FACING}. */
public class PokeDynamoBlock extends HorizontalKineticBlock implements IBE<PokeDynamoBlockEntity> {
    public PokeDynamoBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction shaft = getPreferredHorizontalFacing(context);
        return defaultBlockState().setValue(HORIZONTAL_FACING,
                shaft != null ? shaft : context.getHorizontalDirection().getOpposite());
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(HORIZONTAL_FACING);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        if (!level.isClientSide) {
            withBlockEntityDo(level, pos, be -> be.crew().recheckSoon());
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        PokeDynamoBlockEntity be = getBlockEntity(level, pos);
        return be == null ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : be.crew().use(stack, player, hand);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        withBlockEntityDo(level, pos, be -> be.crew().placedBy(placer));
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Comparator: how full the feed store is. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        PokeDynamoBlockEntity be = getBlockEntity(level, pos);
        return be == null ? 0 : be.crew().comparatorSignal();
    }

    @Override
    public Class<PokeDynamoBlockEntity> getBlockEntityClass() {
        return PokeDynamoBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PokeDynamoBlockEntity> getBlockEntityType() {
        return FmBlocks.POKE_DYNAMO_BE.get();
    }
}
