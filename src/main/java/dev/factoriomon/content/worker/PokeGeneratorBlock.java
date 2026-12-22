package dev.factoriomon.content.worker;

import dev.factoriomon.registry.FmBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Poké Generator: Electric Pokémon of the Pasture touching it make Forge Energy. */
public class PokeGeneratorBlock extends WorkerBlock<PokeGeneratorBlockEntity> {
    public PokeGeneratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<PokeGeneratorBlockEntity> getBlockEntityClass() {
        return PokeGeneratorBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PokeGeneratorBlockEntity> getBlockEntityType() {
        return FmBlocks.POKE_GENERATOR_BE.get();
    }
}
