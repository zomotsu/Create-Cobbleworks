package dev.factoriomon.mixin;

import com.cobblemon.mod.common.block.multiblock.FossilMultiblockStructure;
import dev.factoriomon.automation.RestorationPower;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Restoration Tank on Forge Energy (0.9.0, PLAN_090 3.2): before Cobblemon's ticker counts one tick down we take a few more off,
 * paid for from the energy buffer, never past a stage boundary (see {@link RestorationPower#speedUp}).
 */
@Mixin(value = FossilMultiblockStructure.class, remap = false)
abstract class RestorationTankTickMixin {
    @Inject(method = "tick", at = @At("HEAD"), remap = false)
    private void factoriomon$speedUp(Level level, CallbackInfo ci) {
        RestorationPower.speedUp((FossilMultiblockStructure) (Object) this, level);
    }
}
