package dev.factoriomon.content.worker;

import com.simibubi.create.content.contraptions.bearing.WindmillBearingBlockEntity.RotationDirection;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import dev.factoriomon.content.worker.WorkerMath.Job;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The Poké Dynamo (PLAN_110): its {@link WorkerCrew} turns the shaft. */
public class PokeDynamoBlockEntity extends GeneratingKineticBlockEntity implements WorkerCrew.Site {
    private final WorkerCrew crew = new WorkerCrew(this);
    private ScrollOptionBehaviour<RotationDirection> direction;

    public PokeDynamoBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        direction = new ScrollOptionBehaviour<>(RotationDirection.class,
                CreateLang.translateDirect("contraptions.windmill.rotation_direction"), this,
                new CenteredSideValueBoxTransform((state, side) -> side == Direction.UP));
        direction.withCallback(value -> {
            if (level != null && !level.isClientSide) {
                updateGeneratedRotation();
            }
        });
        behaviours.add(direction);
    }

    public ScrollOptionBehaviour<RotationDirection> direction() {
        return direction;
    }

    // The crew

    @Override
    public WorkerCrew crew() {
        return crew;
    }

    @Override
    public Job job() {
        return Job.TURNING;
    }

    @Override
    public boolean touches(Direction side) {
        return side != getBlockState().getValue(PokeDynamoBlock.HORIZONTAL_FACING);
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

    // Kinetics: the speed is fixed, only the capacity follows the workers

    public int totalStress() {
        return crew.power();
    }

    @Override
    public float getGeneratedSpeed() {
        if (crew.workers().isEmpty()) {
            return 0;
        }
        int rpm = direction != null && direction.get() == RotationDirection.COUNTER_CLOCKWISE ? -WorkerMath.RPM : WorkerMath.RPM;
        return convertToDirection(rpm, getBlockState().getValue(PokeDynamoBlock.HORIZONTAL_FACING));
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

    @Override
    public void tick() {
        super.tick();
        if (level != null && !level.isClientSide) {
            crew.tick();
        }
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
        WorkerCrew.lang("title.turning").forGoggles(tooltip);
        if (crew.addToTooltip(tooltip)) {
            WorkerCrew.lang("total", totalStress()).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        }
        return true;
    }
}
