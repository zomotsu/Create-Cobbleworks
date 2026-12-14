package dev.factoriomon.mixin;

import com.cobblemon.mod.common.block.entity.HealingMachineBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.factoriomon.automation.HealingPower;
import org.objectweb.asm.Opcodes;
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

    /**
     * 1.0.4: a full machine pays for a heal too. Cobblemon 1.8.4 {@code activate} takes the charge only while
     * {@code healingCharge != maxCharge}, so a full machine healed for free and stayed full, and with a short recharge it never ran
     * out. The first read of {@code maxCharge} is that comparison: NaN equals nothing, so the charge is always taken. The clamp that
     * follows reads the field again and is not touched. An infinite machine stays as in Cobblemon.
     */
    @ModifyExpressionValue(method = "activate", remap = false,
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, ordinal = 0, remap = false,
                    target = "Lcom/cobblemon/mod/common/block/entity/HealingMachineBlockEntity;maxCharge:F"))
    private float factoriomon$fullMachinePaysToo(float maxCharge) {
        return ((HealingMachineBlockEntity) (Object) this).getInfinite() ? maxCharge : Float.NaN;
    }
}
