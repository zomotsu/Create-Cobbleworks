package dev.factoriomon.client;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.factoriomon.content.worker.PokeDynamoBlock;
import dev.factoriomon.content.worker.PokeDynamoBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** The turning rotor with its shaft when Flywheel does not draw it (the base class leaves it to the visual otherwise). */
public class PokeDynamoRenderer extends KineticBlockEntityRenderer<PokeDynamoBlockEntity> {
    public PokeDynamoRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(PokeDynamoBlockEntity be, BlockState state) {
        return CachedBuffers.partialFacing(FmPartials.POKE_DYNAMO_ROTOR, state, state.getValue(PokeDynamoBlock.HORIZONTAL_FACING));
    }
}
