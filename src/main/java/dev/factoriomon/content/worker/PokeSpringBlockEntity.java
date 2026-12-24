package dev.factoriomon.content.worker;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import dev.factoriomon.client.WorkerStream;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.WorkerMath.Job;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

import java.util.List;

/** The Poké Spring (PLAN_110 15): Water Pokémon fill its tank; it hands the water to a tank on top by itself. */
public class PokeSpringBlockEntity extends WorkerTankBlockEntity {
    private static final int PUSH_TICKS = 5;
    /** Part of a millibucket carried over to the next tick. */
    private double rest;
    private int pushTimer;

    public PokeSpringBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, Job.WATERING);
    }

    @Override
    public boolean isBusy() {
        return tank.getSpace() > 0;
    }

    @Override
    protected void work() {
        if (isBusy()) {
            rest += WorkerMath.waterPerTick(crew().power(), FmConfig.workers());
            int whole = (int) rest;
            if (whole > 0) {
                rest -= whole;
                tank.fill(new FluidStack(Fluids.WATER, whole), FluidAction.EXECUTE);
            }
        }
        if (++pushTimer >= PUSH_TICKS) {
            pushTimer = 0;
            if (!tank.isEmpty()) {
                IFluidHandler above = level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.above(), Direction.DOWN);
                if (above != null) {
                    FluidUtil.tryFluidTransfer(above, tank, CAPACITY, true);
                }
            }
        }
        super.work();
    }

    @Override
    protected boolean showsLeader() {
        return true;
    }

    @Override
    protected void stream(PokemonEntity leader) {
        WorkerStream.water(leader, worldPosition, crew().isFed());
    }

    @Override
    protected void effects(RandomSource random) {
        if (isWorking()) {
            if (random.nextInt(8) == 0) {
                particle(ParticleTypes.FALLING_WATER, random, 0.5, 0);
            }
            if (random.nextInt(100) == 0) {
                sound(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, random, 0.5f);
            }
        }
    }

    @Override
    protected void addResult(List<Component> tooltip, boolean working) {
        super.addResult(tooltip, working);
        if (working) {
            WorkerCrew.lang("water_rate", String.format(java.util.Locale.ROOT, "%.1f", WorkerMath.waterPerTick(crew().power(), FmConfig.workers())))
                    .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        }
    }
}
