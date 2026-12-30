package dev.factoriomon.test;

import com.cobblemon.mod.common.api.spawning.CobblemonSpawnPools;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import dev.factoriomon.config.MapRange;
import dev.factoriomon.radar.RadarSpawns;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** 1.7.0: who can appear around the player, from the live spawn pool. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class RadarSpawnsGameTests {
    /** A pool with one spawn of each: rare and possible, rare in another biome, ordinary and possible. */
    @GameTest(template = "empty")
    public static void whoCanAppear(GameTestHelper h) {
        ServerPlayer player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        var at = h.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) h.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
        var spawner = PlayerExtensionsKt.getSpawner(player);
        var pool = spawner.getSpawnPool();
        List<SpawnDetail> details = pool.getDetails();
        List<SpawnDetail> before = new ArrayList<>(details);
        var here = h.getLevel().getBiome(at).unwrapKey().orElseThrow().location();
        try {
            var ours = List.of(detail("mewtwo", here), detail("mew", here),
                    detail("nihilego", net.minecraft.resources.ResourceLocation.parse("minecraft:the_end")), detail("pidgey", here));
            details.clear();
            details.addAll(ours);
            ours.get(3).setWeight(6);
            pool.precalculate();
            h.assertTrue(species(player, 15).equals(List.of("mew", "mewtwo")), "All kinds: " + species(player, 15));
            // One bucket, weights 1, 1 and 6: one of eight.
            for (var spawn : search(player, 15).found()) h.assertTrue(Math.abs(spawn.percent() - 12.5f) < 0.01f, "Chance: " + spawn);
            h.assertTrue(species(player, 2).equals(List.of("mew")), "Only mythical: " + species(player, 2));
            h.assertTrue(new RadarSpawns(player, 4).anybody() && !new RadarSpawns(player, 8).anybody(), "Kinds of the pool");
            h.assertTrue(species(player, 12).isEmpty(), "Ultra Beasts and Paradox: " + species(player, 12));
        } finally {
            details.clear();
            details.addAll(before);
            pool.precalculate();
        }
        h.succeed();
    }

    /** The real pool and 200 rare spawns that wait for a storm: every step is short enough for one tick. */
    @GameTest(template = "empty")
    public static void searchIsCheap(GameTestHelper h) {
        ServerPlayer player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        var at = h.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        List<SpawnDetail> details = PlayerExtensionsKt.getSpawner(player).getSpawnPool().getDetails();
        List<SpawnDetail> rare = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            var detail = detail("mewtwo", h.getLevel().getBiome(at).unwrapKey().orElseThrow().location());
            var storm = new com.cobblemon.mod.common.api.spawning.condition.GroundedSpawningCondition();
            storm.setThundering(true);
            detail.getConditions().add(storm);
            rare.add(detail);
        }
        for (int x = -8; x < 9; x++) for (int z = -8; z < 9; z++) h.getLevel().setBlockAndUpdate(at.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
        details.addAll(rare);
        PlayerExtensionsKt.getSpawner(player).getSpawnPool().precalculate();
        long began = System.nanoTime();
        var search = new RadarSpawns(player, 15);
        double first = (System.nanoTime() - began) / 1e6, longest = 0;
        int steps = 0;
        var pieces = new StringBuilder();
        for (boolean done = false; !done; steps++) {
            began = System.nanoTime();
            done = search.advance();
            longest = Math.max(longest, (System.nanoTime() - began) / 1e6);
            pieces.append(String.format(java.util.Locale.ROOT, "%.1f ", (System.nanoTime() - began) / 1e6));
        }
        details.removeAll(rare);
        PlayerExtensionsKt.getSpawner(player).getSpawnPool().precalculate();
        System.out.printf(java.util.Locale.ROOT, "[radar-test] list %.2f ms, longest chunk %.2f ms, pieces %s, found %s, pool %d%n", first, longest, pieces, search.found(),
                CobblemonSpawnPools.WORLD_SPAWN_POOL.getDetails().size());
        h.assertTrue(steps >= RadarSpawns.CHUNKS && longest < 40, "Steps " + steps + ", " + longest + " ms");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void mapRange(GameTestHelper h) {
        h.assertTrue(MapRange.FULL.chunks(18) == 18 && MapRange.HALF.chunks(18) == 9 && MapRange.HALF.chunks(5) == 3
                && MapRange.QUARTER.chunks(2) == 2 && MapRange.FULL.chunks(64) == 32, "Chunks of the map");
        h.succeed();
    }

    private static List<String> species(ServerPlayer player, int mask) {
        return search(player, mask).found().stream().map(s -> s.species().getPath()).toList();
    }

    private static RadarSpawns search(ServerPlayer player, int mask) {
        var search = new RadarSpawns(player, mask);
        while (!search.advance()) {
            // the next piece
        }
        return search;
    }

    private static SpawnDetail detail(String species, net.minecraft.resources.ResourceLocation biome) {
        var like = CobblemonSpawnPools.WORLD_SPAWN_POOL.getDetails().stream().filter(d -> d instanceof PokemonSpawnDetail).findFirst().orElseThrow();
        var detail = new PokemonSpawnDetail();
        detail.setId("radar-test-" + species);
        detail.setBucket(like.getBucket());
        detail.setSpawnablePositionType(com.cobblemon.mod.common.api.spawning.position.SpawnablePosition.Companion.getByName("grounded"));
        detail.setPokemon(com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse(species));
        detail.setWeight(1);
        detail.getValidBiomes().add(biome);
        return detail;
    }
}
