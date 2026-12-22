package dev.factoriomon.content.worker;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** What automation sees of a working block: berries only go in, products (if it has any) only come out. */
record WorkerItems(IItemHandler feed, @Nullable IItemHandler products) implements IItemHandler {
    @Override
    public int getSlots() {
        return feed.getSlots() + (products == null ? 0 : products.getSlots());
    }

    private boolean isFeed(int slot) {
        return slot < feed.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return isFeed(slot) ? feed.getStackInSlot(slot) : products.getStackInSlot(slot - feed.getSlots());
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return isFeed(slot) ? feed.insertItem(slot, stack, simulate) : stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return isFeed(slot) ? ItemStack.EMPTY : products.extractItem(slot - feed.getSlots(), amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return isFeed(slot) ? feed.getSlotLimit(slot) : products.getSlotLimit(slot - feed.getSlots());
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return isFeed(slot) && feed.isItemValid(slot, stack);
    }
}
