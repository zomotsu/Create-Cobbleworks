package dev.factoriomon.automation;

import dev.factoriomon.registry.FmAttachments;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.function.IntSupplier;

/**
 * Forge Energy intake onto the {@link FeBuffer} attachment of a block entity (0.9.0, PLAN_090 2.3): receive only. A stateless
 * view, so a new one can be handed out for every capability query. The ESL adapter of Create: New Age asks with
 * {@code simulate = true} first and commits with {@code false}, so energy goes into the buffer and nothing else happens here.
 */
public final class BufferedEnergyStorage implements IEnergyStorage {
    private final BlockEntity owner;
    private final IntSupplier capacity;
    private final IntSupplier maxReceive;

    public BufferedEnergyStorage(BlockEntity owner, IntSupplier capacity, IntSupplier maxReceive) {
        this.owner = owner;
        this.capacity = capacity;
        this.maxReceive = maxReceive;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        if (toReceive <= 0) {
            return 0;
        }
        FeBuffer buffer = owner.getData(FmAttachments.FE_BUFFER);
        int accepted = Math.min(Math.min(toReceive, maxReceive.getAsInt()), capacity.getAsInt() - buffer.energy());
        if (accepted <= 0) {
            return 0;
        }
        if (!simulate) {
            long now = owner.getLevel() == null ? 0 : owner.getLevel().getGameTime();
            owner.setData(FmAttachments.FE_BUFFER, buffer.fed(accepted, now));
            owner.setChanged();
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored() {
        return owner.getData(FmAttachments.FE_BUFFER).energy();
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity.getAsInt();
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return true;
    }
}
