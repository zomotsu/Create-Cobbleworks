package dev.factoriomon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.factoriomon.content.calibrator.CalibratorBlock;
import dev.factoriomon.content.calibrator.CalibratorBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws the ball inside the gimbal ring, always. Draws the half shaft and the ring only when Flywheel cannot
 * (then {@link CalibratorVisual} is not active): no backend, Ponder scenes.
 */
public class CalibratorRenderer extends KineticBlockEntityRenderer<CalibratorBlockEntity> {
    public CalibratorRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(CalibratorBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        BlockState state = be.getBlockState();
        Direction.Axis ringAxis = CalibratorBlock.ringAxis(state);
        float ringAngle = getAngleForBe(be, be.getBlockPos(), ringAxis);

        if (!VisualizationManager.supportsVisualization(be.getLevel())) {
            VertexConsumer vb = buffer.getBuffer(RenderType.cutoutMipped());
            Direction shaftSide = CalibratorBlock.shaftSide(state);
            SuperByteBuffer shaft = CachedBuffers.partialFacing(FmPartials.CALIBRATOR_SHAFT, state, shaftSide);
            standardKineticRotationTransform(shaft, be, light).renderInto(ms, vb);

            SuperByteBuffer ring = CachedBuffers.partial(FmPartials.CALIBRATOR_RING, state);
            kineticRotationTransform(ring, be, ringAxis, ringAngle, light);
            orientRing(ring, ringAxis);
            ring.renderInto(ms, vb);
        }

        if (be.hasDie()) {
            // The die sits on the front gauge panel, facing out.
            Direction front = state.getValue(CalibratorBlock.HORIZONTAL_FACING);
            ms.pushPose();
            ms.translate(.5, .5, .5);
            ms.mulPose(Axis.YP.rotationDegrees(180 - front.toYRot()));
            ms.translate(0, -.22, -.47);
            ms.scale(.3f, .3f, .3f);
            Minecraft.getInstance().getItemRenderer().renderStatic(be.getDie(), ItemDisplayContext.FIXED, light, overlay, ms, buffer,
                    be.getLevel(), (int) be.getBlockPos().asLong() + 1);
            ms.popPose();
        }

        ItemStack ball = be.getInput();
        if (ball.isEmpty()) {
            return;
        }
        ms.pushPose();
        ms.translate(.5, .5, .5);
        rotateAbout(ms, ringAxis, ringAngle);
        ms.scale(.45f, .45f, .45f);
        Minecraft.getInstance().getItemRenderer().renderStatic(ball, ItemDisplayContext.FIXED, light, overlay, ms, buffer,
                be.getLevel(), (int) be.getBlockPos().asLong());
        ms.popPose();
    }

    /** The ring model spins around Y; point its Y along the actual ring axis (applied to the vertices first). */
    private static void orientRing(SuperByteBuffer ring, Direction.Axis axis) {
        switch (axis) {
            case X -> ring.center().rotateZDegrees(-90).uncenter();
            case Z -> ring.center().rotateXDegrees(90).uncenter();
            case Y -> {
            }
        }
    }

    private static void rotateAbout(PoseStack ms, Direction.Axis axis, float radians) {
        ms.mulPose(switch (axis) {
            case X -> Axis.XP.rotation(radians);
            case Y -> Axis.YP.rotation(radians);
            case Z -> Axis.ZP.rotation(radians);
        });
    }
}
