package dev.factoriomon.content.stamp;

import com.simibubi.create.content.kinetics.press.MechanicalPressBlock;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * The Stamp Press (0.6.0): a Mechanical Press with the ball stamp built into its head. Same shape, shafts, facing and
 * stress as the press; it only stamps (see {@link StampPressBlockEntity}).
 */
public class StampPressBlock extends MechanicalPressBlock {
    public StampPressBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntityType<? extends MechanicalPressBlockEntity> getBlockEntityType() {
        return FmBlocks.STAMP_PRESS_BE.get();
    }
}
