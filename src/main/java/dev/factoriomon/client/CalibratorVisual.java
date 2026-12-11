package dev.factoriomon.client;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.SimpleTickableVisual;
import dev.factoriomon.content.calibrator.CalibratorBlock;
import dev.factoriomon.content.calibrator.CalibratorBlockEntity;
import net.minecraft.core.Direction;

import java.util.function.Consumer;

/**
 * Flywheel visual: the half shaft on the shaft side turns with the network, the gimbal ring turns at the same speed
 * around the perpendicular axis. The ball inside is drawn by {@link CalibratorRenderer} (it runs alongside this
 * visual). Without Flywheel support (no backend, Ponder, contraptions) the renderer draws all of it.
 */
public class CalibratorVisual extends KineticBlockEntityVisual<CalibratorBlockEntity> implements SimpleTickableVisual {
    private final RotatingInstance shaft;
    private final RotatingInstance ring;
    private final Direction shaftSide;
    private final Direction.Axis ringAxis;

    public CalibratorVisual(VisualizationContext context, CalibratorBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        shaftSide = CalibratorBlock.shaftSide(blockState);
        ringAxis = CalibratorBlock.ringAxis(blockState);

        shaft = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(FmPartials.CALIBRATOR_SHAFT))
                .createInstance();
        shaft.setup(blockEntity)
                .setPosition(getVisualPosition())
                .rotateToFace(Direction.SOUTH, shaftSide)
                .setChanged();

        ring = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(FmPartials.CALIBRATOR_RING))
                .createInstance();
        ring.setup(blockEntity, ringAxis, blockEntity.getSpeed())
                .setPosition(getVisualPosition())
                .rotateToFace(Direction.UP, Direction.fromAxisAndDirection(ringAxis, Direction.AxisDirection.POSITIVE))
                .setChanged();
    }

    @Override
    public void update(float partialTick) {
        shaft.setup(blockEntity).setChanged();
        ring.setup(blockEntity, ringAxis, blockEntity.getSpeed()).setChanged();
    }

    @Override
    public void tick(Context context) {
        applyOverstressEffect(blockEntity, shaft, ring);
    }

    @Override
    public void updateLight(float partialTick) {
        relight(shaft, ring);
    }

    @Override
    protected void _delete() {
        shaft.delete();
        ring.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        consumer.accept(shaft);
        consumer.accept(ring);
    }
}
