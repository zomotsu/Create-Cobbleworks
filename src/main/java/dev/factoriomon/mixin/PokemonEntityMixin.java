package dev.factoriomon.mixin;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import dev.factoriomon.content.worker.WorkStation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.ShoulderRidingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** PROTOTYPE (PLAN_120 9): the lease of a Pokémon at a {@link WorkStation}, and its steps on the spot. */
@Mixin(PokemonEntity.class)
public abstract class PokemonEntityMixin extends ShoulderRidingEntity implements WorkStation.Worker {
    @Unique
    private long factoriomon$leasedUntil = Long.MIN_VALUE;
    @Unique
    private long factoriomon$strideUntil = Long.MIN_VALUE;
    @Unique
    private float factoriomon$stride;

    private PokemonEntityMixin(EntityType<? extends ShoulderRidingEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public void factoriomon$lease(long until) {
        factoriomon$leasedUntil = until;
    }

    @Override
    public boolean factoriomon$isLeased() {
        return level().getGameTime() <= factoriomon$leasedUntil;
    }

    @Override
    public void factoriomon$stride(float stride, long until) {
        factoriomon$stride = stride;
        factoriomon$strideUntil = until;
    }

    /** Vanilla takes the way covered in this tick, four times over; on the spot that is nothing. */
    @Override
    protected void updateWalkAnimation(float distance) {
        super.updateWalkAnimation(level().isClientSide && level().getGameTime() <= factoriomon$strideUntil ? factoriomon$stride / 4 : distance);
    }
}
