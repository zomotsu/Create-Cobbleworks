package dev.factoriomon.automation;

import com.cobblemon.mod.common.api.fossil.NaturalMaterials;
import com.cobblemon.mod.common.block.entity.RestorationTankBlockEntity;
import com.cobblemon.mod.common.block.multiblock.FossilMultiblockStructure;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Item handler of the Restoration Tank. Slot 0 takes organic material, always one item per insert: Cobblemon adds
 * {@code count × value} and cuts it at 128, so a stack would burn whatever does not fit. The insert goes through
 * {@code FossilMultiblockStructure.insertOrganicMaterial} (sound, save, sync of the fill level to clients) only when
 * it is sure to succeed, and then stores the returned item (bottle, bowl) as Cobblemon's own inventory does.
 * Slots 1..8 are those returned items and can be taken out from any side.
 */
public record RestorationTankHandler(RestorationTankBlockEntity tank, @Nullable Direction side) implements IItemHandler {
    private static final int RETURN_SLOTS = 8;
    private static final int FULL = 128;

    @Override
    public int getSlots() {
        return 1 + RETURN_SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 1 && slot <= RETURN_SLOTS ? returned().get(slot - 1) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (slot != 0 || stack.isEmpty() || tank.getLevel() == null
                || !(tank.getMultiblockStructure() instanceof FossilMultiblockStructure machine)) {
            return stack;
        }
        ItemStack one = stack.copyWithCount(1);
        if (!accepts(machine, one)) {
            return stack;
        }
        if (!simulate) {
            if (!machine.insertOrganicMaterial(one, tank.getLevel())) {
                return stack;
            }
            ItemStack back = returnOf(one);
            if (!back.isEmpty()) {
                storeReturn(back);
            }
            tank.getInv().setChanged();
        }
        return stack.copyWithCount(stack.getCount() - 1);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot < 1 || slot > RETURN_SLOTS || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack inside = returned().get(slot - 1);
        if (inside.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int n = Math.min(amount, inside.getCount());
        if (simulate) {
            return inside.copyWithCount(n);
        }
        ItemStack out = tank.getInv().removeItem(slot - 1, n);
        tank.getInv().setChanged();
        return out;
    }

    @Override
    public int getSlotLimit(int slot) {
        return slot == 0 ? 1 : 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0 && tank.getMultiblockStructure() instanceof FossilMultiblockStructure machine
                && accepts(machine, stack.copyWithCount(1));
    }

    /**
     * Cobblemon's hopper check plus the conditions under which {@code insertOrganicMaterial} would refuse. 1.0.4: and room for the
     * returned item (bottle, bowl) in the eight slots; without it the item was taken and the bottle was lost.
     */
    private boolean accepts(FossilMultiblockStructure machine, ItemStack one) {
        if (!tank.getInv().canPlaceItemThroughFace(0, one, side) || machine.getTimeRemaining() > 0
                || machine.getOrganicMaterialInside() >= FULL || !hasRoomFor(returnOf(one))) {
            return false;
        }
        Integer value = NaturalMaterials.getContent(one);
        return value != null && (value > 0 || machine.getOrganicMaterialInside() > 0);
    }

    private NonNullList<ItemStack> returned() {
        return tank.getInv().getItems();
    }

    /** The item Cobblemon gives back for this organic material ({@code NaturalMaterials.getReturnItem}), or empty. */
    private static ItemStack returnOf(ItemStack one) {
        var returnId = NaturalMaterials.getReturnItem(one);
        return returnId == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(returnId));
    }

    /** Whether {@link #storeReturn} has a place for one of {@code item}: an empty slot or a stack of it that is not full. */
    private boolean hasRoomFor(ItemStack item) {
        if (item.isEmpty()) {
            return true;
        }
        for (ItemStack s : returned()) {
            if (s.isEmpty() || ItemStack.isSameItemSameComponents(s, item) && s.getCount() < s.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    private void storeReturn(ItemStack item) {
        NonNullList<ItemStack> items = returned();
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) {
                items.set(i, item);
                return;
            }
            if (ItemStack.isSameItemSameComponents(s, item) && s.getCount() < s.getMaxStackSize()) {
                s.grow(1);
                return;
            }
        }
    }
}
