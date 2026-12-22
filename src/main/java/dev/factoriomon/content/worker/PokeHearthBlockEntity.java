package dev.factoriomon.content.worker;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.WorkerMath.Job;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The Poké Hearth (PLAN_110 14): Fire Pokémon keep the block at one of Create's heat levels. */
public class PokeHearthBlockEntity extends SmartBlockEntity implements WorkerCrew.Site, IHaveGoggleInformation {
    private final WorkerCrew crew = new WorkerCrew(this);

    public PokeHearthBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public WorkerCrew crew() {
        return crew;
    }

    @Override
    public Job job() {
        return Job.HEATING;
    }

    @Override
    public boolean touches(Direction side) {
        return true;
    }

    /** Nothing above to heat: the crew rests. */
    @Override
    public boolean isBusy() {
        return !level.getBlockState(worldPosition.above()).isAir();
    }

    public HeatLevel heat() {
        return switch (WorkerMath.heat(crew.power(), FmConfig.workers())) {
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
        notifyUpdate();
    }

    @Override
    public void tick() {
        super.tick();
        if (level != null && !level.isClientSide) {
            crew.tick();
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        crew.dropFeed();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        crew.write(tag, registries);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        crew.read(tag, registries);
        super.read(tag, registries, clientPacket);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        WorkerCrew.lang("hearth").forGoggles(tooltip);
        if (crew.addToTooltip(tooltip)) {
            WorkerMath.Settings settings = FmConfig.workers();
            WorkerMath.Heat heat = WorkerMath.heat(crew.power(), settings);
            WorkerCrew.lang("heat." + heat.name().toLowerCase(java.util.Locale.ROOT)).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
            if (heat != WorkerMath.Heat.SUPERHEATED) {
                WorkerCrew.lang("heat.next", crew.power(), heat == WorkerMath.Heat.PASSIVE ? settings.heatPower() : settings.superheatPower())
                        .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            }
        }
        return true;
    }
}
