package dev.factoriomon.automation;

import dev.factoriomon.registry.FmComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** External systems can charge the stack. Only radar actions spend its charge. */
public record RadarEnergyStorage(ItemStack stack) implements IEnergyStorage {
    public static final int CAPACITY = 1_000_000;
    public static final int MAP_TICK = 20;
    public static final int BEAM = 25_000;
    /** One look at who can appear around the player. */
    public static final int SPAWNS = CAPACITY / 2;

    public int getEnergyStored() {
        return Math.clamp(stack.getOrDefault(FmComponents.RADAR_FE.get(), 0), 0, CAPACITY);
    }

    public int receiveEnergy(int amount, boolean simulate) {
        int stored = getEnergyStored();
        int accepted = Math.clamp(amount, 0, Math.min(10_000, CAPACITY - stored));
        if (!simulate && accepted > 0) stack.set(FmComponents.RADAR_FE.get(), stored + accepted);
        return accepted;
    }

    /** One use on a source: two full transfers, enough to empty a full Poké Generator. */
    public int chargeFrom(IEnergyStorage source) {
        int total = 0;
        for (int i = 0; i < 2; i++) {
            int taken = source.extractEnergy(receiveEnergy(CAPACITY, true), false);
            if (taken <= 0) break;
            total += receiveEnergy(taken, false);
        }
        return total;
    }

    public boolean spend(int cost) {
        int stored = getEnergyStored();
        if (cost <= 0 || stored < cost) return false;
        stack.set(FmComponents.RADAR_FE.get(), stored - cost);
        return true;
    }

    public int getMaxEnergyStored() { return CAPACITY; }
    public int extractEnergy(int amount, boolean simulate) { return 0; }
    public boolean canExtract() { return false; }
    public boolean canReceive() { return true; }
}
