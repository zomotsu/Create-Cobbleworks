package dev.factoriomon.mixin;

import com.cobblemon.mod.common.block.multiblock.FossilMultiblockStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The two private counters of the Restoration Tank (0.9.0, PLAN_090 3.2). Cobblemon 1.8.4 has only Kotlin's
 * {@code access$set...$p}, which Java cannot call, hence the accessor.
 */
@Mixin(value = FossilMultiblockStructure.class, remap = false)
public interface FossilStructureAccessor {
    @Accessor(value = "organicMaterialInside", remap = false)
    int factoriomon$organic();

    @Accessor(value = "organicMaterialInside", remap = false)
    void factoriomon$setOrganic(int value);

    @Accessor(value = "timeRemaining", remap = false)
    int factoriomon$timeRemaining();

    @Accessor(value = "timeRemaining", remap = false)
    void factoriomon$setTimeRemaining(int value);
}
