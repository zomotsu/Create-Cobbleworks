package dev.factoriomon.mixin;

import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import dev.factoriomon.content.FanFiring;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Wet lids in Create's fans (0.3.0): the lava fan ({@code BlastingType}) and the fire or campfire fan
 * ({@code SmokingType}) fire a wet lid by its {@code minecraft:campfire_cooking} recipe, see {@link FanFiring}.
 * Create 6.0.10 reads only smelting, blasting and smoking recipes here, and those would also let furnaces fire lids.
 * Every other item goes on to Create unchanged.
 */
@Mixin(value = {AllFanProcessingTypes.BlastingType.class, AllFanProcessingTypes.SmokingType.class}, remap = false)
public abstract class FanFiringMixin {
    @Inject(method = "canProcess", at = @At("HEAD"), cancellable = true, require = 1)
    private void factoriomon$canFireLid(ItemStack stack, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (FanFiring.recipe(stack, level).isPresent()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "process", at = @At("HEAD"), cancellable = true, require = 1)
    private void factoriomon$fireLid(ItemStack stack, Level level, CallbackInfoReturnable<List<ItemStack>> cir) {
        FanFiring.fire(stack, level).ifPresent(cir::setReturnValue);
    }
}
