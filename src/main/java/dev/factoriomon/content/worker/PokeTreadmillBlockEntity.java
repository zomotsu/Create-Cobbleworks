package dev.factoriomon.content.worker;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.WorkerMath.Job;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The rear half of the Poké Treadmill (PLAN_120 5). Its {@link WorkerCrew} is one runner, who gives the power whether it can
 * be shown or not; the {@link WorkStation} only puts it on the belt.
 */
public class PokeTreadmillBlockEntity extends GeneratingKineticBlockEntity implements WorkerCrew.Site {
    private final WorkerCrew crew = new WorkerCrew(this);
    private final WorkStation station = new WorkStation();
    @Nullable
    private PokemonEntity runner;
    private int ticksUntilLook;
    /** Entity id of the runner on the belt, synchronised to the client; -1 for nobody. */
    private int runnerId = -1;

    public PokeTreadmillBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(PokeTreadmillBlock.HORIZONTAL_FACING);
    }

    private BlockPos front() {
        return worldPosition.relative(facing());
    }

    // The crew

    @Override
    public WorkerCrew crew() {
        return crew;
    }

    @Override
    public Job job() {
        return Job.RUNNING;
    }

    @Override
    public boolean touches(Direction side) {
        return side == facing().getOpposite();
    }

    @Override
    public boolean isPowered(Level level, BlockPos pos) {
        return level.hasNeighborSignal(pos) || level.hasNeighborSignal(front());
    }

    @Override
    public boolean isBusy() {
        return getSpeed() != 0;
    }

    @Override
    public void onCrewChanged() {
        updateGeneratedRotation();
    }

    @Override
    public void destroy() {
        super.destroy();
        crew.dropFeed();
    }

    /** A comparator may stand at the front half as well. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide) {
            level.updateNeighbourForOutputSignal(front(), getBlockState().getBlock());
        }
    }

    // Kinetics: like the dynamo, the speed is fixed and only the capacity follows the runner

    public int totalStress() {
        return crew.power();
    }

    /** The upper side of the belt goes backwards under the runner. */
    @Override
    public float getGeneratedSpeed() {
        if (crew.workers().isEmpty()) {
            return 0;
        }
        return facing() == Direction.NORTH || facing() == Direction.EAST ? WorkerMath.RPM : -WorkerMath.RPM;
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = totalStress() / (float) WorkerMath.RPM;
        return lastCapacityProvided;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!hasSource() || Math.abs(getGeneratedSpeed()) > Math.abs(getTheoreticalSpeed())) {
            updateGeneratedRotation();
        }
    }

    // The runner

    public WorkStation station() {
        return station;
    }

    /** The middle of the belt, on the edge between the halves. */
    public Vec3 stationPlace() {
        return Vec3.atBottomCenterOf(worldPosition).add(facing().getStepX() * 0.5, PokeTreadmillBlock.BELT, facing().getStepZ() * 0.5);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            if (runnerId >= 0 && getSpeed() != 0 && level.getEntity(runnerId) instanceof WorkStation.Worker worker) {
                worker.factoriomon$stride(crew.isFed() ? WorkStation.RUN : WorkStation.WALK, level.getGameTime() + WorkStation.LEASE);
            }
        } else {
            crew.tick();
            showRunner();
        }
    }

    private void showRunner() {
        if (crew.workers().isEmpty() || getSpeed() == 0 || !FmConfig.workers().visible()) {
            runner = null;
            ticksUntilLook = 0;
        } else if (--ticksUntilLook <= 0) {
            ticksUntilLook = WorkerCrew.CHECK_TICKS;
            runner = crew.findVisible(stationPlace());
        }
        if (station.hold(runner, stationPlace(), facing().toYRot())) {
            runnerId = station.held() == null ? -1 : station.held().getId();
            sendData();
        }
    }

    // Saving and showing

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        crew.write(tag, registries);
        if (clientPacket) {
            tag.putInt("Runner", runnerId);
        }
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        crew.read(tag, registries);
        if (clientPacket) {
            runnerId = tag.contains("Runner") ? tag.getInt("Runner") : -1;
        }
        super.read(tag, registries, clientPacket);
    }

    /** The belt reaches over the front half. */
    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).minmax(new AABB(front()));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        WorkerCrew.lang("title.running").forGoggles(tooltip);
        crew.addToTooltip(tooltip);
        return true;
    }
}
