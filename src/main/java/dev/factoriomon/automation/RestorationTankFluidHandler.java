package dev.factoriomon.automation;

import com.cobblemon.mod.common.block.entity.FossilMultiblockEntity;
import com.cobblemon.mod.common.block.multiblock.FossilMultiblockStructure;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.mixin.FossilStructureAccessor;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmTags;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Organic slurry into the Restoration Tank (0.9.0, PLAN_090 3.2): one tank that takes only {@code #factoriomon:organic_slurry},
 * {@code slurryPerPoint} mB for one point of organic material (the 128 points of a full tank are 3200 mB by default), whole points
 * only, and nothing while the machine runs or is full. Nothing can be taken out. The state is the structure's, found again on
 * every call, so any part of the multiblock does the same.
 */
public record RestorationTankFluidHandler(FossilMultiblockEntity tank) implements IFluidHandler {
    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int index) {
        if (index != 0 || !(tank.getMultiblockStructure() instanceof FossilMultiblockStructure machine)) {
            return FluidStack.EMPTY;
        }
        int mb = machine.getOrganicMaterialInside() * perPoint();
        return mb <= 0 ? FluidStack.EMPTY : new FluidStack(FmFluids.ORGANIC_SLURRY.get().getSource(), mb);
    }

    @Override
    public int getTankCapacity(int index) {
        return index == 0 ? RestorationMath.FULL * perPoint() : 0;
    }

    @Override
    public boolean isFluidValid(int index, FluidStack stack) {
        return index == 0 && stack.is(FmTags.ORGANIC_SLURRY);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        Level level = tank.getLevel();
        if (level == null || resource.isEmpty() || !resource.is(FmTags.ORGANIC_SLURRY)
                || !(tank.getMultiblockStructure() instanceof FossilMultiblockStructure machine)) {
            return 0;
        }
        int per = perPoint();
        boolean running = machine.isRunning();
        int organic = machine.getOrganicMaterialInside();
        int accepted = RestorationMath.acceptedMillibuckets(resource.getAmount(), organic, per, running);
        if (accepted > 0 && action.execute()) {
            int now = organic + accepted / per;
            ((FossilStructureAccessor) (Object) machine).factoriomon$setOrganic(now);
            // what insertOrganicMaterial does after adding: save, and tell clients when the fill level (in eighths) changes
            machine.markDirty(level);
            if (organic * 8 / RestorationMath.FULL != now * 8 / RestorationMath.FULL) {
                machine.syncToClient(level);
            }
        }
        return accepted;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return FluidStack.EMPTY;
    }

    private static int perPoint() {
        return FmConfig.restoration().slurryPerPoint();
    }
}
