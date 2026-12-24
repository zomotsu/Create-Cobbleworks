package dev.factoriomon.content.worker;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import dev.factoriomon.client.WorkerStream;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.WorkerMath.Job;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The Poké Hearth (PLAN_110 14): Fire Pokémon keep the block at one of Create's heat levels. */
public class PokeHearthBlockEntity extends WorkerBlockEntity {
    public PokeHearthBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, Job.HEATING);
    }

    /** Nothing above to heat: the crew rests. */
    @Override
    public boolean isBusy() {
        return !level.getBlockState(worldPosition.above()).isAir();
    }

    public HeatLevel heat() {
        return switch (WorkerMath.heat(crew().power(), FmConfig.workers())) {
            case NONE -> HeatLevel.NONE;
            case PASSIVE -> HeatLevel.SMOULDERING;
            case HEATED -> HeatLevel.KINDLED;
            case SUPERHEATED -> HeatLevel.SEETHING;
        };
    }

    @Override
    public void onCrewChanged() {
        HeatLevel heat = heat();
        if (getBlockState().getValue(BlazeBurnerBlock.HEAT_LEVEL) != heat) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, heat));
        }
        super.onCrewChanged();
    }

    @Override
    protected boolean showsLeader() {
        return true;
    }

    @Override
    protected void stream(PokemonEntity leader) {
        WorkerStream.fire(leader, worldPosition, getBlockState().getValue(BlazeBurnerBlock.HEAT_LEVEL));
    }

    @Override
    protected void effects(RandomSource random) {
        HeatLevel heat = getBlockState().getValue(BlazeBurnerBlock.HEAT_LEVEL);
        if (!heat.isAtLeast(HeatLevel.SMOULDERING)) {
            return;
        }
        boolean burning = heat.isAtLeast(HeatLevel.KINDLED);
        if (random.nextInt(burning ? 8 : 20) == 0) {
            particle(heat == HeatLevel.SEETHING ? ParticleTypes.SOUL_FIRE_FLAME : burning ? ParticleTypes.FLAME : ParticleTypes.SMOKE, random, 0.3, 0.01);
        }
        if (burning && random.nextInt(60) == 0) {
            particle(ParticleTypes.LAVA, random, 0.3, 0);
        }
        if (burning && random.nextInt(80) == 0) {
            sound(SoundEvents.CAMPFIRE_CRACKLE, random, 0.6f);
        }
    }

    /** An engine runs on this heat while a spring works at the same Pasture. */
    @Override
    public void checkAdvancements() {
        if (crew().power() > 0 && level.getBlockEntity(worldPosition.above()) instanceof FluidTankBlockEntity tank && tank.getControllerBE() != null) {
            BoilerData boiler = tank.getControllerBE().boiler;
            if (boiler.attachedEngines > 0 && boiler.getMaxHeatLevelForWaterSupply() > 0 && (boiler.activeHeat > 0 || boiler.passiveHeat)
                    && crew().worksBeside(Job.WATERING)) {
                crew().award(WorkerAdvancements.FULL_STEAM);
            }
        }
    }

    @Override
    protected void addResult(List<Component> tooltip, boolean working) {
        if (!working) {
            return;
        }
        WorkerMath.Settings settings = FmConfig.workers();
        WorkerMath.Heat heat = WorkerMath.heat(crew().power(), settings);
        WorkerCrew.lang("heat." + heat.name().toLowerCase(java.util.Locale.ROOT)).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        if (heat != WorkerMath.Heat.SUPERHEATED) {
            WorkerCrew.lang("heat.next", crew().power(), heat == WorkerMath.Heat.PASSIVE ? settings.heatPower() : settings.superheatPower())
                    .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        }
    }
}
