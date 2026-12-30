package dev.factoriomon.radar;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.spawning.SpawnCause;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.position.AreaSpawnablePosition;
import com.cobblemon.mod.common.api.spawning.position.calculators.SpawnablePositionCalculator;
import com.cobblemon.mod.common.api.spawning.selection.FlatSpawnablePositionWeightedSelector;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.api.spawning.spawner.SpawningZoneInput;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import dev.factoriomon.radar.RadarData.Spawn;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Who of the rare kinds can appear in the 3 by 3 chunks around a player right now, and how often. It asks Cobblemon
 * the same as /checkspawn does: the places of the area at the height of the player, and the conditions of every spawn
 * there (biome, time, weather, light, blocks). The chance is the share among everything that appears there, so it also
 * counts how rarely the bucket of the spawn is picked. A little per tick, so the server does not notice it.
 */
public final class RadarSpawns {
    public static final int CHUNKS = 9;

    private record Rare(ResourceLocation species, int rarity) {}

    private final ServerPlayer player;
    private final PlayerSpawner spawner;
    private final ChunkPos center;
    private final int y;
    private final Map<SpawnDetail, Rare> candidates = new IdentityHashMap<>();
    private final Map<Rare, Double> found = new LinkedHashMap<>();
    /** Added up over the chunks: how often anything at all appears. */
    private double anything;
    private int step;

    // The chunk being looked at.
    private List<AreaSpawnablePosition> places;
    private final Set<ResourceLocation> biomes = new HashSet<>();
    private final Map<String, Double> buckets = new HashMap<>();
    private final ArrayDeque<String> left = new ArrayDeque<>();

    public RadarSpawns(ServerPlayer player, int mask) {
        this.player = player;
        center = player.chunkPosition();
        y = Mth.ceil(player.getY() - height() / 2f);
        spawner = PlayerExtensionsKt.getSpawner(player);
        for (SpawnDetail detail : spawner.getSpawnPool().getDetails()) {
            if (!(detail instanceof PokemonSpawnDetail pokemon) || !spawner.getBuckets().containsKey(detail.getBucket())) continue;
            String name = pokemon.getPokemon().getSpecies();
            ResourceLocation id = name == null ? null : name.contains(":") ? ResourceLocation.tryParse(name) : ResourceLocation.tryBuild("cobblemon", name);
            var species = id == null ? null : PokemonSpecies.getByIdentifier(id);
            if (species == null) continue;
            int rarity = RadarRules.rarity(id.getPath(), new HashSet<>(species.getLabels()), false);
            if ((rarity & mask & RadarRules.RARE) != 0) candidates.put(detail, new Rare(id, rarity));
        }
    }

    /** Whether wild Pokémon appear in the world of the player at all. */
    public static boolean possible(ServerPlayer player) {
        var config = Cobblemon.INSTANCE.getConfig();
        return config.getEnableSpawning() && !config.getWorldSpawningBlocklist().contains(player.level().dimension().location());
    }

    /** Whether anybody of the chosen kinds is in the spawn pool. Plain Cobblemon has none. */
    public boolean anybody() { return !candidates.isEmpty(); }

    private static int height() { return Cobblemon.INSTANCE.getConfig().getSpawningZoneHeight(); }

    /** How many chunks are done. */
    public int step() { return step; }

    /** Does the next piece: the places of a chunk, or one bucket in them. True when nothing is left. */
    public boolean advance() {
        if (step >= CHUNKS) return true;
        if (places == null) enter(new ChunkPos(center.x + step % 3 - 1, center.z + step / 3 - 1));
        else count(left.removeFirst());
        if (left.isEmpty()) {
            places = null;
            step++;
        }
        return step >= CHUNKS;
    }

