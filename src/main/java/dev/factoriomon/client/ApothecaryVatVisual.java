package dev.factoriomon.client;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.SimpleTickableVisual;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity;
import net.minecraft.core.Direction;

import java.util.function.Consumer;

/** Flywheel visual of the Apothecary Vat (0.7.0): the half shaft on top turns with the network. */
public class ApothecaryVatVisual extends KineticBlockEntityVisual<ApothecaryVatBlockEntity> implements SimpleTickableVisual {
    private final RotatingInstance shaft;

    public ApothecaryVatVisual(VisualizationContext context, ApothecaryVatBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        shaft = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(FmPartials.CALIBRATOR_SHAFT))
                .createInstance();
        shaft.setup(blockEntity)
                .setPosition(getVisualPosition())
                .rotateToFace(Direction.SOUTH, Direction.UP)
                .setChanged();
    }

    @Override
    public void update(float partialTick) {
        shaft.setup(blockEntity).setChanged();
    }

    @Override
    public void tick(Context context) {
        applyOverstressEffect(blockEntity, shaft);
    }

    @Override
    public void updateLight(float partialTick) {
        relight(shaft);
    }

    @Override
    protected void _delete() {
        shaft.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        consumer.accept(shaft);
    }
}
