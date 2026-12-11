package dev.factoriomon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** Draws the half shaft of the Apothecary Vat only when Flywheel cannot ({@link ApothecaryVatVisual} is not active). */
public class ApothecaryVatRenderer extends KineticBlockEntityRenderer<ApothecaryVatBlockEntity> {
    public ApothecaryVatRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(ApothecaryVatBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (VisualizationManager.supportsVisualization(be.getLevel())) {
            return;
        }
        SuperByteBuffer shaft = CachedBuffers.partialFacing(FmPartials.CALIBRATOR_SHAFT, be.getBlockState(), Direction.UP);
        standardKineticRotationTransform(shaft, be, light).renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
    }
}
