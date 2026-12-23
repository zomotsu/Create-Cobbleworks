package dev.factoriomon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.factoriomon.content.worker.PokeTreadmillBlockEntity;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** The moving belt; the shaft too when Flywheel does not draw it (the base class leaves it to the visual otherwise). */
public class PokeTreadmillRenderer extends KineticBlockEntityRenderer<PokeTreadmillBlockEntity> {
    public PokeTreadmillRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected BlockState getRenderedBlockState(PokeTreadmillBlockEntity be) {
        return shaft(getRotationAxisOf(be));
    }

    @Override
    protected void renderSafe(PokeTreadmillBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
        Direction facing = be.facing();
        // Backwards under the runner, as fast as Create's belts
        float backwards = facing == Direction.NORTH || facing == Direction.EAST ? be.getSpeed() : -be.getSpeed();
        float scroll = -backwards * AnimationTickHolder.getRenderTime(be.getLevel()) / (31.5f * 16);
        scroll -= (float) Math.floor(scroll);
        var target = AllSpriteShifts.BELT.getTarget();
        CachedBuffers.partial(FmPartials.POKE_TREADMILL_BELT, be.getBlockState())
                .center().rotateYDegrees(180 - facing.toYRot()).uncenter()
                .shiftUVScrolling(AllSpriteShifts.BELT, scroll * (target.getV1() - target.getV0()) * 0.5f)
                .light(light)
                .renderInto(ms, buffer.getBuffer(RenderType.solid()));
    }
}
