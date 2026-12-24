package dev.factoriomon.test;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.PokeDynamoBlockEntity;
import dev.factoriomon.content.worker.PokeHearthBlock;
import dev.factoriomon.content.worker.PokeHearthBlockEntity;
import dev.factoriomon.content.worker.WorkerAdvancements;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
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

    /** 1.3.0: with a Blaze Burner set in. */
    private static PokeHearthBlockEntity burnerHearth(GameTestHelper h) {
        PokeHearthBlockEntity hearth = hearth(h);
        h.setBlock(HEARTH, FmBlocks.POKE_HEARTH.getDefaultState().setValue(PokeHearthBlock.BURNER, true));
        return hearth;
    }

    private static void charizards(GameTestHelper h, PokemonPastureBlockEntity pasture) {
        UUID owner = UUID.randomUUID();
        for (int i = 0; i < 4; i++) {
            PokeDynamoGameTests.send(h, pasture, owner, "charizard level=100");
        }
    }

    private static ItemInteractionResult click(GameTestHelper h, Player player) {
        BlockPos pos = h.absolutePos(HEARTH);
        return h.getBlockState(HEARTH).useItemOn(player.getMainHandItem(), h.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    /** 1.3.0: no superheating and a lukewarm boiler until a Blaze Burner goes in; breaking the hearth gives it back. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void blazeBurnerBringsTheFullHeat(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeHearthBlockEntity hearth = hearth(h);
        feed(hearth, CobblemonItems.ORAN_BERRY, 16);
        h.setBlock(HEARTH.above(), Blocks.STONE);
        charizards(h, pasture);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    heat(h, HeatLevel.KINDLED, BoilerHeater.PASSIVE_HEAT);
                    h.assertTrue(hearth.appetite() == 1, "eats more without superheating");
                    player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.EMPTY_BLAZE_BURNER.asStack());
                    click(h, player);
                    h.assertTrue(!hearth.hasBurner() && player.getMainHandItem().getCount() == 1, "it took an empty burner");
                    player.setItemInHand(InteractionHand.MAIN_HAND, AllBlocks.BLAZE_BURNER.asStack(2));
                    h.assertTrue(click(h, player).consumesAction(), "the burner did not go in");
                    h.assertTrue(!click(h, player).consumesAction() && player.getMainHandItem().getCount() == 1, "left " + player.getMainHandItem());
                })
                .thenIdle(3).thenExecute(() -> {
                    h.assertTrue(h.getBlockEntity(HEARTH) == hearth && hearth.crew().workers().size() == 4, "the crew is lost");
                    heat(h, HeatLevel.SEETHING, 2);
                    h.assertTrue(hearth.appetite() == PokeHearthBlockEntity.SUPERHEAT_APPETITE, "appetite " + hearth.appetite());
                    ItemRequirement needs = ItemRequirement.of(h.getBlockState(HEARTH), hearth);
                    h.assertTrue(needs.getRequiredItems().stream().anyMatch(r -> AllBlocks.BLAZE_BURNER.isIn(r.stack)), "a schematic gives the burner for free");
                    h.setBlock(HEARTH, Blocks.AIR);
                    h.assertItemEntityCountIs(AllBlocks.BLAZE_BURNER.asItem(), HEARTH, 2, 1);
                })
                .thenSucceed();
    }

    // Create: New Age, whose heat pipes ask the block below for its boiler heat (nothing to check without it)

    private static net.minecraft.world.level.block.state.BlockState newAge(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create_new_age", id)).defaultBlockState();
    }

    /** What a lone pipe gains in a second, the one degree it loses included. */
    private static void pipe(GameTestHelper h, float perSecond) {
        try {
            var pipe = h.getBlockEntity(HEARTH.above());
            float actual = pipe.getClass().getField("generating").getFloat(pipe);
            h.assertTrue(Math.abs(actual - perSecond) < 0.01f, "the pipe gains " + actual + ", expected " + perSecond);
        } catch (ReflectiveOperationException e) {
            h.fail("heat pipe of New Age: " + e);
        }
    }

    /** 1.3.0: a pipe takes the same from the hearth as from a Blaze Burner of its heat; without a burner set in, only passive warmth. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void newAgePipesTakeTheHeat(GameTestHelper h) {
        if (!ModList.get().isLoaded("create_new_age")) {
            h.succeed();
            return;
        }
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeHearthBlockEntity hearth = hearth(h);
        feed(hearth, CobblemonItems.ORAN_BERRY, 16);
        h.setBlock(HEARTH.above(), newAge("heat_pipe"));
        UUID owner = UUID.randomUUID();
        PokeDynamoGameTests.send(h, pasture, owner, "charizard level=100");
        PokeDynamoGameTests.send(h, pasture, owner, "charizard level=100");
        h.startSequence()
                .thenIdle(SETTLE + 25).thenExecute(() -> {
                    pipe(h, 5);
                    h.setBlock(HEARTH, h.getBlockState(HEARTH).setValue(PokeHearthBlock.BURNER, true));
                })
                .thenIdle(25).thenExecute(() -> {
                    heat(h, HeatLevel.KINDLED, 1);
                    pipe(h, 23);
                    PokeDynamoGameTests.send(h, pasture, owner, "charizard level=100");
                    PokeDynamoGameTests.send(h, pasture, owner, "charizard level=100");
                })
                .thenIdle(SETTLE + 25).thenExecute(() -> {
                    heat(h, HeatLevel.SEETHING, 2);
                    pipe(h, 41);
                    h.setBlock(HEARTH.below(), Blocks.REDSTONE_BLOCK); // a break
                })
                .thenIdle(SETTLE + 25).thenExecute(() -> pipe(h, -1))
                .thenSucceed();
    }

    /** One superheating hearth makes 41 degrees a second and a Stirling Engine burns 50 at its lower speed: it turns most of the time. */
    @GameTest(template = "empty", timeoutTicks = 1400)
    public static void aHearthDrivesAStirlingEngine(GameTestHelper h) {
        stirling(h, HEARTH.above(2), List.of(HEARTH), List.of(HEARTH.above()), 400, 799);
    }

    /** Two hearths at one Pasture are enough for it, as the Ponder scene says. */
    @GameTest(template = "empty", timeoutTicks = 1400)
    public static void twoHearthsKeepAStirlingEngineGoing(GameTestHelper h) {
        BlockPos second = PokeDynamoGameTests.PASTURE.north();
        BlockPos corner = second.east().above();
        stirling(h, corner.above(), List.of(HEARTH, second), List.of(HEARTH.above(), corner, second.above()), 800, 800);
    }

    /** Counts how many of 800 ticks the engine turns, above its pipes, with four Charizards for each hearth. */
    private static void stirling(GameTestHelper h, BlockPos engine, List<BlockPos> hearths, List<BlockPos> pipes, int least, int most) {
        if (!ModList.get().isLoaded("create_new_age")) {
            h.succeed();
            return;
        }
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        for (BlockPos pos : hearths) {
            h.setBlock(pos, FmBlocks.POKE_HEARTH.getDefaultState());
            h.setBlock(pos, FmBlocks.POKE_HEARTH.getDefaultState().setValue(PokeHearthBlock.BURNER, true));
            feed((PokeHearthBlockEntity) h.getBlockEntity(pos), CobblemonItems.ORAN_BERRY, 32);
            charizards(h, pasture);
        }
        pipes.forEach(pos -> h.setBlock(pos, newAge("heat_pipe")));
        h.setBlock(engine, newAge("stirling_engine"));
        int[] turning = {0};
        h.startSequence()
                .thenIdle(300)
                .thenExecuteFor(800, () -> {
                    if (((com.simibubi.create.content.kinetics.base.KineticBlockEntity) h.getBlockEntity(engine)).getSpeed() != 0) {
                        turning[0]++;
                    }
                })
                .thenExecute(() -> {
                    com.mojang.logging.LogUtils.getLogger().info("STIRLING PROBE: turned {} of 800 ticks on {} superheating hearths", turning[0], hearths.size());
                    h.assertTrue(turning[0] >= least && turning[0] <= most, "the engine turned " + turning[0] + " of 800 ticks");
                })
                .thenSucceed();
    }

    /** Superheating takes four Pokémon times two worker-ticks a tick. The last crumbs do not make the heat flicker. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void superheatingEatsTwice(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeHearthBlockEntity hearth = burnerHearth(h);
        h.setBlock(HEARTH.above(), Blocks.STONE);
        charizards(h, pasture);
        var access = h.getLevel().registryAccess();
        int[] before = {0};
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> feed(hearth, CobblemonItems.ORAN_BERRY, 1))
                .thenIdle(5).thenExecute(() -> before[0] = hearth.saveWithFullMetadata(access).getInt("FoodTicks"))
                .thenIdle(10).thenExecute(() -> {
                    int after = hearth.saveWithFullMetadata(access).getInt("FoodTicks");
                    h.assertTrue(before[0] - after == 80, "eaten in 10 ticks: " + (before[0] - after));
                    var tag = hearth.saveWithFullMetadata(access);
                    tag.putInt("FoodTicks", 14); // one tick of superheating and a rest that would do for a weaker fire
                    hearth.loadWithComponents(tag, access);
                })
                .thenIdle(3).thenExecuteFor(10, () -> heat(h, HeatLevel.KINDLED, 1))
                .thenSucceed();
    }

    /** A hearth from a save of 1.2.1 keeps its heat and its appetite; what a schematic copies of it is a new hearth. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void oldHearthKeepsItsHeat(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeHearthBlockEntity hearth = hearth(h);
        var access = h.getLevel().registryAccess();
        var saved = hearth.saveWithFullMetadata(access);
        saved.remove("OldHeat");
        hearth.loadWithComponents(saved, access);
        feed(hearth, CobblemonItems.ORAN_BERRY, 16);
        h.setBlock(HEARTH.above(), Blocks.STONE);
        charizards(h, pasture);
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    heat(h, HeatLevel.SEETHING, 2);
                    h.assertTrue(hearth.appetite() == 1, "appetite " + hearth.appetite());
                    Player player = h.makeMockPlayer(GameType.SURVIVAL);
                    player.setItemInHand(InteractionHand.MAIN_HAND, AllBlocks.BLAZE_BURNER.asStack());
                    h.assertTrue(!click(h, player).consumesAction() && !hearth.hasBurner(), "it took a burner it does not need");
                    var tag = hearth.saveWithFullMetadata(access);
                    PokeHearthBlockEntity copy = new PokeHearthBlockEntity(FmBlocks.POKE_HEARTH_BE.get(), hearth.getBlockPos(), hearth.getBlockState());
                    copy.setLevel(h.getLevel());
                    copy.loadWithComponents(tag, access);
                    h.assertTrue(copy.hasFullHeat(), "forgotten after the next save");
                    CompoundTag safe = new CompoundTag();
                    hearth.writeSafe(safe, access);
                    PokeHearthBlockEntity printed = new PokeHearthBlockEntity(FmBlocks.POKE_HEARTH_BE.get(), hearth.getBlockPos(), hearth.getBlockState());
                    printed.setLevel(h.getLevel());
                    printed.loadWithComponents(safe, access);
                    h.assertTrue(!printed.hasFullHeat(), "a schematic copies the old heat: " + safe);
                })
                .thenSucceed();
    }

    /** The setting brings back the hearth of 1.2.1, also on the fly and for a boiler. */
    @GameTest(template = "empty", batch = "poke_hearth_no_burner", timeoutTicks = 600)
    public static void settingBringsBackTheOldHeat(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeHearthBlockEntity hearth = hearth(h);
        feed(hearth, CobblemonItems.ORAN_BERRY, 16);
        BlockPos tank = HEARTH.above();
        h.setBlock(tank, AllBlocks.FLUID_TANK.getDefaultState());
        charizards(h, pasture);
        h.startSequence()
                .thenIdle(5).thenExecute(() -> h.setBlock(tank.above(), AllBlocks.STEAM_ENGINE.getDefaultState()
                        .setValue(SteamEngineBlock.FACE, AttachFace.FLOOR).setValue(SteamEngineBlock.FACING, Direction.NORTH)))
                .thenIdle(SETTLE + 40).thenExecute(() -> {
                    boiler(h, tank, 0, true);
                    FmConfig.SERVER.workersHearthNeedsBurner.set(false);
                })
                .thenIdle(40).thenExecute(() -> {
                    var data = ((FluidTankBlockEntity) h.getBlockEntity(tank)).boiler;
                    int active = data.activeHeat;
                    int appetite = hearth.appetite();
                    FmConfig.SERVER.workersHearthNeedsBurner.set(true);
                    h.assertTrue(active == 2 && appetite == 1, "boiler heat " + active + ", appetite " + appetite);
                })
                .thenIdle(40).thenExecute(() -> boiler(h, tank, 0, true))
                .thenSucceed();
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
        PokeHearthBlockEntity hearth = burnerHearth(h);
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
        PokeHearthBlockEntity hearth = burnerHearth(h);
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
