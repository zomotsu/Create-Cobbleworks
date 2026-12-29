package dev.factoriomon.mixin;

import dev.factoriomon.client.FmClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class RadarBlockUpdateMixin {
    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void factoriomon$invalidateRadar(BlockPos pos, BlockState before, BlockState after, int flags, CallbackInfo ci) {
        if (before != after) FmClient.radarBlockChanged(pos);
    }
}
