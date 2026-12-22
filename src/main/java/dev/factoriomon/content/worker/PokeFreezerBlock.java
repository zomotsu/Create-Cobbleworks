package dev.factoriomon.content.worker;

import dev.factoriomon.registry.FmBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Poké Freezer: Ice Pokémon of the Pasture touching it turn water into ice. */
public class PokeFreezerBlock extends WorkerBlock<PokeFreezerBlockEntity> {
    public PokeFreezerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<PokeFreezerBlockEntity> getBlockEntityClass() {
        return PokeFreezerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PokeFreezerBlockEntity> getBlockEntityType() {
        return FmBlocks.POKE_FREEZER_BE.get();
    }
}
