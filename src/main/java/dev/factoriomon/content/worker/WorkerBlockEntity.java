package dev.factoriomon.content.worker;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.factoriomon.content.worker.WorkerMath.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/** What the block entities with a {@link WorkerCrew} but no shaft have in common. */
public abstract class WorkerBlockEntity extends SmartBlockEntity implements WorkerCrew.Site, IHaveGoggleInformation {
    private final WorkerCrew crew = new WorkerCrew(this);
    private final Job job;

    protected WorkerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Job job) {
        super(type, pos, state);
        this.job = job;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public WorkerCrew crew() {
        return crew;
    }

    @Override
    public Job job() {
        return job;
    }

    @Override
    public boolean touches(Direction side) {
        return true;
    }

    @Override
    public void onCrewChanged() {
        notifyUpdate();
    }

    public IItemHandler itemCapability(Direction side) {
        return crew.automation();
    }

    public ItemInteractionResult use(ItemStack stack, Player player, InteractionHand hand) {
        return crew.use(stack, player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            effects(level.random);
        } else {
            crew.tick();
            work();
        }
    }

    /** Every tick on the client: particles and sounds that tell a working block from a resting one. */
    protected abstract void effects(RandomSource random);

    /** Whether the crew has both the strength and something to do; also right on the client. */
    protected boolean isWorking() {
        return crew.power() > 0 && isBusy();
    }

    /** In front of a random side window, {@code low} to {@code low + 0.3} high. */
    protected void particle(ParticleOptions particle, RandomSource random, double low, double speedY) {
        boolean alongX = random.nextBoolean();
        double out = random.nextBoolean() ? 1.04 : -0.04;
        double along = 0.25 + random.nextDouble() * 0.5;
        level.addParticle(particle, worldPosition.getX() + (alongX ? along : out), worldPosition.getY() + low + random.nextDouble() * 0.3,
                worldPosition.getZ() + (alongX ? out : along), 0, speedY, 0);
    }

    protected void sound(SoundEvent sound, RandomSource random, float volume) {
        level.playLocalSound(worldPosition, sound, SoundSource.BLOCKS, volume, 0.8f + random.nextFloat() * 0.4f, false);
    }

    /** Every tick on the server, after the crew. */
    protected void work() {
    }

    @Override
    public void destroy() {
        super.destroy();
        crew.dropFeed();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        crew.write(tag, registries);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        crew.read(tag, registries);
        super.read(tag, registries, clientPacket);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        WorkerCrew.lang("title." + job.id()).forGoggles(tooltip);
        addResult(tooltip, crew.addToTooltip(tooltip));
        return true;
    }

    protected abstract void addResult(List<Component> tooltip, boolean working);
}
