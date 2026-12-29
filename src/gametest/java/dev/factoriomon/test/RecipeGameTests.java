package dev.factoriomon.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.Ball;
import dev.factoriomon.content.Coat;
import dev.factoriomon.content.Coating;
import dev.factoriomon.content.LidColor;
import dev.factoriomon.content.WetBallLidItem;
import dev.factoriomon.content.calibrator.CalibratingRecipe;
import dev.factoriomon.content.calibrator.CalibrationMath;
import dev.factoriomon.data.recipe.BallLines;
import dev.factoriomon.data.recipe.Cond;
import dev.factoriomon.data.recipe.FmRecipeMatrix;
import dev.factoriomon.data.recipe.FmRecipeProvider;
import dev.factoriomon.data.recipe.ScrapCost;
import dev.factoriomon.registry.FmItems;
import dev.factoriomon.registry.FmRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Stage 3: the generated recipes inside a running server (DESIGN.md 13). The expected state comes from
 * {@link FmRecipeMatrix}, built here from the loaded mods exactly as the data run builds it, and from the scenario of
 * this run (which optional mods are loaded, which flags are on). Run twice: plain, and with
 * {@code -Pdev_with_new_age=true -Pdev_with_dragons_plus=true}.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class RecipeGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static FmRecipeMatrix matrix;

    // Loading and conditions

    @GameTest(template = "empty")
    public static void recipesLoadExactlyAsConditionsSay(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        Cond.Scenario scenario = scenario();
        List<String> wrong = new ArrayList<>();
        int active = 0;
        for (FmRecipeMatrix.Entry e : matrix().entries()) {
            boolean expected = e.activeIn(scenario);
            boolean loaded = manager.byKey(ResourceLocation.parse(e.id())).isPresent();
            if (expected != loaded) {
                wrong.add(e.id() + (expected ? " missing" : " loaded"));
            }
            if (expected && e.namespace().equals("factoriomon")) {
                active++;
            }
        }
        long ours = manager.getRecipes().stream().filter(r -> r.id().getNamespace().equals("factoriomon")).count();
        check(h, wrong.isEmpty(), "recipes against their conditions (" + scenario + "): " + first(wrong));
        check(h, ours == active, "factoriomon recipes loaded " + ours + ", matrix active " + active + " (stale files?)");
        LOGGER.info("FactorioMon recipes in {}: {} loaded, by type {}", scenario, ours, matrix().countByType(scenario));
        h.succeed();
    }

    /** The conditions of every file, evaluated by NeoForge's own codecs, agree with the matrix, also with flags off. */
    @GameTest(template = "empty", batch = "factoriomon_flags")
    public static void conditionsFollowFlags(GameTestHelper h) {
        List<String> wrong = new ArrayList<>();
        compareConditions(scenario(), wrong);
        Map<String, Boolean> saved = new java.util.HashMap<>();
        FmConfig.COMMON.flags().forEach((name, value) -> saved.put(name, value.get()));
        try {
            for (String flag : saved.keySet()) {
                ModConfigSpec.BooleanValue value = FmConfig.COMMON.flags().get(flag);
                value.set(!saved.get(flag));
                compareConditions(scenario(), wrong);
                value.set(saved.get(flag));
            }
        } finally {
            saved.forEach((name, v) -> FmConfig.COMMON.flags().get(name).set(v));
        }
        // 0.4.0: the cooking mode is an enum, not a flag; both values
        var mode = FmConfig.COMMON.cookingMode;
        var savedMode = mode.get();
        try {
            for (var m : dev.factoriomon.config.CookingMode.values()) {
                mode.set(m);
                compareConditions(scenario(), wrong);
            }
        } finally {
            mode.set(savedMode);
        }
        // 0.5.0: the held item mode, both values
        var held = FmConfig.COMMON.heldItemMode;
        var savedHeld = held.get();
        try {
            for (var m : dev.factoriomon.config.HeldItemMode.values()) {
                held.set(m);
                compareConditions(scenario(), wrong);
            }
        } finally {
            held.set(savedHeld);
        }
        check(h, wrong.isEmpty(), "condition evaluation: " + first(wrong));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void cobblemonCraftingFollowsFlag(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        boolean disabled = FmConfig.COMMON.disableCobblemonBallCrafting.get();
        check(h, matrix().cobblemonCopies().size() == 46, "Cobblemon copies: " + matrix().cobblemonCopies().size());
        for (String id : matrix().cobblemonCopies()) {
            check(h, manager.byKey(ResourceLocation.parse(id)).isPresent() == !disabled, id + " with flag " + disabled);
        }
        // Held items that are not balls keep Cobblemon's recipes.
        for (String held : List.of("iron_ball", "light_ball", "smoke_ball")) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("cobblemon", held);
            if (FmRecipeProvider.readModResource("data/cobblemon/recipe/" + held + ".json").isPresent()) {
                check(h, manager.byKey(id).isPresent(), id + " was removed");
            }
        }
        h.succeed();
    }

    // The path of a new player (1.1.0, PLAN_110 18)

    @GameTest(template = "empty")
    public static void starterPokeBallIsOneBallNextToNoOtherRecipe(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        boolean on = FmConfig.COMMON.disableCobblemonBallCrafting.get() && FmConfig.COMMON.starterPokeBall.get();
        var recipe = manager.byKey(dev.factoriomon.FactorioMon.id("crafting/starter_poke_ball"));
        check(h, recipe.isPresent() == on, "starter recipe present: " + recipe.isPresent());
        if (on) {
            ItemStack ball = recipe.get().value().getResultItem(h.getLevel().registryAccess());
            check(h, ball.getCount() == 1 && BuiltInRegistries.ITEM.getKey(ball.getItem()).toString().equals("cobblemon:poke_ball"), "starter gives " + ball);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void ballAdvancementsFormOneTreeWithRealItems(GameTestHelper h) {
        var advancements = h.getLevel().getServer().getAdvancements();
        List<String> wrong = new ArrayList<>();
        int balls = 0;
        for (var holder : advancements.getAllAdvancements()) {
            if (!holder.id().getNamespace().equals("factoriomon") || holder.id().getPath().startsWith("recipes/")) {
                continue;
            }
            balls += holder.id().getPath().startsWith("balls/") ? 1 : 0;
            var node = advancements.tree().get(holder);
            if (node == null || !node.root().holder().id().equals(dev.factoriomon.FactorioMon.id("balls/root"))) {
                wrong.add(holder.id() + " is not on the tab");
            }
            holder.value().criteria().forEach((name, criterion) -> {
                if (criterion.triggerInstance() instanceof net.minecraft.advancements.critereon.InventoryChangeTrigger.TriggerInstance t
                        && t.items().stream().anyMatch(p -> p.items().isEmpty() || p.items().get().size() == 0)) {
                    wrong.add(holder.id() + " asks for nothing");
                }
            });
        }
        check(h, balls == 17, "ball advancements: " + balls);
        for (String ball : List.of("poke_ball", "ancient_poke_ball", "master_ball")) {
            for (String name : dev.factoriomon.content.FmAdvancements.of(ball)) {
                if (advancements.get(dev.factoriomon.FactorioMon.id(name)) == null) {
                    wrong.add("no " + name);
                }
            }
        }
        check(h, wrong.isEmpty(), "advancements: " + first(wrong));
        h.succeed();
    }

    // References

    @GameTest(template = "empty")
    public static void activeRecipesReferenceExistingContent(GameTestHelper h) {
        Cond.Scenario scenario = scenario();
        var manager = h.getLevel().getRecipeManager();
        List<String> wrong = new ArrayList<>();
        for (FmRecipeMatrix.Entry e : matrix().entries()) {
            if (!e.activeIn(scenario)) {
                continue;
            }
            for (String ref : FmRecipeMatrix.references(e.file())) {
                String problem = problem(ref);
                if (problem != null) {
                    wrong.add(e.id() + ": " + problem);
                }
            }
            Recipe<?> recipe = manager.byKey(ResourceLocation.parse(e.id())).map(RecipeHolder::value).orElse(null);
            if (recipe instanceof ProcessingRecipe<?, ?> p) {
                for (Ingredient i : p.getIngredients()) {
                    if (i.getItems().length == 0) {
                        wrong.add(e.id() + ": empty item ingredient");
                    }
                }
                for (SizedFluidIngredient f : p.getFluidIngredients()) {
                    if (f.getFluids().length == 0) {
                        wrong.add(e.id() + ": empty fluid ingredient");
                    }
                }
            }
        }
        check(h, wrong.isEmpty(), "references: " + first(wrong));
        h.succeed();
    }

    /**
     * Every FactorioMon item and fluid an active recipe consumes is the result of some loaded recipe (of any mod),
     * so each workshop chain is closed from vanilla, Create, Cobblemon and the loaded optional mods.
     */
    @GameTest(template = "empty")
    public static void everyConsumedPartIsProduced(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Set<Item> items = new HashSet<>();
        Set<Fluid> fluids = new HashSet<>();
        for (RecipeHolder<?> holder : level.getRecipeManager().getRecipes()) {
            Recipe<?> r = holder.value();
            if (r instanceof ProcessingRecipe<?, ?> p) {
                p.getRollableResults().forEach(o -> items.add(o.getStack().getItem()));
                p.getFluidResults().forEach(f -> fluids.add(f.getFluid()));
            }
            if (r instanceof CalibratingRecipe c && !c.scrap().isEmpty()) {
                items.add(c.scrap().getItem()); // the Calibrator turns failed balls into casings
            }
            ItemStack result = r.getResultItem(level.registryAccess());
            if (!result.isEmpty()) {
                items.add(result.getItem());
            }
        }
        List<String> wrong = new ArrayList<>();
        for (FmRecipeMatrix.Entry e : matrix().entries()) {
            if (!e.activeIn(scenario()) || !e.namespace().equals("factoriomon")) {
                continue;
            }
            for (String ref : inputs(e.body())) {
                // a bucket of our fluid (the Golden Cap chain's vat stage) is filled from the fluid, which is checked where it is made
                if (!ref.endsWith("_bucket") && !produced(ref, items, fluids)) {
                    wrong.add(e.id() + " needs " + ref);
                }
            }
        }
        check(h, wrong.isEmpty(), "parts nothing produces: " + first(wrong));
        h.succeed();
    }

    // Sequenced assemblies through Create's own lookups

    /**
     * Walks every loaded FactorioMon sequenced assembly step by step the way each machine searches: the Deployer with
     * its held item, the Spout with its fluid, the Press, the Saw and the Energiser by the item alone (they take the
     * first match). Every step must find exactly one assembly, this one, and the last step must give the result.
     */
    @GameTest(template = "empty")
    public static void sequencedAssembliesRunThroughCreateLookups(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        List<String> wrong = new ArrayList<>();
        int walked = 0;
        for (FmRecipeMatrix.Entry e : matrix().entries()) {
            if (!e.activeIn(scenario()) || !e.type().equals("create:sequenced_assembly")) {
                continue;
            }
            String problem = walk(level, e);
            if (problem != null) {
                wrong.add(e.id() + ": " + problem);
            }
            walked++;
        }
        // 37 balls (the 11 modern copper balls of 0.5.0 come from the Basin and the Spout), 8 mechanisms, the Exp. Candy XL of
        // cooking mode CREATE (0.4.0) and, in held item mode CREATE (0.5.0), 73 held item lines, 5 more with Mega Showdown
        // (Booster Energy, the four terrain seeds); after the mega rebalance only 5 legendary stones and the accessories'
        // core are Mega Showdown assemblies, and 5 of zamega (4 legendary stones, Zygardite)
        Cond.Scenario s = scenario();
        int held = s.heldItemCreate() ? 73 + (s.megaShowdown() ? 5 + 6 + (s.zamega() ? 5 : 0) : 0) : 0;
        // final balance: with Bottle Caps, the Golden Cap (with New Age) and the six silver caps (flag bottleCapsSilver) add theirs
        int caps = (s.bottleCaps() && s.newAge() ? 1 : 0) + (s.bottleCapsSilver() ? 6 : 0);
        check(h, walked == 37 + 8 + 1 /* radar */ + (s.createCooking() ? 1 : 0) + (s.createCooking() && !s.newAge() ? 1 : 0) + held + caps + (s.raidDens() ? 3 : 0)
                + (s.megaShowdown() ? dev.factoriomon.helditems.FormItemIds.LINE.size() - 1 : 0), "assemblies walked: " + walked);
        check(h, wrong.isEmpty(), "assemblies: " + first(wrong));
        h.succeed();
    }

    /** Each of the 48 uncalibrated balls has one calibration that gives its ball; per workshop, as DESIGN.md 7. */
    @GameTest(template = "empty")
    public static void everyWorkshopCalibratesItsBalls(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager().getAllRecipesFor(FmRecipes.CALIBRATING.get());
        Map<BallLines.Workshop, Integer> done = new EnumMap<>(BallLines.Workshop.class);
        List<String> wrong = new ArrayList<>();
        for (BallLines.Line line : BallLines.LINES.values()) {
            ItemStack ball = new ItemStack(FmItems.UNCALIBRATED.get(line.ball()).get());
            var found = recipes.stream().filter(r -> r.id().getNamespace().equals("factoriomon"))
                    .filter(r -> r.value().ingredient().test(ball)).toList();
            if (found.size() != 1) {
                wrong.add(line.ball() + ": " + found.size() + " calibrations");
                continue;
            }
            CalibratingRecipe r = found.get(0).value();
            if (!BuiltInRegistries.ITEM.getKey(r.result().getItem()).toString().equals(line.result())) {
                wrong.add(line.ball() + " gives " + r.result());
            }
            if (!java.util.Arrays.equals(r.yields(), line.yields())) {
                wrong.add(line.ball() + " yield " + java.util.Arrays.toString(r.yields()));
            }
            if (line.elite() != r.elite() || (line.elite() && r.scrapChance() != 0f)) {
                wrong.add(line.ball() + " elite " + r.elite() + " scrap " + r.scrapChance());
            }
            if (!line.elite() && (r.scrapChance() <= 0f
                    || !BuiltInRegistries.ITEM.getKey(r.scrap().getItem()).toString().equals(line.mechanism().scrap))) {
                wrong.add(line.ball() + " scrap " + r.scrapChance() + " " + r.scrap());
            }
            done.merge(line.workshop(), 1, Integer::sum);
        }
        check(h, wrong.isEmpty(), "calibrations: " + first(wrong));
        check(h, done.values().stream().mapToInt(Integer::intValue).sum() == 48, "balls by workshop " + done);
        LOGGER.info("Calibrations by workshop: {}", done);
        h.succeed();
    }

    // Elite, fans, scrap loop

    @GameTest(template = "empty")
    public static void eliteNeverScraps(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager().getAllRecipesFor(FmRecipes.CALIBRATING.get());
        int elite = 0;
        for (var holder : recipes) {
            CalibratingRecipe r = holder.value();
            if (!holder.id().getNamespace().equals("factoriomon") || !r.elite()) {
                continue;
            }
            elite++;
            ItemStack in = r.ingredient().getItems()[0];
            check(h, r.isElite(in) && r.scrapChance() == 0f, holder.id() + " scrap " + r.scrapChance());
            check(h, r.overspeed() == CalibratingRecipe.OverspeedMode.REJECT, holder.id() + " is destroyed above its window");
            for (int levers = 0; levers <= 3; levers++) {
                check(h, CalibrationMath.scrapChance(r.scrapChance(), levers, 3.0, true, r.isElite(in)) == 0,
                        holder.id() + " scraps at multiplier 3");
            }
        }
        check(h, elite == 4, "elite calibrations: " + elite);
        h.succeed();
    }

    /**
     * Rule 11.3 (0.3.0): a wet lid is fired only by campfire recipes. Its base decides the lid: a blank lid gives the
     * coloured lid, the wooden apricorn ball lid the ancient (coated) one. Both fans (lava and fire) follow the same
     * recipes and keep the count; furnaces, blast furnaces and smokers have no recipe for any wet lid.
     */
    @GameTest(template = "empty")
    public static void fansFinishEveryColour(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var manager = level.getRecipeManager();
        List<String> wrong = new ArrayList<>();
        for (LidColor c : LidColor.values()) {
            Item[][] bases = {{FmItems.BLANK_BALL_LID.get(), FmItems.LIDS.get(c).get()},
                    {FmItems.APRICORN_BALL_LID.get(), FmItems.COATED_LIDS.get(c).get()}};
            for (Item[] pair : bases) {
                ItemStack wet = WetBallLidItem.withCoating(FmItems.WET_BALL_LID.get(), Coating.of(pair[0], Coat.of(c)), 2);
                String what = c + " on " + BuiltInRegistries.ITEM.getKey(pair[0]).getPath();
                SingleRecipeInput input = new SingleRecipeInput(wet);
                if (manager.getRecipeFor(RecipeType.CAMPFIRE_COOKING, input, level).isEmpty()) wrong.add(what + ": no campfire recipe");
                if (manager.getRecipeFor(RecipeType.SMELTING, input, level).isPresent()) wrong.add(what + ": furnace recipe");
                if (manager.getRecipeFor(RecipeType.BLASTING, input, level).isPresent()) wrong.add(what + ": blast furnace recipe");
                if (manager.getRecipeFor(RecipeType.SMOKING, input, level).isPresent()) wrong.add(what + ": smoker recipe");
                for (var fan : List.of(AllFanProcessingTypes.BLASTING, AllFanProcessingTypes.SMOKING)) {
                    if (!fan.canProcess(wet, level)) {
                        wrong.add(what + ": " + fan + " does not take it");
                        continue;
                    }
                    List<ItemStack> out = fan.process(wet.copy(), level);
                    if (out == null || out.size() != 1 || !out.get(0).is(pair[1]) || out.get(0).getCount() != 2) {
                        wrong.add(what + ": " + fan + " gave " + out);
                    }
                }
            }
        }
        check(h, wrong.isEmpty(), "lid firing: " + first(wrong) + " (" + wrong.size() + " problems)");
        h.succeed();
    }

    /** A real campfire (0.3.0) fires a red wet lid on each base: a red lid and an ancient red lid drop next to it. */
    @GameTest(template = "empty", timeoutTicks = FmRecipeMatrix.LID_FIRING_TIME + 100)
    public static void campfireFiresWetLids(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        h.setBlock(pos, Blocks.CAMPFIRE);
        var campfire = (net.minecraft.world.level.block.entity.CampfireBlockEntity) h.getBlockEntity(pos);
        for (Item base : List.of(FmItems.BLANK_BALL_LID.get(), FmItems.APRICORN_BALL_LID.get())) {
            ItemStack wet = WetBallLidItem.withCoating(FmItems.WET_BALL_LID.get(), Coating.of(base, Coat.RED), 1);
            check(h, campfire.getCookableRecipe(wet).isPresent(), "campfire does not accept a wet lid on " + base);
            check(h, campfire.placeFood(null, wet, FmRecipeMatrix.LID_FIRING_TIME), "campfire is full");
        }
        h.succeedWhen(() -> {
            h.assertItemEntityPresent(FmItems.LIDS.get(LidColor.RED).get(), pos, 2.0);
            h.assertItemEntityPresent(FmItems.COATED_LIDS.get(LidColor.RED).get(), pos, 2.0);
        });
    }

    /**
     * The hardcore flag (0.3.0): with {@code recipes.cutRawApricorns} the Saw cuts raw apricorns into blank lids,
     * without it only washed apricorns; the washed path is always there.
     */
    @GameTest(template = "empty")
    public static void rawApricornCuttingFollowsTheFlag(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        boolean raw = FmConfig.COMMON.cutRawApricorns.get();
        boolean present = manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", "cutting/blank_ball_lid")).isPresent();
        check(h, present == raw, "cutting/blank_ball_lid present " + present + " with cutRawApricorns " + raw);
        ItemStack washed = new ItemStack(FmItems.WASHED_APRICORN.get());
        boolean washedPath = manager.getRecipes().stream()
                .filter(holder -> holder.value().getType() == com.simibubi.create.AllRecipeTypes.CUTTING.getType())
                .anyMatch(holder -> holder.value().getIngredients().stream().anyMatch(i -> i.test(washed))
                        && holder.value().getResultItem(h.getLevel().registryAccess()).is(FmItems.BLANK_BALL_LID.get()));
        check(h, washedPath, "no Saw recipe for washed apricorns into blank lids");
        h.succeed();
    }

    /**
     * In every run our own apricorn sap is made in an unheated Mixer from an apricorn and water (with a washed apricorn
     * as a by-product) and fills the coloured lids; the elite alloy is made from netherite. Checked on the loaded
     * recipes for all seven colours.
     */
    @GameTest(template = "empty")
    public static void apricornSapIsAlwaysMadeAndFillsLids(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        List<String> wrong = new ArrayList<>();
        for (LidColor c : LidColor.values()) {
            Fluid sap = BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("factoriomon", c.id + "_apricorn_sap"));
            var mixing = manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", "mixing/" + c.id + "_apricorn_sap"));
            if (mixing.isEmpty() || !(mixing.get().value() instanceof ProcessingRecipe<?, ?> p)) {
                wrong.add(c + ": no sap recipe");
                continue;
            }
            if (p.getRequiredHeat() != com.simibubi.create.content.processing.recipe.HeatCondition.NONE) {
                wrong.add(c + ": sap needs heat " + p.getRequiredHeat());
            }
            if (p.getFluidResults().stream().noneMatch(f -> f.getFluid() == sap)) wrong.add(c + ": recipe makes no sap");
            if (p.getRollableResults().stream().noneMatch(o -> o.getStack().is(FmItems.WASHED_APRICORN.get()))) {
                wrong.add(c + ": no washed apricorn");
            }
            SizedFluidIngredient fill = activeProcessing(manager, "filling/wet_ball_lid/" + c.id).getFluidIngredients().get(0);
            if (!fill.test(new FluidStack(sap, 100))) wrong.add(c + ": filling refuses the sap");
        }
        var alloy = manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", "mixing/elite_alloy"));
        if (alloy.isEmpty() || alloy.get().value().getIngredients().stream()
                .noneMatch(i -> i.test(new ItemStack(Items.NETHERITE_INGOT)))) {
            wrong.add("elite alloy: no netherite recipe");
        }
        check(h, wrong.isEmpty(), "apricorn sap: " + first(wrong));
        h.succeed();
    }

    /** Crushing gives back 65–75 % of every metal of the mechanism, the furnace 60–70 % of the largest one. */
    @GameTest(template = "empty")
    public static void scrapLoopReturnsMetal(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        boolean newAge = scenario().newAge();
        Map<String, BallLines.Mechanism> casings = Map.of(
                "deformed_copper_casing", BallLines.Mechanism.COPPER,
                "deformed_iron_casing", BallLines.Mechanism.IRON,
                "deformed_brass_casing", BallLines.Mechanism.BRASS);
        casings.forEach((casing, mechanism) -> {
            Map<ScrapCost.Metal, Integer> cost = ScrapCost.mechanism(mechanism, newAge);
            ProcessingRecipe<?, ?> crushing = activeProcessing(manager, "crushing/" + casing);
            Map<ScrapCost.Metal, Integer> back = new EnumMap<>(ScrapCost.Metal.class);
            boolean crumb = false;
            for (ProcessingOutput o : crushing.getRollableResults()) {
                ItemStack s = o.getStack();
                crumb |= s.is(FmItems.APRICORN_CRUMB.get());
                for (ScrapCost.Metal m : ScrapCost.Metal.values()) {
                    if (id(s).equals(m.ingot)) {
                        back.merge(m, s.getCount() * 9, Integer::sum);
                    } else if (id(s).equals(m.nugget)) {
                        back.merge(m, s.getCount(), Integer::sum);
                    }
                }
            }
            check(h, crumb, casing + ": no crumb");
            check(h, back.keySet().equals(cost.keySet()), casing + ": metals " + back + " for cost " + cost);
            cost.forEach((m, n) -> {
                double ratio = back.get(m) / (double) n;
                check(h, ratio >= 0.65 && ratio <= 0.75, casing + " " + m + ": " + back.get(m) + "/" + n);
            });
            Recipe<?> smelting = manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", "smelting/" + casing))
                    .orElseThrow().value();
            ItemStack ingots = smelting.getResultItem(h.getLevel().registryAccess());
            ScrapCost.Metal main = ScrapCost.mainMetal(cost);
            double ratio = ingots.getCount() * 9 / (double) cost.get(main);
            check(h, id(ingots).equals(main.ingot) && ratio >= 0.6 && ratio <= 0.7,
                    casing + " smelting: " + ingots + " of " + cost.get(main) + " nuggets");
        });
        ProcessingRecipe<?, ?> splinter = activeProcessing(manager, "crushing/splintered_ancient_casing");
        check(h, splinter.getRollableResults().stream().anyMatch(o -> o.getStack().is(FmItems.APRICORN_CRUMB.get())),
                "splintered casing gives no crumb");
        h.succeed();
    }

    /**
     * A real Furnace: two deformed copper casings become exactly 12 copper ingots (the result count is kept, nothing
     * is cut to one or doubled).
     */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void furnaceSmeltsCasingsToIngots(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        AbstractFurnaceBlockEntity furnace = furnace(h, pos, Blocks.FURNACE, FmItems.DEFORMED_COPPER_CASING.get(), 2);
        h.succeedWhen(() -> {
            ItemStack out = furnace.getItem(2);
            h.assertTrue(furnace.getItem(0).isEmpty() && out.is(Items.COPPER_INGOT) && out.getCount() == 12,
                    "furnace: input " + furnace.getItem(0) + ", output " + out);
        });
    }

    /**
     * A real Blast Furnace, eleven brass casings: ten fit the output slot (60 ingots), the eleventh waits in the input
     * instead of being lost or overflowing the stack.
     */
    @GameTest(template = "empty", timeoutTicks = 1400)
    public static void blastFurnaceStopsWhenOutputIsFull(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        AbstractFurnaceBlockEntity furnace = furnace(h, pos, Blocks.BLAST_FURNACE, FmItems.DEFORMED_BRASS_CASING.get(), 11);
        h.runAtTickTime(1250, () -> {
            ItemStack in = furnace.getItem(0), out = furnace.getItem(2);
            check(h, in.is(FmItems.DEFORMED_BRASS_CASING.get()) && in.getCount() == 1,
                    "blast furnace input after 12 cycles: " + in);
            check(h, out.is(Items.COPPER_INGOT) && out.getCount() == 60, "blast furnace output: " + out);
            h.succeed();
        });
    }

    private static AbstractFurnaceBlockEntity furnace(GameTestHelper h, BlockPos pos, Block block, Item input, int count) {
        h.setBlock(pos, block);
        AbstractFurnaceBlockEntity be = (AbstractFurnaceBlockEntity) h.getBlockEntity(pos);
        be.setItem(0, new ItemStack(input, count));
        be.setItem(1, new ItemStack(Items.COAL_BLOCK));
        return be;
    }

    /**
     * 0.9.0 (PLAN_090 4): with Create: Dragons Plus the Red Card also has its "Bulk Coloring" recipe (paper under a fan behind liquid
     * red dye) in held item mode CREATE; without the mod, or with the flag off, only the Deployer makes it. Skipped in dev, where
     * Dragons Plus is not loaded.
     */
    @GameTest(template = "empty")
    public static void dpColoringPaperToRedCard(GameTestHelper h) {
        if (!ModList.get().isLoaded("create_dragons_plus")) {
            h.succeed();
            return;
        }
        var manager = h.getLevel().getRecipeManager();
        boolean expected = FmConfig.heldItemMode() == dev.factoriomon.config.HeldItemMode.CREATE
                && FmConfig.COMMON.useDragonsPlusColoring.get();
        var holder = manager.byKey(ResourceLocation.parse("factoriomon:coloring/held_item/red_card"));
        check(h, holder.isPresent() == expected, "coloring/held_item/red_card present " + holder.isPresent() + ", expected " + expected);
        if (expected) {
            check(h, holder.get().value().getType().toString().equals("create_dragons_plus:coloring"),
                    "type " + holder.get().value().getType());
        }
        h.succeed();
    }

    // Helpers

    static FmRecipeMatrix matrix() {
        if (matrix == null) {
            matrix = FmRecipeMatrix.build(FmRecipeProvider::readModResource);
        }
        return matrix;
    }

    /** The scenario of this server: optional mods that are loaded with their flags on. */
    static Cond.Scenario scenario() {
        var c = FmConfig.COMMON;
        return new Cond.Scenario(
                ModList.get().isLoaded("create_new_age") && c.useNewAge.get(),
                ModList.get().isLoaded("create_dragons_plus") && c.useDragonsPlusFreezing.get(),
                c.disableCobblemonBallCrafting.get(),
                c.cutRawApricorns.get(),
                FmConfig.cookingMode() == dev.factoriomon.config.CookingMode.CREATE,
                FmConfig.heldItemMode() == dev.factoriomon.config.HeldItemMode.CREATE,
                ModList.get().isLoaded(dev.factoriomon.helditems.HeldItemIds.MEGA_SHOWDOWN),
                ModList.get().isLoaded(dev.factoriomon.helditems.MegaItemIds.ZAMEGA),
                ModList.get().isLoaded("create_dragons_plus") && c.useDragonsPlusEnding.get(),
                c.evolutionStones.get(), c.createMachines.get(),
                ModList.get().isLoaded("create_dragons_plus") && c.useDragonsPlusColoring.get(),
                ModList.get().isLoaded("sliceanddice") && c.sliceAndDiceCutting.get(),
                ModList.get().isLoaded("brendons_bottlecaps") && c.bottleCapsGolden.get(),
                ModList.get().isLoaded("brendons_bottlecaps") && c.bottleCapsRemint.get(),
                ModList.get().isLoaded("mega_showdown") && c.teraShardRecycling.get(),
                ModList.get().isLoaded("brendons_bottlecaps") && c.bottleCapsSilver.get(),
                c.starterPokeBall.get(),
                ModList.get().isLoaded("cobblemonraiddens") && c.raidDensLine.get());
    }

    private static void compareConditions(Cond.Scenario scenario, List<String> wrong) {
        for (FmRecipeMatrix.Entry e : matrix().entries()) {
            JsonElement conditions = e.file().get("neoforge:conditions");
            if (conditions == null) {
                continue;
            }
            List<ICondition> parsed = ICondition.LIST_CODEC.parse(JsonOps.INSTANCE, conditions).getOrThrow();
            boolean actual = parsed.stream().allMatch(c -> c.test(ICondition.IContext.EMPTY));
            // the scenario has no field for formLine, as no recipe outside the line depends on it
            boolean flag = !e.conditions().contains(Cond.FORM_LINE) || FmConfig.COMMON.formLine.get();
            if (actual != (flag && e.activeIn(scenario))) {
                wrong.add(e.id() + " in " + scenario + ": NeoForge says " + actual);
            }
        }
    }

    private static String problem(String ref) {
        if (ref.startsWith("fluid#")) {
            TagKey<Fluid> tag = TagKey.create(Registries.FLUID, ResourceLocation.parse(ref.substring(6)));
            return BuiltInRegistries.FLUID.getTag(tag).map(s -> s.size() > 0).orElse(false) ? null : "empty fluid tag " + ref;
        }
        if (ref.startsWith("fluid:")) {
            return BuiltInRegistries.FLUID.containsKey(ResourceLocation.parse(ref.substring(6))) ? null : "unknown fluid " + ref;
        }
        if (ref.startsWith("#")) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.parse(ref.substring(1)));
            return BuiltInRegistries.ITEM.getTag(tag).map(s -> s.size() > 0).orElse(false) ? null : "empty item tag " + ref;
        }
        return BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(ref)) ? null : "unknown item " + ref;
    }

    /** FactorioMon references among the ingredients of a recipe (not its results). */
    private static List<String> inputs(JsonObject body) {
        List<String> refs = new ArrayList<>();
        for (String key : List.of("ingredient", "ingredients", "key")) {
            if (body.has(key)) {
                refs.addAll(FmRecipeMatrix.references(body.get(key)));
            }
        }
        if (body.has("sequence")) {
            for (JsonElement step : body.getAsJsonArray("sequence")) {
                JsonArray in = step.getAsJsonObject().getAsJsonArray("ingredients");
                for (int i = 1; i < in.size(); i++) {
                    refs.addAll(FmRecipeMatrix.references(in.get(i)));
                }
            }
        }
        return refs.stream().filter(r -> r.replaceFirst("^(fluid#|fluid:|#)", "").startsWith("factoriomon:"))
                .distinct().toList();
    }

    private static boolean produced(String ref, Set<Item> items, Set<Fluid> fluids) {
        if (ref.startsWith("fluid#")) {
            TagKey<Fluid> tag = TagKey.create(Registries.FLUID, ResourceLocation.parse(ref.substring(6)));
            return BuiltInRegistries.FLUID.getTag(tag).map(s -> s.stream().anyMatch(f -> fluids.contains(f.value())))
                    .orElse(false);
        }
        if (ref.startsWith("fluid:")) {
            return fluids.contains(BuiltInRegistries.FLUID.get(ResourceLocation.parse(ref.substring(6))));
        }
        if (ref.startsWith("#")) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.parse(ref.substring(1)));
            // A member from another mod (honeycomb, sulfur) comes from the world; ours must be produced.
            return BuiltInRegistries.ITEM.getTag(tag).map(s -> s.stream().anyMatch(i -> items.contains(i.value())
                            || !i.unwrapKey().orElseThrow().location().getNamespace().equals("factoriomon")))
                    .orElse(false);
        }
        return items.contains(BuiltInRegistries.ITEM.get(ResourceLocation.parse(ref)));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String walk(ServerLevel level, FmRecipeMatrix.Entry e) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        JsonObject body = e.body();
        ItemStack stack = Ingredient.CODEC.parse(ops, body.get("ingredient")).getOrThrow().getItems()[0].copyWithCount(1);
        JsonArray sequence = body.getAsJsonArray("sequence");
        // sequenced assemblies of several loops (the Golden Cap's three) run the whole sequence once per loop
        int loops = body.has("loops") ? body.get("loops").getAsInt() : 1;
        for (int n = 0; n < sequence.size() * loops; n++) {
            int i = n % sequence.size();
            JsonObject step = sequence.get(i).getAsJsonObject();
            String type = step.get("type").getAsString();
            JsonArray in = step.getAsJsonArray("ingredients");
            RecipeType recipeType = BuiltInRegistries.RECIPE_TYPE.get(ResourceLocation.parse(type));
            if (recipeType == null) {
                return "step " + i + ": unknown recipe type " + type;
            }
            final ItemStack current = stack;
            Predicate filter;
            switch (type) {
                case "create:deploying" -> {
                    ItemStack held = Ingredient.CODEC.parse(ops, in.get(1)).getOrThrow().getItems()[0];
                    RecipeWrapper inv = new RecipeWrapper(new ItemStackHandler(NonNullList.of(ItemStack.EMPTY, current.copy(), held)));
                    filter = r -> ((Recipe) ((RecipeHolder) r).value()).matches(inv, level);
                }
                case "create:filling" -> {
                    FluidStack fluid = SizedFluidIngredient.FLAT_CODEC.parse(ops, in.get(1)).getOrThrow().getFluids()[0];
                    SingleRecipeInput inv = new SingleRecipeInput(current);
                    filter = r -> {
                        var recipe = (com.simibubi.create.content.fluids.transfer.FillingRecipe) ((RecipeHolder) r).value();
                        return recipe.matches(inv, level) && recipe.getRequiredFluid().ingredient().test(fluid);
                    };
                }
                default -> filter = r -> true;
            }
            List<RecipeHolder> found = (List) SequencedAssemblyRecipe.getRecipes(level, current, recipeType,
                    ProcessingRecipe.class, filter);
            if (found.size() != 1) {
                return "step " + i + " (" + type + ") on " + current + ": " + found.size() + " assemblies "
                        + found.stream().map(RecipeHolder::id).toList();
            }
            if (!found.get(0).id().toString().equals(e.id())) {
                return "step " + i + " (" + type + ") taken by " + found.get(0).id();
            }
            List<ItemStack> out = ((ProcessingRecipe<?, ?>) found.get(0).value()).rollResults(level.random);
            if (out.isEmpty()) {
                return "step " + i + " gave nothing";
            }
            stack = out.get(0);
        }
        String expected = body.getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString();
        if (!id(stack).equals(expected) || stack.has(AllDataComponents.SEQUENCED_ASSEMBLY)) {
            return "ends in " + stack + " " + stack.getComponentsPatch() + ", expected " + expected;
        }
        return null;
    }

    private static ProcessingRecipe<?, ?> activeProcessing(net.minecraft.world.item.crafting.RecipeManager manager, String path) {
        for (String suffix : List.of("", "/with_new_age", "/no_new_age")) {
            var holder = manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", path + suffix));
            if (holder.isPresent()) {
                return (ProcessingRecipe<?, ?>) holder.get().value();
            }
        }
        throw new IllegalStateException("no active recipe " + path);
    }

    /**
     * 0.8.0 phase 1: the Beast lid with Dragon's Breath in the Mechanical Crafter. Records, and pins, what the crafter's
     * recipe leaves of the bottle: {@code getRemainingItems} on a grid built from the recipe. Dragon's Breath has a glass bottle
     * as its crafting remainder in 1.21.1; Create's crafter takes only the result, so the log line says whether a bottle is
     * returned by the recipe API. Runs only with Dragons Plus loaded and its ending flag on.
     */
    @GameTest(template = "empty")
    public static void beastLidBreathCrafterRemainder(GameTestHelper h) {
        if (!ModList.get().isLoaded("create_dragons_plus") || !FmConfig.on(FmConfig.COMMON.useDragonsPlusEnding)) {
            LOGGER.info("beastLidBreathCrafterRemainder: skipped (Dragons Plus or its ending flag is off)");
            h.succeed();
            return;
        }
        String pair = FmConfig.on(FmConfig.COMMON.useNewAge) && ModList.get().isLoaded("create_new_age") ? "with_new_age" : "no_new_age";
        var holder = h.getLevel().getRecipeManager().byKey(
                ResourceLocation.parse("factoriomon:mechanical_crafting/beast_ball_lid_dragon_breath/" + pair)).orElse(null);
        check(h, holder != null, "no recipe beast_ball_lid_dragon_breath/" + pair);
        Recipe<?> recipe = holder.value();
        List<ItemStack> grid = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] options = ingredient.getItems();
            grid.add(options.length == 0 ? ItemStack.EMPTY : options[0].copyWithCount(1));
        }
        check(h, grid.size() == 9, "grid has " + grid.size() + " slots");
        // Create's recipe accepts only its own input class; its constructor is private (the factory wants a live crafter grid).
        net.minecraft.world.item.crafting.CraftingInput input;
        try {
            var ctor = com.simibubi.create.content.kinetics.crafter.MechanicalCraftingInput.class
                    .getDeclaredConstructor(int.class, int.class, List.class);
            ctor.setAccessible(true);
            input = ctor.newInstance(3, 3, grid);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        @SuppressWarnings("unchecked")
        Recipe<net.minecraft.world.item.crafting.CraftingInput> typed = (Recipe<net.minecraft.world.item.crafting.CraftingInput>) recipe;
        check(h, typed.matches(input, h.getLevel()), "the recipe does not match its own grid " + grid);
        List<String> left = new ArrayList<>();
        for (ItemStack s : typed.getRemainingItems(input)) {
            if (!s.isEmpty()) {
                left.add(id(s));
            }
        }
        boolean bottle = left.contains("minecraft:glass_bottle");
        LOGGER.info("beastLidBreathCrafterRemainder: {} -> remaining items {}; glass bottle returned by the recipe API: {}",
                pair, left, bottle);
        h.succeed();
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String first(List<String> list) {
        return list.size() <= 12 ? list.toString() : list.subList(0, 12) + " … (" + list.size() + " in all)";
    }

    private static void check(GameTestHelper h, boolean condition, String message) {
        if (!condition) {
            h.fail(message);
        }
    }

    private RecipeGameTests() {
    }
}
