package dev.factoriomon.automation;

import com.cobblemon.mod.common.block.entity.FossilAnalyzerBlockEntity;
import com.cobblemon.mod.common.block.multiblock.FossilMultiblockStructure;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Insert-only item handler of the Fossil Analyzer. One slot that is always shown empty; every insert puts exactly one
 * item in, through the same checks and code as Cobblemon's hopper path ({@code canPlaceItemThroughFace} and
 * {@code FossilMultiblockStructure.insertFossil}, which plays the sound, saves and syncs the machine to clients).
 * A plain {@code SidedInvWrapper} would hand a whole stack to {@code insertFossil}, which keeps it as one fossil.
 */
public record FossilAnalyzerHandler(FossilAnalyzerBlockEntity analyzer, @Nullable Direction side) implements IItemHandler {
    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (slot != 0 || stack.isEmpty() || !(analyzer.getMultiblockStructure() instanceof FossilMultiblockStructure machine)
                || analyzer.getLevel() == null) {
            return stack;
        }
        ItemStack one = stack.copyWithCount(1);
        if (!analyzer.getInv().canPlaceItemThroughFace(0, one, side)) {
            return stack;
        }
        if (!simulate && !machine.insertFossil(one, analyzer.getLevel())) {
            return stack;
        }
        return stack.copyWithCount(stack.getCount() - 1);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0 && analyzer.getInv().canPlaceItemThroughFace(0, stack.copyWithCount(1), side);
    }
}
