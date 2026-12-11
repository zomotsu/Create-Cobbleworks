package dev.factoriomon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Create's MechanicalPressRenderer with our head partial (pole, head plate and the ball stamp die) in place of
 * {@code AllPartialModels.MECHANICAL_PRESS_HEAD}. The head travel is Create's, read from the same PressingBehaviour.
 */
public class StampPressRenderer extends KineticBlockEntityRenderer<MechanicalPressBlockEntity> {
    public StampPressRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRenderOffScreen(MechanicalPressBlockEntity be) {
        return true;
    }

    @Override
    protected void renderSafe(MechanicalPressBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                              int light, int overlay) {
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
        if (VisualizationManager.supportsVisualization(be.getLevel())) return;

        BlockState state = be.getBlockState();
        PressingBehaviour pressing = be.getPressingBehaviour();
        float offset = pressing.getRenderedHeadOffset(partialTicks) * pressing.mode.headOffset;
        SuperByteBuffer head = CachedBuffers.partialFacing(FmPartials.STAMP_PRESS_HEAD, state,
                state.getValue(BlockStateProperties.HORIZONTAL_FACING));
        head.translate(0, -offset, 0)
                .light(light)
                .renderInto(ms, buffer.getBuffer(RenderType.solid()));
    }

    @Override
    protected BlockState getRenderedBlockState(MechanicalPressBlockEntity be) {
        return shaft(getRotationAxisOf(be));
    }
}
