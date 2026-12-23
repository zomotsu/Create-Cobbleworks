package dev.factoriomon.test;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.block.PastureBlock;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.cobblemon.mod.common.entity.PoseType;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import dev.factoriomon.content.worker.PokeDynamoBlockEntity;
import dev.factoriomon.content.worker.WorkStation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;
import java.util.function.Consumer;

/** PROTOTYPE (PLAN_120 9): questions 1, 3 and 5, a Pokémon of the Pasture held at a {@link WorkStation}. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class WorkStationGameTests {
    private static final int SETTLE = PokeDynamoGameTests.SETTLE;

    private WorkStationGameTests() {
    }

    private record Scene(PokemonPastureBlockEntity pasture, PokeDynamoBlockEntity dynamo, Pokemon pokemon) {
        PokemonEntity entity() {
            return pokemon.getEntity();
        }
    }

    private static Scene scene(GameTestHelper h, String properties) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 4, 1, 4)) {
            h.setBlock(pos, Blocks.STONE);
        }
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        h.setBlock(PokeDynamoGameTests.PASTURE.above(), CobblemonBlocks.PASTURE.defaultBlockState()
                .setValue(PastureBlock.Companion.getPART(), PastureBlock.PasturePart.TOP));
        PokeDynamoBlockEntity dynamo = PokeDynamoGameTests.dynamo(h, Direction.EAST);
        ServerPlayer player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "Tamer"));
        player.moveTo(h.absolutePos(PokeDynamoGameTests.PASTURE.above()).getCenter());
        Pokemon pokemon = PokemonProperties.Companion.parse(properties).create();
        h.assertTrue(Cobblemon.INSTANCE.getStorage().getPC(player).add(pokemon), "the PC refused the Pokémon");
        h.assertTrue(pasture.tether(player, pokemon, Direction.NORTH), "tether() refused");
        return new Scene(pasture, dynamo, pokemon);
    }

    private static PoseType pose(PokemonEntity entity) {
        return entity.getEntityData().get(PokemonEntity.Companion.getPOSE_TYPE());
    }

    private static void held(GameTestHelper h, Scene s) {
        PokemonEntity entity = s.entity();
        h.assertTrue(entity != null, "no entity");
        h.assertTrue(s.dynamo.station().held() == entity, "not held; at " + entity.position() + ", tether " + entity.getTethering());
        double off = entity.position().distanceTo(s.dynamo.stationPlace());
        h.assertTrue(off < 0.001, "off its place by " + off);
        h.assertTrue(pose(entity) == PoseType.WALK && WorkStation.isLeased(entity), "pose " + pose(entity));
    }

    /** Cobblemon decides the pose again: it walks only while it moves. */
    private static void free(GameTestHelper h, PokemonEntity entity) {
        h.assertTrue(!WorkStation.isLeased(entity), "still leased");
        boolean moving = entity.getEntityData().get(PokemonEntity.Companion.getMOVING());
        h.assertTrue(moving || pose(entity) != PoseType.WALK, "stuck in " + pose(entity) + " without moving");
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void holdsItsPlace(GameTestHelper h) {
        Scene s = scene(h, "machamp level=50");
        var sequence = h.startSequence().thenIdle(SETTLE);
        for (int i = 0; i < 300; i++) {
            sequence.thenIdle(1).thenExecute(() -> held(h, s));
        }
        sequence.thenExecute(() -> {
            LogUtils.getLogger().info("[WorkStation] largest drift within a tick: {}", s.dynamo.station().maxDrift());
            h.assertTrue(s.pasture.getTetheredPokemon().size() == 1, "the Pasture let it go");
            h.assertTrue(s.dynamo.totalStress() == 250, "SU " + s.dynamo.totalStress());
            s.pasture.onBroken();
        }).thenSucceed();
    }

    private static void release(GameTestHelper h, Consumer<Scene> how) {
        Scene s = scene(h, "machamp level=50");
        PokemonEntity[] entity = new PokemonEntity[1];
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    held(h, s);
                    entity[0] = s.entity();
                    how.accept(s);
                })
                .thenIdle(WorkStation.LEASE + 3).thenExecute(() -> free(h, entity[0]))
                .thenIdle(60).thenExecute(() -> {
                    free(h, entity[0]);
                    s.pasture.onBroken();
                }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void freeWhenTheBlockIsBroken(GameTestHelper h) {
        release(h, s -> h.setBlock(PokeDynamoGameTests.PASTURE.east(), Blocks.AIR));
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void freeOnRedstone(GameTestHelper h) {
        release(h, s -> h.setBlock(PokeDynamoGameTests.PASTURE.east().south(), Blocks.REDSTONE_BLOCK));
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void freeInBattle(GameTestHelper h) {
        // Every tick: Cobblemon clears the id of a battle that it does not know
        Scene s = scene(h, "machamp level=50");
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    held(h, s);
                    s.entity().setBattleId(UUID.randomUUID());
                    h.assertTrue(!WorkStation.canHold(s.entity(), s.dynamo.stationPlace()), "a fighter can be held");
                    s.entity().setBattleId(null);
                    s.pasture.onBroken();
                }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void recallLetsGo(GameTestHelper h) {
        Scene s = scene(h, "machamp level=50");
        PokemonEntity[] entity = new PokemonEntity[1];
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    held(h, s);
                    entity[0] = s.entity();
                    s.pasture.releasePokemon(s.pokemon.getUuid());
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    h.assertTrue(entity[0].isRemoved(), "the recalled Pokémon is still in the world");
                    h.assertTrue(s.dynamo.station().held() == null && s.dynamo.totalStress() == 0, "still at work: " + s.dynamo.totalStress());
                }).thenSucceed();
    }

    /** A crash is a save in the middle of the work and nothing after it. A wild one: Cobblemon removes a loaded copy with an owner. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void nothingIsSaved(GameTestHelper h) {
        Scene s = scene(h, "machamp level=50");
        PokemonEntity wild = new PokemonEntity(h.getLevel(), PokemonProperties.Companion.parse("machamp level=50").create(), CobblemonEntities.POKEMON);
        PokemonEntity copy = new PokemonEntity(h.getLevel(), PokemonProperties.Companion.parse("machamp level=50").create(), CobblemonEntities.POKEMON);
        wild.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3, 2, 3))));
        h.getLevel().addFreshEntity(wild);
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    held(h, s);
                    CompoundTag real = s.entity().saveWithoutId(new CompoundTag());
                    h.assertTrue(!real.contains("RecalculatePose"), "RecalculatePose was saved");
                    h.assertTrue(!real.toString().contains("factoriomon"), "our data in the entity");
                    s.pasture.onBroken();
                    ((WorkStation.Worker) wild).factoriomon$lease(h.getLevel().getGameTime() + 1000);
                    wild.getEntityData().set(PokemonEntity.Companion.getPOSE_TYPE(), PoseType.WALK);
                })
                .thenIdle(5).thenExecute(() -> {
                    h.assertTrue(WorkStation.isLeased(wild) && pose(wild) == PoseType.WALK, "the lease does not hold the pose: " + pose(wild));
                    copy.load(wild.saveWithoutId(new CompoundTag()));
                    copy.setUUID(UUID.randomUUID());
                    wild.discard();
                    h.assertTrue(h.getLevel().addFreshEntity(copy), "the copy was refused");
                })
                .thenIdle(10).thenExecute(() -> {
                    h.assertTrue(!copy.isRemoved(), "the copy is gone, the test proves nothing");
                    free(h, copy);
                    copy.discard();
                }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void tooWideWorksOutOfSight(GameTestHelper h) {
        Scene s = scene(h, "copperajah level=50");
        h.startSequence().thenIdle(SETTLE).thenExecute(() -> {
            h.assertTrue(s.dynamo.totalStress() > 0, "does not work");
            h.assertTrue(s.dynamo.station().held() == null, "shown at a width of " + s.entity().getBbWidth());
            s.pasture.onBroken();
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void holdingIsCheap(GameTestHelper h) {
        Scene s = scene(h, "machamp level=50");
        h.startSequence().thenIdle(SETTLE).thenExecute(() -> {
            held(h, s);
            Vec3 place = s.dynamo.stationPlace();
            WorkStation station = new WorkStation();
            for (int i = 0; i < 20000; i++) {
                station.hold(s.entity(), place, 0);
            }
            long start = System.nanoTime();
            for (int i = 0; i < 20000; i++) {
                station.hold(s.entity(), place, 0);
            }
            double hold = (System.nanoTime() - start) / 20000 / 1000.0;
            for (int i = 0; i < 5000; i++) {
                s.dynamo.crew().findVisible(place);
            }
            start = System.nanoTime();
            for (int i = 0; i < 5000; i++) {
                s.dynamo.crew().findVisible(place);
            }
            double find = (System.nanoTime() - start) / 5000 / 1000.0;
            double perTick = 40 * (hold + find / 40);
            LogUtils.getLogger().info("[WorkStation] hold {} us, look {} us; 40 stations: {} us per tick", hold, find, perTick);
            h.assertTrue(perTick < 200, "40 stations take " + perTick + " us");
            s.pasture.onBroken();
        }).thenSucceed();
    }
}
