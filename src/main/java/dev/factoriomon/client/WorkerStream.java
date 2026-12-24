package dev.factoriomon.client;

import com.cobblemon.mod.common.client.entity.PokemonClientDelegate;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.simibubi.create.content.fluids.FluidFX;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

/** 1.2.1 (PLAN_120 6): fire and water from the leader of a crew to its block. Particles only, they touch nothing. */
public final class WorkerStream {
    /** Where Cobblemon's models let attacks come from, the best first. */
    private static final String[] MUZZLES = {"special", "mouth"};
    /** A point farther from the Pokémon than this many widths was not updated: it is not being drawn. */
    private static final double REACH = 2.5;

    private WorkerStream() {
    }

    public static void fire(PokemonEntity leader, BlockPos block, HeatLevel heat) {
        if (!heat.isAtLeast(HeatLevel.SMOULDERING)) {
            return;
        }
        RandomSource random = leader.getRandom();
        boolean burning = heat.isAtLeast(HeatLevel.KINDLED);
        if (!burning && random.nextInt(3) != 0) {
            return;
        }
        ParticleOptions flame = heat == HeatLevel.SEETHING ? ParticleTypes.SOUL_FIRE_FLAME : burning ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME;
        Vec3 from = muzzle(leader, random);
        Vec3 way = target(leader, block).subtract(from);
        for (int i = burning ? 2 : 1; i > 0; i--) {
            // A flame slows down: it covers about 14 times its first step
            shoot(leader, flame, from.add(way.scale(random.nextDouble() * 0.3)), way.scale(1 / 14.0), 0.012);
        }
    }

    public static void water(PokemonEntity leader, BlockPos block, boolean fed) {
        RandomSource random = leader.getRandom();
        if (!fed && random.nextBoolean()) {
            return;
        }
        Vec3 from = muzzle(leader, random);
        Vec3 target = target(leader, block);
        Vec3 way = target.subtract(from);
        // Six ticks to get there; the lift makes up for the fall
        Vec3 speed = way.scale(1 / 6.0).add(0, 0.12, 0);
        ParticleOptions drop = FluidFX.getFluidParticle(new FluidStack(Fluids.WATER, 1000));
        for (int i = 0; i < 4; i++) {
            shoot(leader, drop, from.add(speed.scale(random.nextDouble())), speed, 0.015);
        }
        if (random.nextInt(3) == 0) {
            shoot(leader, ParticleTypes.SPLASH, target, Vec3.ZERO, 0.02);
        }
    }

    private static void shoot(PokemonEntity leader, ParticleOptions particle, Vec3 from, Vec3 speed, double spread) {
        RandomSource random = leader.getRandom();
        leader.level().addParticle(particle, from.x, from.y, from.z, speed.x + random.nextGaussian() * spread,
                speed.y + random.nextGaussian() * spread, speed.z + random.nextGaussian() * spread);
    }

    /** The side of the block that the Pokémon looks at. */
    private static Vec3 target(PokemonEntity leader, BlockPos block) {
        Vec3 look = Vec3.directionFromRotation(0, leader.yBodyRot);
        return block.getCenter().subtract(look.scale(0.5));
    }

    private static Vec3 muzzle(PokemonEntity leader, RandomSource random) {
        if (leader.getDelegate() instanceof PokemonClientDelegate model) {
            for (String name : MUZZLES) {
                List<String> points = model.getMatchingLocators(name);
                if (!points.isEmpty()) {
                    var point = model.getLocatorStates().get(points.get(random.nextInt(points.size())));
                    if (point != null && point.getOrigin().distanceTo(leader.position()) < 1 + REACH * leader.getBbWidth()) {
                        return point.getOrigin();
                    }
                }
            }
        }
        return leader.position().add(0, leader.getEyeHeight() * 0.85, 0)
                .add(Vec3.directionFromRotation(0, leader.yBodyRot).scale(leader.getBbWidth() / 2));
    }
}
