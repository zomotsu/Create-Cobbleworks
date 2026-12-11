package dev.factoriomon.mixin;

import com.cobblemon.mod.common.block.entity.HealingMachineBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.factoriomon.automation.HealingPower;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The charging speed of the Healing Machine on Forge Energy (0.9.0, PLAN_090 2.2). The ticker of Cobblemon 1.8.4 is the Kotlin
 * lambda {@code TICKER$lambda$0}; it reads {@code secondsToChargeHealingMachine} once and charges
 * {@code max / (seconds * 20)} per tick. We replace only that number. {@code defaultRequire: 1} of the mixin config is kept, so
 * a Cobblemon update that renames the lambda stops the game at start instead of silently dropping the feature.
 */
@Mixin(value = HealingMachineBlockEntity.class, remap = false)
abstract class HealingMachineChargeMixin {
    @ModifyExpressionValue(method = "TICKER$lambda$0", remap = false,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lcom/cobblemon/mod/common/config/CobblemonConfig;getSecondsToChargeHealingMachine()D"))
    private static double factoriomon$seconds(double original, @Local(argsOnly = true) HealingMachineBlockEntity machine) {
        return HealingPower.seconds(machine, original);
    }
}
