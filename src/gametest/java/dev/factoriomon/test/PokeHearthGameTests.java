package dev.factoriomon.test;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.worker.PokeDynamoBlockEntity;
import dev.factoriomon.content.worker.PokeHearthBlockEntity;
import dev.factoriomon.content.worker.WorkerAdvancements;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** 1.1.0 (PLAN_110 14): the Poké Hearth, favourite berries and the advancements. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class PokeHearthGameTests {
    private static final BlockPos HEARTH = PokeDynamoGameTests.PASTURE.east();
    private static final int SETTLE = PokeDynamoGameTests.SETTLE;

    private PokeHearthGameTests() {
    }

    private static PokeHearthBlockEntity hearth(GameTestHelper h) {
        h.setBlock(HEARTH, FmBlocks.POKE_HEARTH.getDefaultState());
        return (PokeHearthBlockEntity) h.getBlockEntity(HEARTH);
    }

    private static void feed(PokeHearthBlockEntity hearth, Item berry, int count) {
        hearth.crew().insertFeed(new ItemStack(berry, count), false);
    }

    private static void heat(GameTestHelper h, HeatLevel level, float boiler) {
        HeatLevel actual = h.getBlockState(HEARTH).getValue(BlazeBurnerBlock.HEAT_LEVEL);
        h.assertTrue(actual == level, "heat " + actual + ", expected " + level);
        h.assertTrue(BasinBlockEntity.getHeatLevelOf(h.getBlockState(HEARTH)) == level, "a Basin does not see the heat");
        float heat = BoilerHeater.findHeat(h.getLevel(), h.absolutePos(HEARTH), h.getBlockState(HEARTH));
        h.assertTrue(heat == boiler, "boiler heat " + heat + ", expected " + boiler);
    }

    /** Four Charizard: 100 x 4 x 1.133 each, 1995 together with the teamwork bonus. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void heatFollowsTheCrew(GameTestHelper h) {
        UUID owner = UUID.randomUUID();
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeHearthBlockEntity hearth = hearth(h);
        h.setBlock(HEARTH.above(), Blocks.STONE);
        h.startSequence()
                .thenIdle(5).thenExecute(() -> {
                    heat(h, HeatLevel.NONE, BoilerHeater.NO_HEAT);
                    PokeDynamoGameTests.send(h, pasture, owner, "charizard level=100");
                    PokeDynamoGameTests.send(h, pasture, owner, "machamp level=100");
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    h.assertTrue(hearth.crew().workers().size() == 1, "workers " + hearth.crew().workers());
                    heat(h, HeatLevel.SMOULDERING, BoilerHeater.PASSIVE_HEAT);
                    for (int i = 0; i < 3; i++) {
                        PokeDynamoGameTests.send(h, pasture, owner, "charizard level=100");
                    }
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    heat(h, HeatLevel.KINDLED, 1); // hungry
                    feed(hearth, CobblemonItems.ORAN_BERRY, 4);
                })
                .thenIdle(5).thenExecute(() -> {
                    heat(h, HeatLevel.SEETHING, 2);
                    h.assertTrue(h.getLevel().getLightEmission(h.absolutePos(HEARTH)) == 15, "no light");
                    h.setBlock(HEARTH.east(), Blocks.REDSTONE_BLOCK);
                })
                .thenIdle(3).thenExecute(() -> {
                    heat(h, HeatLevel.NONE, BoilerHeater.NO_HEAT);
                    h.assertTrue(h.getBlockEntity(HEARTH) == hearth && hearth.crew().berries() == 3, "berries " + hearth.crew().berries());
                    h.assertTrue(ArmInteractionPoint.create(h.getLevel(), h.absolutePos(HEARTH), h.getBlockState(HEARTH)) != null, "the Mechanical Arm does not see the hearth");
                    h.setBlock(HEARTH, Blocks.AIR);
                    h.assertItemEntityCountIs(CobblemonItems.ORAN_BERRY, HEARTH, 2, 3);
                })
                .thenSucceed();
    }

    /** A real boiler: a tank with a Steam Engine must notice the hearth on its own, also when the heat changes. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void boilerRunsOnPokemon(GameTestHelper h) {
        UUID owner = UUID.randomUUID();
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeHearthBlockEntity hearth = hearth(h);
        feed(hearth, CobblemonItems.ORAN_BERRY, 16);
        BlockPos tank = HEARTH.above();
        h.setBlock(tank, AllBlocks.FLUID_TANK.getDefaultState());
        h.startSequence()
                .thenIdle(5).thenExecute(() -> h.setBlock(tank.above(), AllBlocks.STEAM_ENGINE.getDefaultState()
                        .setValue(SteamEngineBlock.FACE, AttachFace.FLOOR).setValue(SteamEngineBlock.FACING, Direction.NORTH)))
                .thenIdle(20).thenExecute(() -> {
                    boiler(h, tank, 0, false);
                    PokeDynamoGameTests.send(h, pasture, owner, "charizard level=100");
                })
                .thenIdle(SETTLE + 40).thenExecute(() -> {
                    boiler(h, tank, 0, true);
                    for (int i = 0; i < 3; i++) {
                        PokeDynamoGameTests.send(h, pasture, owner, "charizard level=100");
                    }
                })
                .thenIdle(SETTLE + 40).thenExecute(() -> {
                    boiler(h, tank, 2, false);
                    pasture.getTetheredPokemon().clear();
                })
                .thenIdle(SETTLE + 40).thenExecute(() -> boiler(h, tank, 0, false))
                .thenSucceed();
    }

    private static void boiler(GameTestHelper h, BlockPos tank, int active, boolean passive) {
        var boiler = ((FluidTankBlockEntity) h.getBlockEntity(tank)).boiler;
        h.assertTrue(boiler.isActive(), "the tank is no boiler");
        h.assertTrue(boiler.activeHeat == active && boiler.passiveHeat == passive,
                "boiler heat " + boiler.activeHeat + ", passive " + boiler.passiveHeat + "; expected " + active + ", " + passive);
    }

    /** Blaziken can do both jobs, but only one of them at a time. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dynamoAndHearthShareThePasture(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeHearthBlockEntity hearth = hearth(h);
        PokeDynamoBlockEntity dynamo = PokeDynamoGameTests.dynamo(h, Direction.WEST);
        PokeDynamoGameTests.send(h, pasture, UUID.randomUUID(), "blaziken level=50");
        h.startSequence().thenIdle(SETTLE).thenExecute(() -> {
            int both = hearth.crew().workers().size() + dynamo.crew().workers().size();
            h.assertTrue(both == 1, "Blaziken works in " + both + " places");
        }).thenSucceed();
    }

    /** Nothing on the hearth: no berry is eaten. Then the Dry one goes first, a Mild nature likes it (Cobblemon 1.8.4 gives Modest no taste). */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void favouriteBerryGoesFirst(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeHearthBlockEntity hearth = hearth(h);
        feed(hearth, CobblemonItems.CHERI_BERRY, 1);
        feed(hearth, CobblemonItems.CHESTO_BERRY, 1);
        PokeDynamoGameTests.send(h, pasture, UUID.randomUUID(), "charizard level=50 nature=mild");
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    h.assertTrue(hearth.crew().workers().getFirst().taste().equals("dry"), "taste " + hearth.crew().workers());
                    h.assertTrue(hearth.crew().isFed() && hearth.crew().berries() == 2, "an idle crew ate");
                    h.setBlock(HEARTH.above(), Blocks.STONE);
                })
                .thenIdle(3).thenExecute(() -> {
                    var tag = hearth.saveWithFullMetadata(h.getLevel().registryAccess());
                    int left = tag.getInt("FoodTicks");
                    h.assertTrue(left > 8900 && left <= 9000, "a favourite berry gave " + left + " ticks");
                    h.assertTrue(tag.getCompound("Feed").toString().contains("cheri_berry") && hearth.crew().berries() == 1,
                            "left over: " + tag.getCompound("Feed"));
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void advancementsAreLoaded(GameTestHelper h) {
        var advancements = h.getLevel().getServer().getAdvancements();
        h.assertTrue(advancements.get(FactorioMon.id("workers/root")) != null, "no root");
        for (String name : new String[]{WorkerAdvancements.FULL_CREW, WorkerAdvancements.TEAMWORK, WorkerAdvancements.FAVOURITE, WorkerAdvancements.HOT_SHIFT,
                WorkerAdvancements.FIRST_ICE, WorkerAdvancements.LIVE_WIRE, WorkerAdvancements.CONDUCTOR, WorkerAdvancements.FULL_STEAM}) {
            var advancement = advancements.get(FactorioMon.id("workers/" + name));
            h.assertTrue(advancement != null && advancement.value().criteria().containsKey("done"), "advancement " + name);
        }
        h.succeed();
    }
}
