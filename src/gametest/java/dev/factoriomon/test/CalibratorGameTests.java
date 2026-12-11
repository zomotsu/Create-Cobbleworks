package dev.factoriomon.test;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.Ball;
import dev.factoriomon.content.calibrator.CalibratingRecipe;
import dev.factoriomon.content.calibrator.CalibrationMath;
import dev.factoriomon.content.calibrator.CalibrationWindow;
import dev.factoriomon.content.calibrator.CalibratorBlock;
import dev.factoriomon.content.calibrator.CalibratorBlockEntity;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmItems;
import dev.factoriomon.registry.FmRecipes;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Stage 2: the Ball Calibrator as a real block driven by a Create creative motor (DESIGN.md 8, items 1–3 and 7).
 * Layout inside the {@code empty} structure: Calibrator at (1,2,1) facing north, its shaft at the back (south),
 * creative motor at (1,2,2) facing north into it. Since stage 3 the balls use the generated recipes
 * ({@code factoriomon:calibrating/*}: LOW 100 ticks, HIGH 60); three test recipes on vanilla items cover what no real
 * recipe has: {@code calibrating_fixed_window} (clay ball, fixed window, scrap 1.0),
 * {@code calibrating_elite_always_scrap} (nether star, elite with scrap 1.0) and {@code calibrating_two_levers_no_dupe}
 * (flint: zero scrap at two levers, no duplication).
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class CalibratorGameTests {
    private static final BlockPos CALIBRATOR = new BlockPos(1, 2, 1);
    private static final BlockPos MOTOR = new BlockPos(1, 2, 2);
    private static final String CONFIG_ZERO = "factoriomon_scrap_zero";
    private static final String CONFIG_TRIPLE = "factoriomon_scrap_triple";
    private static final String CONFIG_YIELD = "factoriomon_yield_scale";

    // Windows and overspeed

    /** 0.5.0: 64 RPM (three cogwheel pairs from a water wheel) is the exact part of the copper window: all three levers. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void copperBallExactAtSixtyFour(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 64);
        be.setDie(FmItems.PRECISION_CALIBRATION_DIE.asStack());
        fillEnamel(be, 100);
        insert(h, be, uncalibrated(Ball.POKE, 1));
        // Mass workshop yield [2,3,3,4]: three levers -> 4, no scrap.
        h.succeedWhen(() -> h.assertTrue(count(be, cobblemon("poke_ball")) == 4, "expected 4 poke balls, output " + output(be)));
    }

    /** 0.5.0: Great ball at 128 RPM is in the improved copper window but not exact: die and enamel only, yield 3. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void improvedCopperBallInWindowAtCogwheelSpeed(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 128);
        be.setDie(FmItems.PRECISION_CALIBRATION_DIE.asStack());
        fillEnamel(be, 100);
        insert(h, be, uncalibrated(Ball.GREAT, 1));
        h.succeedWhen(() -> {
            h.assertTrue(count(be, cobblemon("great_ball")) == 3, "expected 3 great balls, output " + output(be));
            h.assertTrue(count(be, FmItems.DEFORMED_COPPER_CASING.get()) == 0, "scrap with two levers");
        });
    }

    /** 0.5.0: 144 RPM (128 x 1.125, an adjustable chain gearshift at signal 1) is the exact improved copper window. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void improvedCopperBallExactAtOneFortyFour(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 144);
        be.setDie(FmItems.PRECISION_CALIBRATION_DIE.asStack());
        fillEnamel(be, 100);
        insert(h, be, uncalibrated(Ball.GREAT, 1));
        h.succeedWhen(() -> h.assertTrue(count(be, cobblemon("great_ball")) == 4, "expected 4 great balls, output " + output(be)));
    }

    /** 0.5.0: cogwheels give 256 RPM, above the strict window: the elite ball waits and stays in the input. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void eliteBallWaitsAtCogwheelSpeed(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 256);
        insert(h, be, uncalibrated(Ball.MASTER, 1));
        h.runAfterDelay(300, () -> {
            h.assertTrue(count(be, cobblemon("master_ball")) == 0, "master ball calibrated at 256 RPM");
            h.assertTrue(!be.getInput().isEmpty(), "master ball left the input");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void ancientBallCalibratesInLowWindow(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 48);
        be.setDie(FmItems.PRECISION_CALIBRATION_DIE.asStack());
        fillEnamel(be, 100);
        insert(h, be, uncalibrated(Ball.ANCIENT_POKE, 1));
        // 48 RPM is in the exact part of LOW: three levers, yield [1,1,2,2] -> 2, no scrap.
        h.succeedWhen(() -> {
            h.assertTrue(be.getInput().isEmpty(), "ball still in the input");
            h.assertTrue(count(be, cobblemon("ancient_poke_ball")) == 2,
                    "expected 2 ancient poke balls, output " + output(be));
            h.assertTrue(count(be, FmItems.SPLINTERED_ANCIENT_CASING.get()) == 0, "scrap with three levers");
            h.assertTrue(be.getTank().getFluidAmount() == 90, "enamel used: " + be.getTank().getFluidAmount());
            h.assertTrue(be.hasDie(), "die lost");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void ancientBallBreaksAboveWindow(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 256);
        be.setDie(FmItems.PRECISION_CALIBRATION_DIE.asStack());
        fillEnamel(be, 100);
        insert(h, be, uncalibrated(Ball.ANCIENT_POKE, 2));
        // Levers do not save an ancient ball from overspeed: both break, nothing else comes out.
        h.succeedWhen(() -> {
            h.assertTrue(be.getInput().isEmpty(), "balls still in the input: " + be.getInput());
            h.assertTrue(count(be, FmItems.SPLINTERED_ANCIENT_CASING.get()) == 2,
                    "expected 2 splintered casings, output " + output(be));
            h.assertTrue(count(be, cobblemon("ancient_poke_ball")) == 0, "ancient ball survived 256 RPM");
            h.assertTrue(be.getTank().getFluidAmount() == 100, "enamel used while breaking");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void ancientBallAlsoBreaksAt128(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 128);
        insert(h, be, uncalibrated(Ball.ANCIENT_POKE, 1));
        h.succeedWhen(() -> h.assertTrue(count(be, FmItems.SPLINTERED_ANCIENT_CASING.get()) == 1,
                "expected a splintered casing at 128 RPM, output " + output(be)));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void modernBallWaitsOutsideWindow(GameTestHelper h) {
        // Sport ball: iron tier, HIGH window (the Great ball is a copper LOW ball since 0.3.0).
        CalibratorBlockEntity be = setUp(h, 128);
        insert(h, be, uncalibrated(Ball.SPORT, 3));
        h.runAfterDelay(80, () -> {
            h.assertTrue(be.getInput().getCount() == 3, "sport balls taken below HIGH: " + be.getInput());
            h.assertTrue(outputEmpty(be), "output below HIGH: " + output(be));
            h.assertFalse(be.isRunning(), "running below the window");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void modernBallIsRejectedAboveWindow(GameTestHelper h) {
        // Poke ball: LOW window (32..64), overspeed=reject.
        CalibratorBlockEntity be = setUp(h, 128);
        insert(h, be, uncalibrated(Ball.POKE, 2));
        h.runAfterDelay(80, () -> {
            h.assertTrue(be.getInput().getCount() == 2, "poke balls taken above the window: " + be.getInput());
            h.assertTrue(outputEmpty(be), "output above the window: " + output(be));
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void modernBallCalibratesInHighWindow(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 256);
        insert(h, be, uncalibrated(Ball.SPORT, 3));
        // No levers: each ball gives 2 sport balls or 1 deformed iron casing (15 percent).
        h.succeedWhen(() -> {
            h.assertTrue(be.getInput().isEmpty(), "balls still in the input");
            int balls = count(be, cobblemon("sport_ball"));
            int scrap = count(be, FmItems.DEFORMED_IRON_CASING.get());
            h.assertTrue(balls % 2 == 0 && balls / 2 + scrap == 3, "output " + output(be));
        });
    }

    // Levers

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void threeLeversGiveNoScrapAndYieldFour(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 200); // exact window of HIGH, 196–208 (0.5.0)
        be.setDie(FmItems.PRECISION_CALIBRATION_DIE.asStack());
        fillEnamel(be, 1000);
        insert(h, be, uncalibrated(Ball.SPORT, 4));
        h.succeedWhen(() -> {
            h.assertTrue(be.getInput().isEmpty(), "balls still in the input");
            h.assertTrue(count(be, cobblemon("sport_ball")) == 16, "expected 4 x 4 sport balls, output " + output(be));
            h.assertTrue(count(be, FmItems.DEFORMED_IRON_CASING.get()) == 0, "scrap with three levers");
            h.assertTrue(be.getTank().getFluidAmount() == 960, "enamel: " + be.getTank().getFluidAmount());
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void certainScrapWithoutLevers(GameTestHelper h) {
        // scrap_chance 1.0, 40 RPM is in the window but outside the exact part, no die, no enamel.
        CalibratorBlockEntity be = setUp(h, 40);
        insert(h, be, fixedWindow(2));
        h.succeedWhen(() -> {
            h.assertTrue(count(be, FmItems.DEFORMED_COPPER_CASING.get()) == 2, "expected 2 casings, output " + output(be));
            h.assertTrue(count(be, cobblemon("poke_ball")) == 0, "a ball despite scrap_chance 1.0");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void threeLeversCancelCertainScrap(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 48);
        be.setDie(FmItems.PRECISION_CALIBRATION_DIE.asStack());
        fillEnamel(be, 100);
        insert(h, be, fixedWindow(2));
        h.succeedWhen(() -> {
            h.assertTrue(count(be, cobblemon("poke_ball")) == 8, "expected 2 x 4 poke balls, output " + output(be));
            h.assertTrue(count(be, FmItems.DEFORMED_COPPER_CASING.get()) == 0, "scrap with three levers");
        });
    }

    /**
     * 0.3.0: a recipe with {@code zero_scrap_levers: 2} and {@code dupe: false}. 40 RPM is in the window but not in the
     * exact part, so the die and the enamel are the two levers: scrap_chance 1.0 falls to 0, and every input gives
     * one ball although the yield list says 3.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void twoLeversCancelScrapWhenTheRecipeSaysSo(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 40);
        be.setDie(FmItems.PRECISION_CALIBRATION_DIE.asStack());
        fillEnamel(be, 100);
        insert(h, be, twoLevers(3));
        h.succeedWhen(() -> {
            h.assertTrue(be.getInput().isEmpty(), "input left: " + be.getInput());
            h.assertTrue(count(be, cobblemon("poke_ball")) == 3, "expected 3 x 1 poke balls, output " + output(be));
            h.assertTrue(count(be, FmItems.DEFORMED_COPPER_CASING.get()) == 0, "scrap with two of two levers");
        });
    }

    /** 0.3.0: a ball without duplication stays at one even with the yield scale at its maximum. */
    @GameTest(template = "empty", timeoutTicks = 200, batch = CONFIG_YIELD)
    public static void noDupeIgnoresTheYieldScale(GameTestHelper h) {
        double before = FmConfig.SERVER.yieldScale.get();
        FmConfig.SERVER.yieldScale.set(4.0);
        CalibratorBlockEntity be = setUp(h, 48);
        be.setDie(FmItems.PRECISION_CALIBRATION_DIE.asStack());
        fillEnamel(be, 100);
        insert(h, be, twoLevers(2));
        h.succeedWhen(() -> {
            h.assertTrue(count(be, cobblemon("poke_ball")) == 2, "expected 2 x 1 poke balls at scale 4, output " + output(be));
            FmConfig.SERVER.yieldScale.set(before);
        });
    }

    // Config (own batches: the multiplier is global)

    @GameTest(template = "empty", timeoutTicks = 200, batch = CONFIG_ZERO)
    public static void scrapMultiplierZeroDisablesScrap(GameTestHelper h) {
        double before = FmConfig.SERVER.scrapMultiplier.get();
        FmConfig.SERVER.scrapMultiplier.set(0.0);
        h.assertTrue(FmConfig.calibrator().scrapMultiplier() == 0.0, "config not read live");
        CalibratorBlockEntity be = setUp(h, 40);
        insert(h, be, fixedWindow(2));
        h.succeedWhen(() -> {
            h.assertTrue(count(be, cobblemon("poke_ball")) == 4, "expected 2 x 2 poke balls, output " + output(be));
            h.assertTrue(count(be, FmItems.DEFORMED_COPPER_CASING.get()) == 0, "scrap at multiplier 0");
            FmConfig.SERVER.scrapMultiplier.set(before);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, batch = CONFIG_TRIPLE)
    public static void eliteBallNeverScraps(GameTestHelper h) {
        double before = FmConfig.SERVER.scrapMultiplier.get();
        FmConfig.SERVER.scrapMultiplier.set(3.0);
        // Nether star test recipe: scrap_chance 1.0, elite. 232 RPM is the lower edge of HIGH_STRICT (232–252), not exact; no levers.
        CalibratorBlockEntity be = setUp(h, 232);
        insert(h, be, new ItemStack(Items.NETHER_STAR, 2));
        h.succeedWhen(() -> {
            h.assertTrue(count(be, cobblemon("master_ball")) == 2, "expected 2 master balls, output " + output(be));
            h.assertTrue(count(be, FmItems.DEFORMED_BRASS_CASING.get()) == 0, "elite ball scrapped");
            FmConfig.SERVER.scrapMultiplier.set(before);
        });
    }

    // Automation

    @GameTest(template = "empty")
    public static void itemHandlerKeepsTheDie(GameTestHelper h) {
        CalibratorBlockEntity be = placeCalibrator(h);
        be.setDie(FmItems.PRECISION_CALIBRATION_DIE.asStack());
        be.outputHandler().setStackInSlot(0, new ItemStack(FmItems.DEFORMED_IRON_CASING.get(), 3));
        be.outputHandler().setStackInSlot(4, new ItemStack(cobblemon("great_ball"), 5));
        BlockPos pos = h.absolutePos(CALIBRATOR);

        for (Direction side : Direction.values()) {
            IItemHandler items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
            h.assertTrue(items != null, "no item handler on " + side);
            h.assertTrue(items.getSlots() == 1 + CalibratorBlockEntity.OUTPUT_SLOTS, "slots on " + side + ": " + items.getSlots());
            for (int slot = 0; slot < items.getSlots(); slot++) {
                h.assertFalse(items.getStackInSlot(slot).is(FmItems.PRECISION_CALIBRATION_DIE.get()), "die visible in slot " + slot);
            }
        }

        IItemHandler items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        // Input slot: only calibratable balls, not while assembling, at most 16, never extracted.
        h.assertTrue(items.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt accepted");
        h.assertTrue(items.insertItem(0, FmItems.PRECISION_CALIBRATION_DIE.asStack(), false).getCount() == 1, "die accepted as input");
        ItemStack assembling = uncalibrated(Ball.GREAT, 1);
        assembling.set(AllDataComponents.SEQUENCED_ASSEMBLY,
                new SequencedAssemblyRecipe.SequencedAssembly(ResourceLocation.fromNamespaceAndPath("create", "test"), 1, 0.5f));
        h.assertTrue(items.insertItem(0, assembling, false).getCount() == 1, "stack in sequenced assembly accepted");
        ItemStack rest = items.insertItem(0, uncalibrated(Ball.GREAT, 20), false);
        h.assertTrue(rest.getCount() == 20 - CalibratorBlockEntity.INPUT_LIMIT, "input limit: rest " + rest);
        h.assertTrue(items.extractItem(0, 64, false).isEmpty(), "input slot extracted");
        h.assertTrue(items.insertItem(1, new ItemStack(FmItems.DEFORMED_IRON_CASING.get()), false).getCount() == 1,
                "output slot accepted an insert");

        int taken = 0;
        for (int slot = 1; slot < items.getSlots(); slot++) {
            ItemStack got = items.extractItem(slot, 64, false);
            h.assertFalse(got.is(FmItems.PRECISION_CALIBRATION_DIE.get()), "die extracted from slot " + slot);
            taken += got.getCount();
        }
        h.assertTrue(taken == 8, "extracted " + taken + " items, expected 3 casings + 5 balls");
        h.assertTrue(be.hasDie(), "die gone after extracting everything");
        h.assertTrue(be.getInput().getCount() == CalibratorBlockEntity.INPUT_LIMIT, "input changed by output extraction");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fluidHandlerTakesOnlyBoiledEnamel(GameTestHelper h) {
        CalibratorBlockEntity be = placeCalibrator(h);
        BlockPos pos = h.absolutePos(CALIBRATOR);
        Direction shaftSide = CalibratorBlock.shaftSide(be.getBlockState());
        h.assertTrue(shaftSide == Direction.SOUTH, "shaft side " + shaftSide);
        h.assertTrue(h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, shaftSide) == null,
                "fluid handler on the shaft side");

        IFluidHandler below = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.DOWN);
        IFluidHandler side = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.EAST);
        h.assertTrue(below != null && side != null, "no fluid handler below or on the side");
        h.assertTrue(side.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "water accepted");
        Fluid sap = FmFluids.APRICORN_SAP.values().iterator().next().getSource();
        h.assertTrue(side.fill(new FluidStack(sap, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "sap accepted");
        int filled = below.fill(new FluidStack(CalibratorBlockEntity.enamel(), 600), IFluidHandler.FluidAction.EXECUTE);
        h.assertTrue(filled == 600, "filled " + filled);
        filled = side.fill(new FluidStack(CalibratorBlockEntity.enamel(), 600), IFluidHandler.FluidAction.EXECUTE);
        h.assertTrue(filled == CalibratorBlockEntity.TANK_CAPACITY - 600, "tank over capacity: " + filled);
        h.assertTrue(be.getTank().getFluidAmount() == CalibratorBlockEntity.TANK_CAPACITY, "tank " + be.getTank().getFluidAmount());
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void stressModeHoldsWithoutFlicker(GameTestHelper h) {
        CalibratorBlockEntity be = setUp(h, 256);
        insert(h, be, uncalibrated(Ball.SPORT, 1));
        int[] flips = {0};
        boolean[] last = {false};
        h.onEachTick(() -> {
            if (be.isHeavy() != last[0]) {
                flips[0]++;
                last[0] = be.isHeavy();
            }
        });
        h.runAfterDelay(20, () -> {
            h.assertTrue(be.isHeavy(), "not heavy with a HIGH recipe");
            h.assertTrue(be.calculateStressApplied() == 16f, "heavy impact " + be.calculateStressApplied());
        });
        // The sport ball (HIGH, 60 ticks) is done after ~65 ticks; the mode must hold for LIGHT_HOLD ticks, then drop once.
        h.runAfterDelay(80, () -> h.assertTrue(be.isHeavy(), "heavy mode dropped before LIGHT_HOLD"));
        h.runAfterDelay(60 + CalibratorBlockEntity.LIGHT_HOLD + 40, () -> {
            h.assertFalse(be.isHeavy(), "still heavy long after the last HIGH ball");
            h.assertTrue(be.calculateStressApplied() == 4f, "light impact " + be.calculateStressApplied());
            h.assertTrue(flips[0] == 2, "heavy mode changed " + flips[0] + " times, expected 2");
            h.succeed();
        });
    }

    // Recipes

    @GameTest(template = "empty")
    public static void calibratingRecipeCodecs(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        CalibratingRecipe poke = recipe(h, "calibrating_fixed_window");
        h.assertTrue(poke.window() instanceof CalibrationWindow.Fixed fixed
                        && fixed.window().equals(new CalibrationMath.Window(32, 64, 44, 52)),
                "fixed window: " + poke.window());
        CalibratingRecipe great = real(h, Ball.SPORT);
        h.assertTrue(great.window() == CalibrationWindow.Named.HIGH, "named window: " + great.window());
        h.assertTrue(great.overspeed() == CalibratingRecipe.OverspeedMode.REJECT, "overspeed default");
        h.assertTrue(great.zeroScrapLevers() == 2 && great.dupe(), "sport ball: two levers, duplicated");
        CalibratingRecipe level = real(h, Ball.LEVEL);
        h.assertTrue(level.zeroScrapLevers() == 3 && !level.dupe(), "level ball: three levers, no dupe");
        CalibratingRecipe two = recipe(h, "calibrating_two_levers_no_dupe");
        h.assertTrue(two.zeroScrapLevers() == 2 && !two.dupe(), "test recipe fields: " + describe(two));
        CalibratingRecipe ancient = real(h, Ball.ANCIENT_POKE);
        h.assertTrue(ancient.overspeed() == CalibratingRecipe.OverspeedMode.DESTROY, "overspeed destroy");
        h.assertTrue(real(h, Ball.SPORT).window() == CalibrationWindow.Named.HIGH, "sport ball: iron high window");
        h.assertTrue(real(h, Ball.DIVE).window() == CalibrationWindow.Named.HIGH_OVERCHARGED, "dive ball: overcharged window");
        // Quick ball: overcharged with New Age, strict without it (its Energiser step needs a controller then)
        CalibrationWindow quick = real(h, Ball.QUICK).window();
        h.assertTrue(quick == CalibrationWindow.Named.HIGH_OVERCHARGED || quick == CalibrationWindow.Named.HIGH_STRICT, "quick ball: " + quick);
        h.assertTrue(real(h, Ball.POKE).window() == CalibrationWindow.Named.COPPER, "poke ball: copper window");
        h.assertTrue(real(h, Ball.SAFARI).window() == CalibrationWindow.Named.COPPER_FINE, "safari ball: improved copper window");
        h.assertTrue(real(h, Ball.ANCIENT_ORIGIN).window() == CalibrationWindow.Named.HIGH_STRICT, "origin: strict window");
        CalibratingRecipe master = real(h, Ball.MASTER);
        h.assertTrue(master.window() == CalibrationWindow.Named.HIGH_STRICT, "master: strict window");
        h.assertTrue(master.elite() && master.isElite(uncalibrated(Ball.MASTER, 1)) && master.scrapChance() == 0f, "elite flag");
        CalibratingRecipe star = recipe(h, "calibrating_elite_always_scrap");
        h.assertTrue(star.elite() && star.scrapChance() == 1f, "elite test recipe");
        h.assertTrue(ancient.isElite(uncalibrated(Ball.MASTER, 1)), "elite tag ignored");

        for (CalibratingRecipe r : new CalibratingRecipe[] {poke, great, level, two, ancient, master, star}) {
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
            CalibratingRecipe.STREAM_CODEC.encode(buf, r);
            CalibratingRecipe copy = CalibratingRecipe.STREAM_CODEC.decode(buf);
            h.assertTrue(same(r, copy), "network round trip changed " + describe(r) + " -> " + describe(copy));
        }

        RegistryOps<com.google.gson.JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, access);
        String noScrap = "{\"ingredient\":{\"item\":\"factoriomon:unfinished_poke_ball\"},\"result\":{\"id\":\"cobblemon:poke_ball\"},"
                + "\"window\":\"low\",\"yield\":[1,1,1,1],\"scrap_chance\":0.5}";
        h.assertTrue(CalibratingRecipe.CODEC.codec().parse(ops, JsonParser.parseString(noScrap)).isError(),
                "scrap_chance without a scrap item was accepted");
        String badYield = noScrap.replace("[1,1,1,1]", "[1,2,3]").replace(",\"scrap_chance\":0.5", "");
        h.assertTrue(CalibratingRecipe.CODEC.codec().parse(ops, JsonParser.parseString(badYield)).isError(),
                "yield with 3 values was accepted");
        String badWindow = noScrap.replace("\"low\"", "{\"min\":64,\"max\":32}").replace(",\"scrap_chance\":0.5", "");
        h.assertTrue(CalibratingRecipe.CODEC.codec().parse(ops, JsonParser.parseString(badWindow)).isError(),
                "window with min > max was accepted");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void calibratorRegistration(GameTestHelper h) {
        h.assertTrue(FmRecipes.CALIBRATING_SERIALIZER.get() == BuiltInRegistries.RECIPE_SERIALIZER
                .get(ResourceLocation.fromNamespaceAndPath("factoriomon", "calibrating")), "serializer id");
        long calibrating = h.getLevel().getRecipeManager().getAllRecipesFor(FmRecipes.CALIBRATING.get()).size();
        h.assertTrue(calibrating == 48 + 3, "calibrating recipes loaded: " + calibrating + " (48 balls + 3 test recipes expected)");
        CalibratorBlockEntity be = placeCalibrator(h);
        h.assertTrue(be.getType() == FmBlocks.CALIBRATOR_BE.get(), "block entity type");
        h.assertTrue(be.calculateStressApplied() == 4f, "default light impact");
        h.succeed();
    }

    // Helpers

    private static CalibratorBlockEntity placeCalibrator(GameTestHelper h) {
        BlockState state = FmBlocks.BALL_CALIBRATOR.getDefaultState()
                .setValue(CalibratorBlock.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(CalibratorBlock.BOTTOM_SHAFT, false);
        h.setBlock(CALIBRATOR, state);
        if (!(h.getBlockEntity(CALIBRATOR) instanceof CalibratorBlockEntity be)) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("no calibrator block entity");
        }
        return be;
    }

    /** Calibrator plus a creative motor behind it, set to {@code rpm} on the next tick. */
    private static CalibratorBlockEntity setUp(GameTestHelper h, int rpm) {
        CalibratorBlockEntity be = placeCalibrator(h);
        h.setBlock(MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.NORTH));
        h.runAfterDelay(1, () -> {
            if (h.getBlockEntity(MOTOR) instanceof CreativeMotorBlockEntity motor) {
                motor.generatedSpeed.setValue(rpm);
            } else {
                h.fail("no creative motor");
            }
        });
        return be;
    }

    private static void insert(GameTestHelper h, CalibratorBlockEntity be, ItemStack stack) {
        ItemStack rest = be.insertInput(stack, false);
        h.assertTrue(rest.isEmpty(), "input refused " + stack + ", rest " + rest);
    }

    private static void fillEnamel(CalibratorBlockEntity be, int amount) {
        be.getTank().fill(new FluidStack(CalibratorBlockEntity.enamel(), amount), IFluidHandler.FluidAction.EXECUTE);
    }

    private static ItemStack uncalibrated(Ball ball, int count) {
        return new ItemStack(FmItems.UNCALIBRATED.get(ball).get(), count);
    }

    private static ItemStack fixedWindow(int count) {
        return new ItemStack(Items.CLAY_BALL, count);
    }

    /** Input of the test recipe calibrating_two_levers_no_dupe. */
    private static ItemStack twoLevers(int count) {
        return new ItemStack(Items.FLINT, count);
    }

    /** The generated calibrating recipe of a ball (one of a New Age pair is loaded). */
    private static CalibratingRecipe real(GameTestHelper h, Ball ball) {
        ItemStack input = uncalibrated(ball, 1);
        return h.getLevel().getRecipeManager().getAllRecipesFor(FmRecipes.CALIBRATING.get()).stream()
                .filter(r -> r.id().getNamespace().equals("factoriomon") && r.value().ingredient().test(input))
                .map(RecipeHolder::value).findFirst()
                .orElseThrow(() -> new IllegalStateException("no calibrating recipe for " + ball));
    }

    private static Item cobblemon(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", path));
    }

    private static int count(CalibratorBlockEntity be, Item item) {
        int n = 0;
        for (int slot = 0; slot < be.getOutput().getSlots(); slot++) {
            ItemStack stack = be.getOutput().getStackInSlot(slot);
            if (stack.is(item)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private static boolean outputEmpty(CalibratorBlockEntity be) {
        for (int slot = 0; slot < be.getOutput().getSlots(); slot++) {
            if (!be.getOutput().getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static String output(CalibratorBlockEntity be) {
        StringBuilder sb = new StringBuilder("[");
        for (int slot = 0; slot < be.getOutput().getSlots(); slot++) {
            ItemStack stack = be.getOutput().getStackInSlot(slot);
            if (!stack.isEmpty()) {
                sb.append(stack.getCount()).append(' ').append(BuiltInRegistries.ITEM.getKey(stack.getItem())).append(", ");
            }
        }
        return sb.append(']').toString();
    }

    private static CalibratingRecipe recipe(GameTestHelper h, String path) {
        RecipeHolder<?> holder = h.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath("factoriomon_test", path))
                .orElseThrow(() -> new IllegalStateException("test recipe missing: " + path));
        return (CalibratingRecipe) holder.value();
    }

    private static boolean same(CalibratingRecipe a, CalibratingRecipe b) {
        return describe(a).equals(describe(b));
    }

    private static String describe(CalibratingRecipe r) {
        return java.util.Arrays.toString(r.ingredient().getItems()) + " " + r.result() + " " + r.window() + " "
                + java.util.Arrays.toString(r.yields()) + " " + r.scrapChance() + " " + r.scrap() + " " + r.overspeed()
                + " " + r.processingTime() + " " + r.elite() + " " + r.zeroScrapLevers() + " " + r.dupe();
    }
}
