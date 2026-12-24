package dev.factoriomon.content.worker;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** 1.2.1 (PLAN_120 6): where the leader of a crew stands and faces its block. */
public record LeaderPost(PokemonEntity leader, Vec3 place, float yaw) {
    /** Wider ones work out of sight. */
    public static final double MAX_WIDTH = 2.5;
    /** Between the block and the Pokémon: room for what it breathes, and for a head or cannons that stick out. */
    private static final double GAP = 0.6;
    private static final double GAP_PER_WIDTH = 0.45;

    /** Null when it has no room at any side. */
    @Nullable
    static LeaderPost find(PokemonEntity pokemon, BlockPos block, Direction first) {
        if (!WorkerCrew.walksOnLand(pokemon.getPokemon())) {
            return null;
        }
        for (Direction side : new Direction[]{first, first.getClockWise(), first.getCounterClockWise()}) {
            double out = 0.5 + GAP + pokemon.getBbWidth() * (GAP_PER_WIDTH + 0.5);
            Vec3 place = Vec3.atBottomCenterOf(block).add(side.getStepX() * out, 0, side.getStepZ() * out);
            if (WorkStation.canHold(pokemon, place, MAX_WIDTH) && hasRoom(pokemon, block, side, place)) {
                return new LeaderPost(pokemon, place, side.getOpposite().toYRot());
            }
        }
        return null;
    }

    /** Firm ground, nothing in the way up to the block, no water, and nobody else at work there. */
    private static boolean hasRoom(PokemonEntity pokemon, BlockPos block, Direction side, Vec3 place) {
        Level level = pokemon.level();
        BlockPos ground = BlockPos.containing(place).below();
        if (!level.isLoaded(ground) || !level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)) {
            return false;
        }
        AABB body = pokemon.getDimensions(pokemon.getPose()).makeBoundingBox(place).deflate(0.01);
        Vec3 face = Vec3.atBottomCenterOf(block).add(side.getStepX() * 0.51, 0.01, side.getStepZ() * 0.51);
        AABB lane = new AABB(face, new Vec3(place.x, block.getY() + 0.9, place.z))
                .inflate(side.getStepX() == 0 ? 0.25 : 0, 0, side.getStepZ() == 0 ? 0.25 : 0);
        return level.noCollision(pokemon, body) && level.noCollision(pokemon, lane) && !level.containsAnyLiquid(body)
                && level.getEntitiesOfClass(PokemonEntity.class, body, other -> other != pokemon && WorkStation.isLeased(other)).isEmpty();
    }
}
