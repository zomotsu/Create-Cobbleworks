package dev.factoriomon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.factoriomon.content.worker.WorkerTankBlockEntity;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** The water behind the windows of the Poké Spring and the Poké Freezer. */
public class WorkerTankRenderer extends SafeBlockEntityRenderer<WorkerTankBlockEntity> {
    private static final float SIDE = 2.1f / 16, BOTTOM = 3 / 16f, TOP = 13.5f / 16;

    public WorkerTankRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    protected void renderSafe(WorkerTankBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (be.tank().isEmpty()) {
            return;
        }
        float level = BOTTOM + (TOP - BOTTOM) * be.tank().getFluidAmount() / be.tank().getCapacity();
        NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(be.tank().getFluid(), SIDE, BOTTOM, SIDE, 1 - SIDE, level, 1 - SIDE,
                buffer, ms, light, false, false);
    }
}
