package dev.factoriomon.content.worker;

import dev.factoriomon.content.worker.WorkerMath.Job;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.List;

/** A working block with a water tank: the Poké Spring and the Poké Freezer. */
public abstract class WorkerTankBlockEntity extends WorkerBlockEntity {
    public static final int CAPACITY = 4000;
    /** The tank changes every tick; it is saved and sent this often. */
    private static final int SYNC_TICKS = 10;

    protected final FluidTank tank = new FluidTank(CAPACITY, stack -> stack.is(Fluids.WATER)) {
        @Override
        protected void onContentsChanged() {
            changed = true;
        }
    };
    protected boolean changed;
    private int syncTimer;

    protected WorkerTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Job job) {
        super(type, pos, state, job);
    }

    public FluidTank tank() {
        return tank;
    }

    @Override
    protected void work() {
        if (++syncTimer >= SYNC_TICKS) {
            syncTimer = 0;
            if (changed) {
                changed = false;
                notifyUpdate();
            }
        }
    }

    /** Berries first, then buckets. */
    @Override
    public ItemInteractionResult use(ItemStack stack, Player player, InteractionHand hand) {
        ItemInteractionResult result = super.use(stack, player, hand);
        if (result != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION || FluidUtil.getFluidHandler(stack.copyWithCount(1)).isEmpty()) {
            return result;
        }
        if (!level.isClientSide) {
            FluidUtil.interactWithFluidHandler(player, hand, tank);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tank.readFromNBT(registries, tag.getCompound("Tank"));
        super.read(tag, registries, clientPacket);
    }

    @Override
    protected void addResult(List<Component> tooltip, boolean working) {
        WorkerCrew.lang("water", tank.getFluidAmount(), CAPACITY).style(ChatFormatting.BLUE).forGoggles(tooltip, 1);
    }
}
