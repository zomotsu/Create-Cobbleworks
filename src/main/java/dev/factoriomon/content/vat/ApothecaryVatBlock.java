package dev.factoriomon.content.vat;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Apothecary Vat (0.7.0, DESIGN.md 22): a kinetic block driven from the top, like Create's Mixer, with a water tank,
 * nine input slots, four output slots and an energy buffer. Funnels, chutes and belts feed it from the sides.
 */
public class ApothecaryVatBlock extends KineticBlock implements IBE<ApothecaryVatBlockEntity> {
    public ApothecaryVatBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.UP;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        ApothecaryVatBlockEntity be = getBlockEntity(level, pos);
        return be == null ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : be.use(player, hand, stack);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        ApothecaryVatBlockEntity be = getBlockEntity(level, pos);
        return be == null ? 0 : be.comparatorSignal();
    }

    @Override
    public Class<ApothecaryVatBlockEntity> getBlockEntityClass() {
        return ApothecaryVatBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ApothecaryVatBlockEntity> getBlockEntityType() {
        return FmBlocks.APOTHECARY_VAT_BE.get();
    }
}