    private void enter(ChunkPos chunk) {
        var level = player.serverLevel();
        int bottom = Math.max(y, level.getMinBuildHeight()), top = Math.min(y + height(), level.getMaxBuildHeight());
        if (candidates.isEmpty() || top <= bottom || level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null) return;
        var zone = spawner.getGenerator().generate(spawner, new SpawningZoneInput(new SpawnCause(spawner, player), level,
                chunk.getMinBlockX(), bottom, chunk.getMinBlockZ(), 16, top - bottom, 16));
        places = spawner.getResolver().resolve(spawner, SpawnablePositionCalculator.Companion.getPrioritizedAreaCalculators(), zone);
        if (places.isEmpty()) return;
        biomes.clear();
        for (var place : places) biomes.add(place.getBiomeName());
        // The same as Spawner.chooseBucket.
        Map<String, Float> weights = new HashMap<>(spawner.getBuckets());
        spawner.getInfluences().forEach(influence -> influence.affectBucketWeights(weights));
        zone.getUnconditionalInfluences().forEach(influence -> influence.affectBucketWeights(weights));
        weights.keySet().retainAll(spawner.getSpawnPool().getBuckets());
        double sum = 0;
        for (float weight : weights.values()) sum += Math.max(0, weight);
        buckets.clear();
        for (var bucket : weights.entrySet()) {
            if (bucket.getValue() <= 0) continue;
            buckets.put(bucket.getKey(), bucket.getValue() / sum);
            left.add(bucket.getKey());
        }
    }

    private void count(String bucket) {
        double share = buckets.get(bucket);
        if (candidates.keySet().stream().noneMatch(detail -> detail.getBucket().equals(bucket)
                && biomes.stream().anyMatch(detail.getValidBiomes()::contains) && places.stream().anyMatch(detail::isSatisfiedBy))) {
            for (var place : places) {
                if (!spawner.getMatchingSpawns(bucket, place).isEmpty()) {
                    anything += share;
                    return;
                }
            }
            return;
        }
        Map<SpawnDetail, Double> chances = chances(bucket);
        if (chances.isEmpty()) return;
        anything += share;
        chances.forEach((detail, chance) -> {
            Rare rare = candidates.get(detail);
            if (rare != null && chance > 0) found.merge(rare, share * chance, Double::sum);
        });
    }

    /** The chance of every spawn when this bucket is picked, by the rules of Cobblemon's own selector. */
    private Map<SpawnDetail, Double> chances(String bucket) {
        Map<SpawnDetail, Double> chances = new IdentityHashMap<>();
        if (!(spawner.getSelector() instanceof FlatSpawnablePositionWeightedSelector selector)) {
            // An addon chooses in its own way, and tells the chances itself.
            spawner.getSelector().getProbabilities(spawner, bucket, places).forEach((detail, percent) -> chances.put(detail, percent / 100.0));
            return chances;
        }
        var types = selector.getSelectionData(spawner, places).getDataForBucket(bucket);
        double all = 0;
        for (var type : types.entrySet()) all += type.getKey().getWeight() * type.getValue().getSize();
        if (all <= 0) return chances;
        for (var type : types.entrySet()) {
            double share = type.getKey().getWeight() * type.getValue().getSize() / all, percents = type.getValue().getPercentSum() / 100.0, sum = 0;
            if (percents > 1) continue;
            var spawns = type.getValue().getSpawnToSpawnablePosition();
            for (var spawn : spawns.values()) sum += spawn.getHighestWeight();
            for (var spawn : spawns.entrySet()) {
                double chance = Math.max(0, spawn.getKey().getPercentage()) / 100.0;
                if (sum > 0) chance += (1 - percents) * spawn.getValue().getHighestWeight() / sum;
                chances.merge(spawn.getKey(), share * chance, Double::sum);
            }
        }
        return chances;
    }

    /** The most frequent first. */
    public List<Spawn> found() {
        List<Spawn> list = new ArrayList<>();
        found.forEach((rare, chance) -> list.add(new Spawn(rare.species, rare.rarity, (float) (100 * chance / anything))));
        list.sort(Comparator.<Spawn>comparingDouble(s -> -s.percent()).thenComparing(s -> s.species().getPath()));
        return list.subList(0, Math.min(512, list.size()));
    }
}
