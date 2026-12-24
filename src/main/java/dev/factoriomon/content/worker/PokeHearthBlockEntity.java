package dev.factoriomon.content.worker;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import dev.factoriomon.client.WorkerStream;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.WorkerMath.Job;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The Poké Hearth (PLAN_110 14): Fire Pokémon keep the block at one of Create's heat levels. */
public class PokeHearthBlockEntity extends WorkerBlockEntity {
    /** A crew that superheats eats that many times faster. */
    public static final int SUPERHEAT_APPETITE = 2;

    /** Placed before 1.3.0: it keeps the full heat it always had, without a Blaze Burner. */
    private boolean old;
    /** The last answer of {@link #hasFullHeat}: the setting can change on the fly. */
    private boolean full;

    public PokeHearthBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, Job.HEATING);
    }

    /** Nothing above to heat: the crew rests. */
    @Override
    public boolean isBusy() {
        return !level.getBlockState(worldPosition.above()).isAir();
    }

    public boolean hasBurner() {
        return getBlockState().getValue(PokeHearthBlock.BURNER);
    }

    /** Whether it can superheat and bring a boiler to full heat. */
    public boolean hasFullHeat() {
        return hasBurner() || isExempt();
    }

    private boolean isExempt() {
        return old || !FmConfig.workers().hearthNeedsBurner();
    }

    /** Asked as if the crew were fed: otherwise the last crumbs would make it flicker between two heats. */
    @Override
    public int appetite() {
        WorkerMath.Settings settings = FmConfig.workers();
        return hasBurner() && !isExempt() && WorkerMath.heat(WorkerMath.total(crew().workers(), Job.HEATING, true, settings), settings) == WorkerMath.Heat.SUPERHEATED
                ? SUPERHEAT_APPETITE : 1;
    }

    /** A Blaze Burner with its blaze goes in for good; breaking the hearth gives it back. */
    @Override
    public ItemInteractionResult use(ItemStack stack, Player player, InteractionHand hand) {
        if (!AllBlocks.BLAZE_BURNER.isIn(stack) || hasFullHeat()) {
            return super.use(stack, player, hand);
        }
        if (!level.isClientSide) {
            stack.consume(1, player);
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(PokeHearthBlock.BURNER, true));
            level.playSound(null, worldPosition, SoundEvents.BLAZE_AMBIENT, SoundSource.BLOCKS, 0.5f, 1.2f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void work() {
        if (full != hasFullHeat()) {
            full = !full;
            onCrewChanged();
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock()); // a boiler does not see it in the block state
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        if (hasBurner()) {
            Block.popResource(level, worldPosition, AllBlocks.BLAZE_BURNER.asStack());
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("OldHeat", old);
    }

    /** Every save has a crew, even an empty one; what a schematic leaves of a hearth has none, and is a new hearth. */
    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        old = tag.contains("OldHeat") ? tag.getBoolean("OldHeat") : tag.contains("Workers");
    }

    public HeatLevel heat() {
        return switch (WorkerMath.heat(crew().power(), hasFullHeat(), FmConfig.workers())) {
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
        if (heat() == HeatLevel.SEETHING) {
            crew().award(WorkerAdvancements.HOT_SHIFT);
        }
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
        if (hasBurner()) {
            WorkerCrew.lang("burner").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        }
        if (!working) {
            return;
        }
        WorkerMath.Settings settings = FmConfig.workers();
        WorkerMath.Heat heat = WorkerMath.heat(crew().power(), hasFullHeat(), settings);
        WorkerCrew.lang("heat." + heat.name().toLowerCase(java.util.Locale.ROOT)).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        if (heat == WorkerMath.Heat.SUPERHEATED) {
            if (appetite() > 1) {
                WorkerCrew.lang("superheat_appetite", appetite()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            }
        } else if (heat == WorkerMath.Heat.HEATED && !hasFullHeat()) {
            WorkerCrew.lang("needs_burner").style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            WorkerCrew.lang("needs_burner.boiler").style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        } else {
            WorkerCrew.lang("heat.next", crew().power(), heat == WorkerMath.Heat.PASSIVE ? settings.heatPower() : settings.superheatPower())
                    .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        }
    }
}
