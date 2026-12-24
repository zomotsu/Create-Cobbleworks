package dev.factoriomon.test;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.block.PastureBlock;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.cobblemon.mod.common.entity.PoseType;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import com.tterrag.registrate.util.entry.BlockEntry;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.WorkStation;
import dev.factoriomon.content.worker.WorkerBlockEntity;
import dev.factoriomon.content.worker.WorkerCrew;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** 1.2.1 (PLAN_120 6): the first of a crew stands at the Poké Hearth or the Poké Spring. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class LeaderGameTests {
    private static final int SETTLE = PokeDynamoGameTests.SETTLE;
    private static final BlockPos SITE = PokeDynamoGameTests.PASTURE.east();

    private LeaderGameTests() {
    }

    private record Scene(PokemonPastureBlockEntity pasture, WorkerBlockEntity site, Pokemon pokemon, ServerPlayer owner) {
        PokemonEntity entity() {
            return pokemon.getEntity();
        }
    }

    private static Scene scene(GameTestHelper h, BlockEntry<?> block, String properties) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 4, 1, 4)) {
            h.setBlock(pos, Blocks.STONE);
        }
        var bottom = CobblemonBlocks.PASTURE.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false);
        h.setBlock(PokeDynamoGameTests.PASTURE, bottom);
        h.setBlock(PokeDynamoGameTests.PASTURE.above(), bottom.setValue(PastureBlock.Companion.getPART(), PastureBlock.PasturePart.TOP));
        PokemonPastureBlockEntity pasture = (PokemonPastureBlockEntity) h.getBlockEntity(PokeDynamoGameTests.PASTURE);
        h.setBlock(SITE, block.getDefaultState());
        WorkerBlockEntity site = (WorkerBlockEntity) h.getBlockEntity(SITE);
        ServerPlayer player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "Tamer"));
        player.moveTo(h.absolutePos(PokeDynamoGameTests.PASTURE.above()).getCenter());
        Pokemon pokemon = PokemonProperties.Companion.parse(properties).create();
        h.assertTrue(Cobblemon.INSTANCE.getStorage().getPC(player).add(pokemon), "the PC refused the Pokémon");
        h.assertTrue(pasture.tether(player, pokemon, Direction.NORTH), "tether() refused");
        return new Scene(pasture, site, pokemon, player);
    }

    private static PoseType pose(PokemonEntity entity) {
        return entity.getEntityData().get(PokemonEntity.Companion.getPOSE_TYPE());
    }

    /** At that side of the block, looking at it, outside of it. */
    private static void stands(GameTestHelper h, Scene s, Direction side) {
        PokemonEntity entity = s.entity();
        h.assertTrue(entity != null && s.site.station().held() == entity, "not held: " + (entity == null ? "no entity" : entity.position()));
        Vec3 off = entity.position().subtract(Vec3.atBottomCenterOf(h.absolutePos(SITE)));
        double out = off.x * side.getStepX() + off.z * side.getStepZ();
        h.assertTrue(Math.abs(off.length() - out) < 0.01, "not straight at the " + side + " side: " + off);
        h.assertTrue(out - entity.getBbWidth() / 2 > 0.5, "inside the block: " + off);
        h.assertTrue(Math.abs(Mth.wrapDegrees(entity.getYRot() - side.getOpposite().toYRot())) < 0.01, "looks to " + entity.getYRot());
        h.assertTrue(pose(entity) == PoseType.STAND && WorkStation.isLeased(entity), "pose " + pose(entity));
    }

    /** One that strolls about may be out of the world for a moment; that is not held either. */
    private static boolean isHeld(Scene s) {
        return s.site.station().held() != null || s.entity() != null && WorkStation.isLeased(s.entity());
    }

    private static void outOfSight(GameTestHelper h, Scene s, String why) {
        h.assertTrue(!isHeld(s), why + ": still held");
        h.assertTrue(s.site.crew().power() > 0, why + ": no power");
    }

    private static void standsAndLetsGo(GameTestHelper h, BlockEntry<?> block, String properties) {
        Scene s = scene(h, block, properties);
        PokemonEntity[] entity = new PokemonEntity[1];
        var sequence = h.startSequence().thenIdle(SETTLE);
        for (int i = 0; i < 60; i++) {
            sequence.thenIdle(1).thenExecute(() -> stands(h, s, Direction.EAST));
        }
        sequence.thenExecute(() -> {
                    entity[0] = s.entity();
                    h.assertTrue(s.site.crew().power() > 0, "no power");
                    h.setBlock(SITE.above(), Blocks.REDSTONE_BLOCK);
                })
                .thenIdle(WorkStation.LEASE + 3).thenExecute(() -> {
                    h.assertTrue(s.site.station().held() == null && !WorkStation.isLeased(entity[0]), "held during the break");
                    s.pasture.onBroken();
                }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void standsAtTheHearth(GameTestHelper h) {
        standsAndLetsGo(h, FmBlocks.POKE_HEARTH, "charmeleon level=50");
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void standsAtTheSpring(GameTestHelper h) {
        standsAndLetsGo(h, FmBlocks.POKE_SPRING, "squirtle level=50");
    }

    /** It takes another side, or works out of sight when all of them are built up, and comes back. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void needsRoom(GameTestHelper h) {
        Scene s = scene(h, FmBlocks.POKE_HEARTH, "charmander level=50");
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    stands(h, s, Direction.EAST);
                    h.setBlock(SITE.east(), Blocks.STONE);
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    stands(h, s, Direction.SOUTH);
                    h.setBlock(SITE.south(), Blocks.STONE);
                    h.setBlock(SITE.north(), Blocks.STONE);
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    outOfSight(h, s, "built up");
                    h.setBlock(SITE.east(), Blocks.AIR);
                    h.setBlock(SITE.east().below(), Blocks.AIR);
                    h.setBlock(SITE.east(2).below(), Blocks.AIR);
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    outOfSight(h, s, "no ground");
                    h.setBlock(SITE.east(2).below(), Blocks.STONE);
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    stands(h, s, Direction.EAST);
                    s.pasture.onBroken();
                }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void swimmersWorkOutOfSight(GameTestHelper h) {
        Scene s = scene(h, FmBlocks.POKE_SPRING, "tentacool level=50");
        h.startSequence().thenIdle(SETTLE).thenExecute(() -> {
            outOfSight(h, s, "a swimmer");
            s.pasture.onBroken();
        }).thenSucceed();
    }

    /** Cobblemon lets nobody challenge a Pokémon with an owner, so no battle can start with one at work. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void nobodyCanChallengeIt(GameTestHelper h) {
        Scene s = scene(h, FmBlocks.POKE_HEARTH, "charmander level=50");
        ServerPlayer other = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "Rival"));
        h.startSequence().thenIdle(SETTLE).thenExecute(() -> {
            stands(h, s, Direction.EAST);
            h.assertTrue(!s.entity().canBattle(other) && !s.entity().canBattle(s.owner), "it can be challenged");
            s.pasture.onBroken();
        }).thenSucceed();
    }

    /** The setting is for everybody: a batch of its own. */
    @GameTest(template = "empty", batch = "leaders_visible", timeoutTicks = 400)
    public static void leaderCanBeHidden(GameTestHelper h) {
        FmConfig.SERVER.workersVisible.set(false);
        Scene s = scene(h, FmBlocks.POKE_HEARTH, "charmander level=50");
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    boolean held = isHeld(s);
                    int power = s.site.crew().power();
                    FmConfig.SERVER.workersVisible.set(true);
                    h.assertTrue(!held && power > 0, "held " + held + " at power " + power);
                })
                .thenIdle(WorkerCrew.CHECK_TICKS + 2).thenExecute(() -> {
                    stands(h, s, Direction.EAST);
                    s.pasture.onBroken();
                }).thenSucceed();
    }

    /** The dearest case of the search: no room at any side. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void lookingForRoomIsCheap(GameTestHelper h) {
        Scene s = scene(h, FmBlocks.POKE_HEARTH, "charmander level=50");
        for (Direction side : new Direction[]{Direction.EAST, Direction.SOUTH, Direction.NORTH}) {
            h.setBlock(SITE.relative(side), Blocks.STONE);
        }
        h.startSequence().thenIdle(SETTLE).thenExecute(() -> {
            outOfSight(h, s, "built up");
            for (int i = 0; i < 5000; i++) {
                s.site.crew().findPost();
            }
            long start = System.nanoTime();
            for (int i = 0; i < 5000; i++) {
                s.site.crew().findPost();
            }
            double find = (System.nanoTime() - start) / 5000 / 1000.0;
            // Each of 40 blocks looks once in 40 ticks
            LogUtils.getLogger().info("[LeaderPost] look {} us, also per tick for 40 blocks", find);
            h.assertTrue(find < 100, "a look takes " + find + " us");
            s.pasture.onBroken();
        }).thenSucceed();
    }
}
