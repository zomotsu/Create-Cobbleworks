package dev.factoriomon.client;

import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import dev.factoriomon.content.worker.PokeDynamoBlock;
import dev.factoriomon.content.worker.PokeDynamoBlockEntity;
import net.minecraft.core.Direction;

/** The rotor of the Poké Dynamo by Flywheel. Create's own {@code of()} wants a block that can face up and down. */
public class PokeDynamoVisual extends OrientedRotatingVisual<PokeDynamoBlockEntity> {
    public PokeDynamoVisual(VisualizationContext context, PokeDynamoBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick, Direction.SOUTH, blockEntity.getBlockState().getValue(PokeDynamoBlock.HORIZONTAL_FACING),
                Models.partial(FmPartials.POKE_DYNAMO_ROTOR));
    }
}
