package dev.factoriomon.content.worker;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.WorkerMath.Job;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
