package dev.factoriomon.automation;

import com.cobblemon.mod.common.block.entity.RestorationTankBlockEntity;
import com.cobblemon.mod.common.block.multiblock.FossilMultiblockStructure;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.mixin.FossilStructureAccessor;
import dev.factoriomon.registry.FmAttachments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/**
 * The Restoration Tank on Forge Energy (0.9.0, PLAN_090 3.2). The energy buffer lives on the block entity of the base of the
 * tank (the same for every part of the multiblock). Without Create: New Age or with {@code automation.restorationTankPower}
 * off nothing is touched and the tank counts down as in Cobblemon.
 */
public final class RestorationPower {
    private RestorationPower() {
    }

    public static boolean enabled() {
        return FmConfig.on(FmConfig.COMMON.restorationTankPower) && ModList.get().isLoaded("create_new_age");
    }

    /** The block entity of the base of the tank this part belongs to, or {@code null} (not assembled, not loaded). */
    @Nullable
    public static BlockEntity base(RestorationTankBlockEntity part) {
        Level level = part.getLevel();
        if (level == null || !(part.getMultiblockStructure() instanceof FossilMultiblockStructure structure)) {
            return null;
        }
        return level.getBlockEntity(structure.getTankBasePos());
    }

    /** Called before Cobblemon's own tick of the structure; takes extra ticks off and pays for them from the buffer. */
    public static void speedUp(FossilMultiblockStructure structure, Level level) {
        if (level.isClientSide || !enabled()) {
            return;
        }
        FossilStructureAccessor fields = (FossilStructureAccessor) (Object) structure;
        int remaining = fields.factoriomon$timeRemaining();
        if (remaining <= 1) {
            return;
        }
        BlockEntity base = level.getBlockEntity(structure.getTankBasePos());
        if (base == null || !base.hasData(FmAttachments.FE_BUFFER)) {
            return;
        }
        FeBuffer buffer = base.getData(FmAttachments.FE_BUFFER);
        FmConfig.RestorationSettings s = FmConfig.restoration();
        int extra = RestorationMath.extraTicks(remaining, buffer.energy(), s.fePerExtraTick(), s.maxSpeedup());
        if (extra <= 0) {
            return;
        }
        fields.factoriomon$setTimeRemaining(remaining - extra);
        base.setData(FmAttachments.FE_BUFFER, buffer.withEnergy(buffer.energy() - extra * s.fePerExtraTick()));
        base.setChanged();
    }

    /**
     * The energy capability of any part of the tank: it is looked up again on every call, so a query cached before the
     * multiblock was assembled keeps working. Receive only, into the buffer of the base.
     */
    public static IEnergyStorage energy(RestorationTankBlockEntity part) {
        return new IEnergyStorage() {
            private IEnergyStorage target() {
                BlockEntity base = base(part);
                return base == null ? null : new BufferedEnergyStorage(base, () -> FmConfig.restoration().buffer(),
                        () -> FmConfig.restoration().maxReceive());
            }

            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                IEnergyStorage t = target();
                return t == null ? 0 : t.receiveEnergy(toReceive, simulate);
            }

            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                return 0;
            }

            @Override
            public int getEnergyStored() {
                IEnergyStorage t = target();
                return t == null ? 0 : t.getEnergyStored();
            }

            @Override
            public int getMaxEnergyStored() {
                return FmConfig.restoration().buffer();
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return base(part) != null;
            }
        };
    }
}
