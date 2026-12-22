package dev.factoriomon.content.worker;

import dev.factoriomon.registry.FmBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Poké Spring: Water Pokémon of the Pasture touching it fill its tank. */
public class PokeSpringBlock extends WorkerBlock<PokeSpringBlockEntity> {
    public PokeSpringBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<PokeSpringBlockEntity> getBlockEntityClass() {
        return PokeSpringBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PokeSpringBlockEntity> getBlockEntityType() {
        return FmBlocks.POKE_SPRING_BE.get();
    }
}
