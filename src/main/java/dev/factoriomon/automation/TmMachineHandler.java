package dev.factoriomon.automation;

import com.cobblemon.mod.common.block.entity.TMMachineBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * Item handler of the TM Machine (1.1.0), the same from every side. What may go in is Cobblemon's own rule, the one its hoppers
 * follow ({@code canPlaceItem}): the Blank TM and the ingredients of the chosen move, each into its slot, while the machine
 * prints or has a redstone signal. Out come only finished TMs: {@link InvWrapper} alone does not ask {@code canTakeItem}.
 */
public final class TmMachineHandler extends InvWrapper {
    public static final int RESULT = 0;

    public TmMachineHandler(TMMachineBlockEntity machine) {
        super(machine);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return slot == RESULT ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
    }
}
