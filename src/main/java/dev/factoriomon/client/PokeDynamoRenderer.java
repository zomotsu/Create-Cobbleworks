package dev.factoriomon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.factoriomon.content.worker.PokeDynamoBlock;
import dev.factoriomon.content.worker.PokeDynamoBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** The turning rotor with its shaft, drawn without a Flywheel visual (the base class would skip it when Flywheel is on). */
public class PokeDynamoRenderer extends KineticBlockEntityRenderer<PokeDynamoBlockEntity> {
    public PokeDynamoRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(PokeDynamoBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        BlockState state = getRenderedBlockState(be);
        renderRotatingBuffer(be, getRotatedModel(be, state), ms, buffer.getBuffer(RenderType.solid()), light);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(PokeDynamoBlockEntity be, BlockState state) {
        return CachedBuffers.partialFacing(FmPartials.POKE_DYNAMO_ROTOR, state, state.getValue(PokeDynamoBlock.HORIZONTAL_FACING));
    }
}
