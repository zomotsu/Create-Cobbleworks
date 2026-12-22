package dev.factoriomon.content.worker;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Poké Hearth: Fire Pokémon of the Pasture touching it heat the block above. It carries the heat level property of the
 * Blaze Burner, which is all that Create's Basins and our Apothecary Vat look at; boilers are told in {@code FmBlocks}.
 */
public class PokeHearthBlock extends WorkerBlock<PokeHearthBlockEntity> {
    public PokeHearthBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(BlazeBurnerBlock.HEAT_LEVEL));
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
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        HeatLevel heat = state.getValue(BlazeBurnerBlock.HEAT_LEVEL);
        if (!heat.isAtLeast(HeatLevel.SMOULDERING) || random.nextInt(heat.isAtLeast(HeatLevel.KINDLED) ? 2 : 6) != 0) {
            return;
        }
        // In front of a random side window
        boolean alongX = random.nextBoolean();
        double out = random.nextBoolean() ? 1.02 : -0.02;
        double along = 0.25 + random.nextDouble() * 0.5;
        level.addParticle(heat == HeatLevel.SEETHING ? ParticleTypes.SOUL_FIRE_FLAME : heat == HeatLevel.KINDLED ? ParticleTypes.FLAME : ParticleTypes.SMOKE,
                pos.getX() + (alongX ? along : out), pos.getY() + 0.3 + random.nextDouble() * 0.3, pos.getZ() + (alongX ? out : along), 0, 0.01, 0);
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
