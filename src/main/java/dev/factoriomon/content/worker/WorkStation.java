package dev.factoriomon.content.worker;

import com.cobblemon.mod.common.entity.PoseType;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import dev.factoriomon.config.FmConfig;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 1.2.0 (PLAN_120): the place where a Pokémon is seen at work. The Pokémon is only on lease: the block renews the
 * lease every tick, and a lease that nobody renews runs out. So a broken or unloaded block, a recall or a crash need no
 * clean-up, and nothing of it is ever written into the Pokémon.
 */
public final class WorkStation {
    /** Ticks a lease lasts without being renewed. */
    public static final int LEASE = 3;
    public static final float RUN = 0.9f;
    public static final float WALK = 0.4f;

    /** What {@code PokemonEntityMixin} gives every Pokémon. Kept in memory only. */
    public interface Worker {
        /** Server: this Pokémon stands at a station until then (game time). */
        void factoriomon$lease(long until);

        boolean factoriomon$isLeased();

        /** Client: walk on the spot with that stride until then (game time). */
        void factoriomon$stride(float stride, long until);
    }

    /** The farthest a Pokémon has got from its place within one tick, before it was put back; for the tests. */
    private double maxDrift;
    @Nullable
    private PokemonEntity held;

    @Nullable
    public PokemonEntity held() {
        return held;
    }

    public double maxDrift() {
        return maxDrift;
    }

    public static boolean isLeased(PokemonEntity pokemon) {
        return ((Worker) pokemon).factoriomon$isLeased();
    }

    /** Whether it can be shown. One that cannot still works, just out of sight. */
    public static boolean canHold(PokemonEntity pokemon, Vec3 place) {
        return canHold(pokemon, place, FmConfig.workers().treadmillMaxWidth());
    }

    public static boolean canHold(PokemonEntity pokemon, Vec3 place, double maxWidth) {
        return pokemon.isAlive() && !pokemon.isRemoved() && pokemon.getBattleId() == null && !pokemon.isBusy() && !pokemon.isPassenger()
                && !pokemon.isVehicle() && pokemon.getBbWidth() <= maxWidth && pokemon.getTethering() != null
                && pokemon.getTethering().getBox().contains(place);
    }

    /** Every server tick, after the entities. Null lets go. Returns whether the Pokémon shown is another one than before. */
    public boolean hold(@Nullable PokemonEntity pokemon, Vec3 place, float yaw) {
        return hold(pokemon, place, yaw, PoseType.WALK, FmConfig.workers().treadmillMaxWidth());
    }

    public boolean hold(@Nullable PokemonEntity pokemon, Vec3 place, float yaw, PoseType pose, double maxWidth) {
        PokemonEntity next = pokemon != null && canHold(pokemon, place, maxWidth) ? pokemon : null;
        boolean changed = next != held;
        held = next;
        if (next == null) {
            return changed;
        }
        if (!changed) {
            maxDrift = Math.max(maxDrift, next.position().distanceTo(place));
        }
        next.getNavigation().stop();
        next.setDeltaMovement(Vec3.ZERO);
        next.setPos(place);
        next.setOnGround(true);
        next.fallDistance = 0;
        next.setYRot(yaw);
        next.setYBodyRot(yaw);
        next.setYHeadRot(yaw);
        ((Worker) next).factoriomon$lease(next.level().getGameTime() + LEASE);
        if (next.getEntityData().get(PokemonEntity.Companion.getPOSE_TYPE()) != pose) {
            next.getEntityData().set(PokemonEntity.Companion.getPOSE_TYPE(), pose);
        }
        return changed;
    }
}
