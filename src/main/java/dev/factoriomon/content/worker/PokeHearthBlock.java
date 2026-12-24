package dev.factoriomon.content.worker;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.content.schematics.requirement.ItemRequirement.ItemUseType;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Poké Hearth: Fire Pokémon of the Pasture touching it heat the block above. It carries the heat level property of the
 * Blaze Burner, which is all that Create's Basins and our Apothecary Vat look at; boilers ask {@link #boilerHeat}. A Blaze
 * Burner set into it ({@link #BURNER}, 1.3.0) is what it needs to superheat and to bring a boiler to full heat.
 */
public class PokeHearthBlock extends WorkerBlock<PokeHearthBlockEntity> implements SpecialBlockItemRequirement {
    public static final BooleanProperty BURNER = BooleanProperty.create("burner");

    public PokeHearthBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.NONE).setValue(BURNER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(BlazeBurnerBlock.HEAT_LEVEL, BURNER));
    }

    /** Without its full heat it warms a boiler only passively, however strong the crew is. */
    public static float boilerHeat(Level level, BlockPos pos, BlockState state) {
        float heat = BoilerHeater.BLAZE_BURNER.getHeat(level, pos, state);
        boolean full = level.getBlockEntity(pos) instanceof PokeHearthBlockEntity hearth ? hearth.hasFullHeat() : state.getValue(BURNER);
        return full ? heat : Math.min(heat, BoilerHeater.PASSIVE_HEAT);
    }

    /** A schematic asks for the Blaze Burner too. */
    @Override
    public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity be) {
        ItemStack hearth = new ItemStack(this);
        return new ItemRequirement(ItemUseType.CONSUME, state.getValue(BURNER) ? List.of(hearth, AllBlocks.BLAZE_BURNER.asStack()) : List.of(hearth));
    }

    public static int light(BlockState state) {
        return switch (state.getValue(BlazeBurnerBlock.HEAT_LEVEL)) {
            case NONE -> 0;
            case SMOULDERING -> 7;
            default -> 15;
        };
    }

    /** As the Blaze Burner: a Basin above looks for its recipe again when the heat changes. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (!level.isClientSide && level.getBlockEntity(pos.above()) instanceof BasinBlockEntity basin) {
            basin.notifyChangeOfContents();
        }
    }

    @Override
    public Class<PokeHearthBlockEntity> getBlockEntityClass() {
        return PokeHearthBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PokeHearthBlockEntity> getBlockEntityType() {
        return FmBlocks.POKE_HEARTH_BE.get();
    }
}
