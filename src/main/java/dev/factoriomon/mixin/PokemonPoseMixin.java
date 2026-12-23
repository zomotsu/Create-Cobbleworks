package dev.factoriomon.mixin;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonServerDelegate;
import dev.factoriomon.content.worker.WorkStation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PROTOTYPE (PLAN_120 9): Cobblemon keeps the pose of a Pokémon at a {@link WorkStation}. Not done with its own
 * {@code enablePoseTypeRecalculation}: that one is saved with the entity and would outlive the station.
 */
@Mixin(value = PokemonServerDelegate.class, remap = false)
public abstract class PokemonPoseMixin {
    @Shadow
    public abstract PokemonEntity getEntity();

    @Inject(method = "updatePoseType", at = @At("HEAD"), cancellable = true, require = 1)
    private void factoriomon$keepWorkPose(CallbackInfo ci) {
        if (WorkStation.isLeased(getEntity())) {
            ci.cancel();
        }
    }
}
