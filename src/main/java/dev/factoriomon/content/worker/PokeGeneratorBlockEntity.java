package dev.factoriomon.content.worker;

import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.WorkerMath.Job;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/** The Poké Generator (PLAN_110 18): Electric Pokémon charge it; it hands the energy to the machines and wires that touch it. */
public class PokeGeneratorBlockEntity extends WorkerBlockEntity {
    public static final int CAPACITY = 16_000;
    /** The charge changes every tick; it is saved and sent this often. */
    private static final int SYNC_TICKS = 10;

    /** Gives energy, takes none: otherwise two generators side by side would pass it back and forth. */
    private final IEnergyStorage output = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            int taken = Mth.clamp(toExtract, 0, stored);
            if (!simulate) {
                setStored(stored - taken);
            }
            return taken;
        }

        @Override
        public int getEnergyStored() {
            return stored;
        }

        @Override
        public int getMaxEnergyStored() {
            return CAPACITY;
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return false;
        }
    };
    private final List<BlockCapabilityCache<IEnergyStorage, Direction>> neighbours = new ArrayList<>();
    private int stored;
    /** Part of a unit of energy carried over to the next tick. */
    private double rest;
    /** The side that is served first; moves on every tick, so that every neighbour gets its turn. */
    private int firstSide;
    private boolean changed;
    private boolean delivered;
    /** An item on a Depot got energy since the last sync, so the clients see its charge. */
    private boolean charging;
    private int syncTimer;

    public PokeGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, Job.CHARGING);
    }

    public IEnergyStorage energyCapability(Direction side) {
        return output;
    }

    public void setStored(int energy) {
        int now = Mth.clamp(energy, 0, CAPACITY);
        changed |= now != stored;
        stored = now;
    }

    @Override
    public boolean isBusy() {
        return stored < CAPACITY;
    }

    @Override
    protected void work() {
        if (isBusy()) {
            rest += WorkerMath.energyPerTick(crew().power(), FmConfig.workers());
            int whole = (int) rest;
            rest -= whole;
            setStored(stored + whole);
        }
        push();
        if (++syncTimer >= SYNC_TICKS) {
            syncTimer = 0;
            if (delivered && crew().power() > 0) {
                crew().award(WorkerAdvancements.LIVE_WIRE);
            }
            delivered = false;
            if (charging) {
                charging = false;
                forEachCharged((depot, energy) -> depot.notifyUpdate());
            }
            if (changed) {
                changed = false;
                notifyUpdate();
            }
        }
    }

    private void push() {
        if (stored == 0 || !(level instanceof ServerLevel server)) {
            return;
        }
        if (neighbours.isEmpty()) {
            for (Direction side : Direction.values()) {
                neighbours.add(BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, server, worldPosition.relative(side), side.getOpposite()));
            }
        }
        firstSide = (firstSide + 1) % neighbours.size();
        for (int i = 0; i < neighbours.size() && stored > 0; i++) {
            IEnergyStorage target = neighbours.get((firstSide + i) % neighbours.size()).getCapability();
            if (target != null && target.canReceive()) {
                int given = target.receiveEnergy(stored, false);
                if (given > 0) {
                    setStored(stored - given);
                    delivered = true;
                }
            }
        }
        if (stored > 0) {
            forEachCharged(this::charge);
        }
    }

    /** 1.4.0: a radar, or another item that holds energy, on a Depot that touches the generator. */
    private void charge(DepotBlockEntity depot, IEnergyStorage item) {
        int given = item.receiveEnergy(stored, false);
        if (given <= 0) {
            return;
        }
        setStored(stored - given);
        delivered = true;
        charging = true;
        depot.setChanged();
        if (item.getEnergyStored() >= item.getMaxEnergyStored()) {
            depot.notifyUpdate();
            level.playSound(null, depot.getBlockPos(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 0.5f, 1.6f);
        }
    }

    /** Every Depot beside the generator whose single item takes energy; also right on the client. */
    private void forEachCharged(BiConsumer<DepotBlockEntity, IEnergyStorage> action) {
        for (Direction side : Direction.values()) {
            if (level.getBlockEntity(worldPosition.relative(side)) instanceof DepotBlockEntity depot) {
                ItemStack held = depot.getHeldItem();
                IEnergyStorage energy = held.getCount() == 1 ? held.getCapability(Capabilities.EnergyStorage.ITEM) : null;
                if (energy != null && energy.canReceive()) {
                    action.accept(depot, energy);
                }
            }
        }
    }

    @Override
    protected void effects(RandomSource random) {
        if (isWorking()) {
            if (random.nextInt(6) == 0) {
                particle(ParticleTypes.ELECTRIC_SPARK, random, 0.3, 0.02);
            }
            if (random.nextInt(160) == 0) {
                sound(SoundEvents.BEE_LOOP, random, 0.15f);
            }
        }
        if (stored > 0 && random.nextInt(4) == 0) {
            forEachCharged((depot, energy) -> {
                if (energy.getEnergyStored() < energy.getMaxEnergyStored()) {
                    BlockPos at = depot.getBlockPos();
                    level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.getX() + 0.25 + random.nextDouble() * 0.5, at.getY() + 0.95,
                            at.getZ() + 0.25 + random.nextDouble() * 0.5, 0, 0.03, 0);
                }
            });
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putInt("Energy", stored);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        stored = Mth.clamp(tag.getInt("Energy"), 0, CAPACITY);
        super.read(tag, registries, clientPacket);
    }

    @Override
    protected void addResult(List<Component> tooltip, boolean working) {
        WorkerCrew.lang("energy", stored, CAPACITY).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        if (working) {
            WorkerCrew.lang("energy_rate", String.format(Locale.ROOT, "%.1f", WorkerMath.energyPerTick(crew().power(), FmConfig.workers())))
                    .style(ChatFormatting.YELLOW).forGoggles(tooltip, 1);
        }
        forEachCharged((depot, energy) -> WorkerCrew.lang("charging", depot.getHeldItem().getHoverName(),
                (int) (100L * energy.getEnergyStored() / Math.max(1, energy.getMaxEnergyStored())))
                .style(ChatFormatting.AQUA).forGoggles(tooltip, 1));
    }
}
