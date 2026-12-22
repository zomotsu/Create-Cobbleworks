package dev.factoriomon.mixin;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import dev.factoriomon.automation.CobbleHarvest;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin on Create's harvester (the other one, {@link FanFiringMixin}, is on the fan processing types). Create 6.0.10 has no API for what a harvester does with
 * a block: the behaviour is registered once on the harvester block and the crop checks are hard-coded.
 * <ul>
 * <li>{@code visitNewPosition}: Cobblemon crops are handled by {@link CobbleHarvest} before Create looks at the
 * block; every other block goes on to Create unchanged. Drops go through Create's own {@code collectOrDropItem}
 * (contraption storage first, as Create's config says).</li>
 * <li>{@code isValidOther}: also asked by {@code ContraptionCollider} whether a harvester may move into a block that
 * has a collision box. Apricorns have one, so pistons, bearings and pulleys stopped in front of every apricorn and
 * never reached it. They may pass now, and tumblestone (1.1.0) too; whether one is picked is still decided by {@link CobbleHarvest}.</li>
 * </ul>
 */
@Mixin(value = HarvesterMovementBehaviour.class, remap = false)
public abstract class HarvesterMovementBehaviourMixin {
    @Inject(method = "visitNewPosition", at = @At("HEAD"), cancellable = true, require = 1)
    private void factoriomon$cobblemonCrops(MovementContext context, BlockPos pos, CallbackInfo ci) {
        MovementBehaviour self = (MovementBehaviour) this;
        if (CobbleHarvest.visit(context.world, pos, stack -> self.collectOrDropItem(context, stack))) {
            ci.cancel();
        }
    }

    @Inject(method = "isValidOther", at = @At("HEAD"), cancellable = true, require = 1)
    private void factoriomon$passThroughApricorns(Level world, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (CobbleHarvest.passesThrough(state)) {
            cir.setReturnValue(true);
        }
    }
}
