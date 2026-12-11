package dev.factoriomon.client;

import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.ShaftVisual;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlock;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.OrientedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import net.createmod.catnip.math.AngleHelper;

import java.util.function.Consumer;

/** Create's PressVisual with our head partial ({@link StampPressRenderer} draws the same without Flywheel). */
public class StampPressVisual extends ShaftVisual<MechanicalPressBlockEntity> implements SimpleDynamicVisual {
    private final OrientedInstance pressHead;

    public StampPressVisual(VisualizationContext context, MechanicalPressBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        pressHead = instancerProvider().instancer(InstanceTypes.ORIENTED, Models.partial(FmPartials.STAMP_PRESS_HEAD))
                .createInstance();
        pressHead.rotation(Axis.YP.rotationDegrees(
                AngleHelper.horizontalAngle(blockState.getValue(MechanicalPressBlock.HORIZONTAL_FACING))));
        transformModels(partialTick);
    }

    @Override
    public void beginFrame(DynamicVisual.Context ctx) {
        transformModels(ctx.partialTick());
    }

    private void transformModels(float pt) {
        PressingBehaviour pressing = blockEntity.getPressingBehaviour();
        float offset = pressing.getRenderedHeadOffset(pt) * pressing.mode.headOffset;
        pressHead.position(getVisualPosition())
                .translatePosition(0, -offset, 0)
                .setChanged();
    }

    @Override
    public void updateLight(float partialTick) {
        super.updateLight(partialTick);
        relight(pressHead);
    }

    @Override
    protected void _delete() {
        super._delete();
        pressHead.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        super.collectCrumblingInstances(consumer);
        consumer.accept(pressHead);
    }
}
