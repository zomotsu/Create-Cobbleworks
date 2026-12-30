package dev.factoriomon.mixin;

import dev.factoriomon.client.RadarScreen;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The map of the radar covers the whole window. Drawing the world behind it only cost frames. */
@Mixin(GameRenderer.class)
public abstract class RadarHidesWorldMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"), cancellable = true)
    private void factoriomon$mapInsteadOfWorld(DeltaTracker delta, CallbackInfo ci) {
        if (RadarScreen.coversWorld()) ci.cancel();
    }
}
