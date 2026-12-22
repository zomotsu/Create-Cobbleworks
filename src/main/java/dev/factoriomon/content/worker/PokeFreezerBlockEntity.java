package dev.factoriomon.content.worker;

import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.WorkerMath.Job;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import com.simibubi.create.foundation.item.ItemHelper;

import java.util.List;

/** The Poké Freezer (PLAN_110 15): Ice Pokémon freeze the water of its tank, a bucket for each block of ice. */
public class PokeFreezerBlockEntity extends WorkerTankBlockEntity {
    public static final int WATER_PER_ICE = 1000;

    private final ItemStackHandler ice = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Items.ICE);
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed = true;
        }
    };
    private final IItemHandler automation = new WorkerItems(crew().automation(), ice);
    /** 0 to 1 of the block being frozen. */
    private double progress;

    public PokeFreezerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, Job.FREEZING);
    }

    public ItemStack ice() {
        return ice.getStackInSlot(0);
    }

    public double progress() {
        return progress;
    }

    @Override
    public IItemHandler itemCapability(Direction side) {
        return automation;
    }

    @Override
    public boolean isBusy() {
        return tank.getFluidAmount() >= WATER_PER_ICE && ice().getCount() < Items.ICE.getDefaultMaxStackSize();
    }

    @Override
    protected void work() {
        if (isBusy() && crew().power() > 0) {
            progress += WorkerMath.icePerTick(crew().power(), FmConfig.workers());
            changed = true;
            while (progress >= 1 && isBusy()) {
                progress--;
                tank.drain(WATER_PER_ICE, FluidAction.EXECUTE);
                ice.insertItem(0, new ItemStack(Items.ICE), false);
                level.playSound(null, worldPosition, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.25f, 1.4f);
                crew().award(WorkerAdvancements.FIRST_ICE);
            }
            progress = Math.min(progress, 1);
        }
        super.work();
    }

    @Override
    protected void effects(RandomSource random) {
        if (isWorking()) {
            if (random.nextInt(8) == 0) {
                particle(ParticleTypes.SNOWFLAKE, random, 0.5, -0.02);
            }
            if (random.nextInt(100) == 0) {
                sound(SoundEvents.SNOW_STEP, random, 0.4f);
            }
        }
    }

    /** An empty hand takes the ice. */
    @Override
    public ItemInteractionResult use(ItemStack stack, Player player, InteractionHand hand) {
        if (stack.isEmpty() && !ice().isEmpty()) {
            if (!level.isClientSide) {
                player.getInventory().placeItemBackInInventory(ice.extractItem(0, Integer.MAX_VALUE, false));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.use(stack, player, hand);
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(level, worldPosition, ice);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Ice", ice.serializeNBT(registries));
        tag.putDouble("Progress", progress);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        ice.deserializeNBT(registries, tag.getCompound("Ice"));
        progress = tag.getDouble("Progress");
        super.read(tag, registries, clientPacket);
    }

    @Override
    protected void addResult(List<Component> tooltip, boolean working) {
        super.addResult(tooltip, working);
        WorkerCrew.lang("ice", ice().getCount()).style(ChatFormatting.WHITE).forGoggles(tooltip, 1);
        if (working) {
            double seconds = 1 / (20 * WorkerMath.icePerTick(crew().power(), FmConfig.workers()));
            WorkerCrew.lang("ice_rate", String.format(java.util.Locale.ROOT, "%.1f", seconds)).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        }
    }
}
