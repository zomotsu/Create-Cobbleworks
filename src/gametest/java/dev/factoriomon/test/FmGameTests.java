package dev.factoriomon.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.content.fluids.spout.FillingBySpout;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.tterrag.registrate.util.entry.FluidEntry;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.Ball;
import dev.factoriomon.content.Coat;
import dev.factoriomon.content.Coating;
import dev.factoriomon.content.LidColor;
import dev.factoriomon.content.WetBallLidItem;
import dev.factoriomon.registry.FmComponents;
import dev.factoriomon.registry.FmCreativeTab;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmItems;
import dev.factoriomon.registry.FmTags;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Stage 1 checks: registration, language files, the creative tab, the {@code factoriomon:coating} component,
 * how Create 6.0.10 handles it in Spout, fan and network code, and when the configs are loaded.
 * Since stage 3 the checks use the generated recipes ({@code factoriomon:filling/wet_ball_lid/red} and others);
 * only the config probes stay in {@code src/gametest/resources/data/factoriomon_test/recipe}.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class FmGameTests {
    private static final int ITEMS = 122 + 1 + 2; // Radar and incomplete radar. 1.3.0: + the charged raidite // 0.6.0: + stamped copper blank back in the tab, + baked apricorn; 0.9.0: + the charged ability capsule and the dormant ability patch; golden cap chain: + the soldered and the saturated golden blank and the dormant golden cap
    /**
     * Items left out of the tab, transitional items: the unfinished Exp. Candy XL of cooking mode CREATE (0.4.0), the
     * unfinished held and battle items of held item mode CREATE (0.5.0).
     */
    private static final int HIDDEN_ITEMS = 5;
    /** DESIGN.md 2.3, the apricorn caramel of 0.4.0 and the organic slurry of 0.9.0. */
    private static final int FLUIDS = 17; // 0.9.0: + the organic slurry
    /** Block items: the Ball Calibrator, the Stamp Press (0.6.0), the Apothecary Vat (0.7.0) the five blocks Pokémon work at (1.1.0) and the Poké Treadmill (1.2.0). */
    private static final int BLOCKS = 9;

    // Registration

    @GameTest(template = "empty")
    public static void registeredContent(GameTestHelper h) {
        List<ResourceLocation> ours = BuiltInRegistries.ITEM.keySet().stream()
                .filter(k -> k.getNamespace().equals(FactorioMon.ID)).toList();
        check(h, ours.size() == ITEMS + HIDDEN_ITEMS + FLUIDS + BLOCKS, "items + buckets + blocks = " + ours.size() + ", expected "
                + (ITEMS + HIDDEN_ITEMS + FLUIDS + BLOCKS));
        check(h, FmItems.inTabOrder().size() == ITEMS, "items in tab order: " + FmItems.inTabOrder().size());
        check(h, FmItems.UNCALIBRATED.size() == 48, "uncalibrated balls: " + FmItems.UNCALIBRATED.size());

        check(h, FmFluids.all().size() == FLUIDS, "fluids: " + FmFluids.all().size());
        for (FluidEntry<BaseFlowingFluid.Flowing> fluid : FmFluids.all()) {
            BaseFlowingFluid source = fluid.getSource();
            check(h, source.isSource(source.defaultFluidState()), fluid.getId() + " has no source");
            check(h, fluid.getBucket().isPresent(), fluid.getId() + " has no bucket");
            check(h, !source.defaultFluidState().createLegacyBlock().isAir(), fluid.getId() + " has no block");
            check(h, BuiltInRegistries.FLUID.getKey(source).getPath().equals(fluid.getId().getPath().replace("flowing_", "")),
                    fluid.getId() + ": source id " + BuiltInRegistries.FLUID.getKey(source));
        }

        check(h, countTag(FmTags.CALIBRATABLE) == 48, "calibratable: " + countTag(FmTags.CALIBRATABLE));
        check(h, countTag(FmTags.ANCIENT_BALLS) == 16, "ancient_balls: " + countTag(FmTags.ANCIENT_BALLS));
        check(h, countTag(FmTags.ELITE_BALLS) == 4, "elite_balls: " + countTag(FmTags.ELITE_BALLS));
        check(h, countTag(FmTags.DEFORMED_CASINGS) == 4, "deformed_casings: " + countTag(FmTags.DEFORMED_CASINGS));
        check(h, new ItemStack(Items.HONEYCOMB).is(FmTags.HYDROPHOBIC_AGENTS), "honeycomb not in hydrophobic_agents");
        check(h, new ItemStack(FmItems.WASHED_APRICORN.get()).is(FmTags.WASHED_APRICORNS), "washed_apricorn not tagged");
        for (LidColor color : LidColor.values()) {
            var sap = FmFluids.APRICORN_SAP.get(color).getSource();
            check(h, sap.defaultFluidState().is(FmTags.ENAMEL.get(color)), sap + " not in enamel/" + color.id);
        }
        for (Ball ball : Ball.values()) {
            ResourceLocation finished = ResourceLocation.fromNamespaceAndPath("cobblemon", ball.cobblemonId);
            check(h, BuiltInRegistries.ITEM.containsKey(finished), "Cobblemon has no " + finished);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void languageFilesComplete(GameTestHelper h) {
        JsonObject en = lang("en_us");
        JsonObject ru = lang("ru_ru");
        Set<String> onlyEn = new TreeSet<>(en.keySet());
        onlyEn.removeAll(ru.keySet());
        Set<String> onlyRu = new TreeSet<>(ru.keySet());
        onlyRu.removeAll(en.keySet());
        check(h, onlyEn.isEmpty() && onlyRu.isEmpty(), "en_us/ru_ru differ. Only en: " + onlyEn + " only ru: " + onlyRu);

        Set<String> needed = new HashSet<>();
        BuiltInRegistries.ITEM.stream()
                .filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(FactorioMon.ID))
                .forEach(i -> needed.add(i.getDescriptionId()));
        FmFluids.all().forEach(f -> needed.add(f.getType().getDescriptionId()));
        FmFluids.all().forEach(f -> needed.add(((BaseFlowingFluid) f.getSource()).defaultFluidState().createLegacyBlock().getBlock().getDescriptionId()));
        for (Coat coat : Coat.values()) {
            needed.add(coat.translationKey());
        }
        needed.add(FmCreativeTab.TITLE_KEY);
        needed.add(WetBallLidItem.TOOLTIP_BASE);
        needed.add(WetBallLidItem.TOOLTIP_COAT);
        needed.add(WetBallLidItem.TOOLTIP_EMPTY);
        needed.add("factoriomon.configuration.calibrator.high.exactMax");
        needed.add("factoriomon.configuration.recipes.useNewAge.tooltip");
        needed.add("factoriomon.configuration.recipes.heldItemMode");
        needed.add("factoriomon.configuration.recipes.heldItemMode.tooltip");
        for (dev.factoriomon.config.HeldItemMode m : dev.factoriomon.config.HeldItemMode.values()) {
            needed.add(m.translationKey());
        }
        // Stage 2: Calibrator texts written by FmTexts (goggles, JEI, Ponder).
        needed.add("block.factoriomon.ball_calibrator");
        needed.add("factoriomon.goggles.calibrator.title");
        needed.add("factoriomon.goggles.calibrator.levers");
        needed.add("factoriomon.jei.calibrating.title");
        needed.add("factoriomon.jei.calibrating.overspeed_destroy");
        needed.add("factoriomon.window.low");
        needed.add("factoriomon.window.high_overcharged");
        needed.add("factoriomon.window.high_strict");
        needed.add("factoriomon.configuration.calibrator.highOvercharged.exactMax");
        needed.add("factoriomon.window.copper");
        needed.add("factoriomon.window.copper_fine");
        needed.add("factoriomon.jei.info.wind_gusts");
        needed.add("factoriomon.window.custom");
        for (dev.factoriomon.data.FmTexts.Scene scene : dev.factoriomon.data.FmTexts.PONDER_SCENES) {
            check(h, java.nio.file.Files.exists(net.neoforged.fml.ModList.get().getModFileById("factoriomon").getFile()
                    .findResource("assets/factoriomon/ponder/" + scene.id() + ".nbt")), "no schematic: " + scene.id());
            needed.add("factoriomon.ponder." + scene.id() + ".header");
            for (int i = 1; i <= scene.texts().size(); i++) {
                needed.add("factoriomon.ponder." + scene.id() + ".text_" + i);
            }
        }
        Set<String> missing = new TreeSet<>();
        for (String key : needed) {
            if (!en.has(key) || !ru.has(key)) {
                missing.add(key);
            }
        }
        check(h, missing.isEmpty(), "missing translations: " + missing);

        List<String> untranslated = new ArrayList<>();
        for (String key : ru.keySet()) {
            if (key.startsWith("item.") && ru.get(key).getAsString().equals(en.get(key).getAsString())) {
                untranslated.add(key);
            }
        }
        check(h, untranslated.isEmpty(), "Russian equals English: " + untranslated);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeTabListsEverything(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        CreativeModeTab tab = FmCreativeTab.MAIN.get();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess()));
        List<ItemStack> shown = List.copyOf(tab.getDisplayItems());

        int wet = FmCreativeTab.knownWetLids().size();
        boolean raids = net.neoforged.fml.ModList.get().isLoaded("cobblemonraiddens");
        int expected = ITEMS - 1 + wet + FLUIDS + BLOCKS - (raids ? 0 : 1); // 1.3.0: the charged raidite only with Raid Dens
        check(h, shown.size() == expected, "tab has " + shown.size() + " stacks, expected " + expected);
        Set<Item> items = new HashSet<>();
        shown.forEach(s -> items.add(s.getItem()));
        BuiltInRegistries.ITEM.stream()
                .filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(FactorioMon.ID))
                .filter(i -> !hidden().contains(i) && (raids || i != FmItems.CHARGED_RAIDITE.get()))
                .forEach(i -> check(h, items.contains(i), "not in tab: " + i));
        hidden().forEach(i -> check(h, !items.contains(i), "transitional item in the tab: " + i));
        long wetShown = shown.stream().filter(s -> s.is(FmItems.WET_BALL_LID.get())).count();
        check(h, wetShown == wet, "wet lid variants in tab: " + wetShown);
        check(h, shown.stream().filter(s -> s.is(FmItems.WET_BALL_LID.get())).allMatch(s -> s.has(FmComponents.COATING.get())),
                "a wet lid in the tab has no coating");
        h.succeed();
    }

    /** 1.3.0: the settings screen cuts names longer than 150 pixels; headings and mod marks must point at real options. */
    @GameTest(template = "empty")
    public static void settingsAreReadable(GameTestHelper h) throws java.io.IOException {
        List<com.electronwill.nightconfig.core.UnmodifiableConfig> specs = List.of(FmConfig.COMMON_SPEC.getSpec(), FmConfig.CLIENT_SPEC.getSpec(), FmConfig.SERVER_SPEC.getSpec());
        java.util.stream.Stream.concat(FmConfig.HEADINGS.keySet().stream(), FmConfig.NEEDS.keySet().stream())
                .forEach(path -> check(h, specs.stream().anyMatch(spec -> spec.contains(path)), "no option " + path));
        for (String lang : List.of("en_us", "ru_ru")) {
            JsonObject texts = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(net.neoforged.fml.ModList.get()
                    .getModFileById("factoriomon").getFile().findResource("assets/factoriomon/lang/" + lang + ".json"))).getAsJsonObject();
            for (var spec : specs) {
                readable(h, texts, spec, "", lang);
            }
            // The line under a name has room for about 40 letters.
            texts.entrySet().stream().filter(e -> e.getKey().startsWith("factoriomon.configuration.") && e.getKey().matches(".*\\.hint(\\.[a-z]+)?"))
                    .forEach(e -> check(h, e.getValue().getAsString().length() <= 40, lang + ": too long: " + e.getValue()));
        }
        h.succeed();
    }

    private static void readable(GameTestHelper h, JsonObject texts, com.electronwill.nightconfig.core.UnmodifiableConfig spec, String parent, String lang) {
        for (var entry : spec.entrySet()) {
            String path = parent + entry.getKey();
            String key = "factoriomon.configuration." + path;
            check(h, texts.has(key) && texts.has(key + ".tooltip"), lang + ": no text for " + path);
            check(h, texts.get(key).getAsString().length() <= 27, lang + ": too long: " + texts.get(key));
            if (entry.getRawValue() instanceof com.electronwill.nightconfig.core.UnmodifiableConfig section) {
                readable(h, texts, section, path + ".", lang);
            }
        }
    }

    private static List<Item> hidden() {
        return List.of(FmItems.UNFINISHED_EXP_CANDY.get(), FmItems.UNFINISHED_HELD_ITEM.get(), FmItems.UNFINISHED_BATTLE_ITEM.get(),
                FmItems.UNFINISHED_MEGA_STONE.get(), FmItems.UNFINISHED_MEGA_ACCESSORY.get());
    }

    // Data component

    @GameTest(template = "empty")
    public static void coatingCodecs(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        RegistryOps<JsonElement> ops = access.createSerializationContext(JsonOps.INSTANCE);
        Coating coating = Coating.of(FmItems.LIDS.get(LidColor.BLUE).get(), Coat.HYDROPHOBIC);

        JsonElement json = Coating.CODEC.encodeStart(ops, coating).getOrThrow();
        check(h, json.toString().equals("{\"base\":\"factoriomon:blue_ball_lid\",\"coat\":\"hydrophobic\"}"), "json: " + json);
        check(h, Coating.CODEC.parse(ops, json).getOrThrow().equals(coating), "json round trip");
        JsonElement bad = JsonParser.parseString("{\"base\":\"factoriomon:blue_ball_lid\",\"coat\":\"purple\"}");
        check(h, Coating.CODEC.parse(ops, bad).isError(), "unknown coat accepted");

        ItemStack stack = WetBallLidItem.withCoating(FmItems.WET_BALL_LID.get(), coating, 5);
        JsonElement saved = ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
        ItemStack loaded = ItemStack.CODEC.parse(ops, saved).getOrThrow();
        check(h, ItemStack.isSameItemSameComponents(stack, loaded) && loaded.getCount() == 5, "save round trip: " + saved);

        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        ItemStack.STREAM_CODEC.encode(buf, stack);
        ItemStack received = ItemStack.STREAM_CODEC.decode(buf);
        check(h, ItemStack.isSameItemSameComponents(stack, received), "network round trip");

        ItemStack other = WetBallLidItem.withCoating(FmItems.WET_BALL_LID.get(), Coating.of(FmItems.BLANK_BALL_LID.get(), Coat.RED), 1);
        check(h, !ItemStack.isSameItemSameComponents(stack, other), "different coatings stack together");
        check(h, WetBallLidItem.tint(other) == (0xFF000000 | LidColor.RED.rgb), "tint");
        h.succeed();
    }

    // Create 6.0.10 with component ingredients and results

    @GameTest(template = "empty")
    public static void spoutFillsBlankLidWithComponentResult(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ItemStack blank = new ItemStack(FmItems.BLANK_BALL_LID.get(), 2);
        check(h, FillingBySpout.canItemBeFilled(level, blank), "Spout does not accept a blank lid");

        for (LidColor color : List.of(LidColor.RED, LidColor.BLUE)) {
            FluidStack sap = new FluidStack((BaseFlowingFluid) FmFluids.APRICORN_SAP.get(color).getSource(), 1000);
            int need = FillingBySpout.getRequiredAmountForItem(level, blank, sap);
            check(h, need == 100, color + ": required " + need);
            ItemStack input = blank.copy();
            ItemStack result = FillingBySpout.fillItem(level, need, input, sap);
            Coating coating = result.get(FmComponents.COATING.get());
            check(h, result.is(FmItems.WET_BALL_LID.get()) && coating != null, color + ": result " + result);
            check(h, coating.equals(Coating.of(FmItems.BLANK_BALL_LID.get(), Coat.of(color))), color + ": coating " + coating);
            check(h, input.getCount() == 1 && sap.getAmount() == 900, color + ": input " + input + ", fluid left " + sap.getAmount());
        }
        FluidStack water = new FluidStack(Fluids.WATER, 1000);
        check(h, FillingBySpout.getRequiredAmountForItem(level, blank, water) != 100, "water fills a blank lid");
        h.succeed();
    }

    /**
     * 0.3.0: both fans fire a wet lid by its campfire recipe (FanFiringMixin), matched on the coating component;
     * everything else still goes to Create as before.
     */
    @GameTest(template = "empty")
    public static void fanBlastingAndSmokingMatchComponents(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ItemStack wetRed = wet(FmItems.BLANK_BALL_LID.get(), Coat.RED, 4);
        ItemStack wetAncient = wet(FmItems.APRICORN_BALL_LID.get(), Coat.RED, 3);
        // A coating that no recipe uses: green over a finished red lid.
        ItemStack wetGreen = wet(FmItems.LIDS.get(LidColor.RED).get(), Coat.GREEN, 1);
        ItemStack bare = new ItemStack(FmItems.WET_BALL_LID.get());

        for (var fan : List.of(AllFanProcessingTypes.BLASTING, AllFanProcessingTypes.SMOKING)) {
            check(h, fan.canProcess(wetRed, level), fan + " does not take the red wet lid");
            expect(h, fan.process(wetRed.copy(), level), FmItems.LIDS.get(LidColor.RED).get(), 4, fan + " on a blank lid");
            check(h, fan.canProcess(wetAncient, level), fan + " does not take the wet wooden lid");
            expect(h, fan.process(wetAncient.copy(), level), FmItems.COATED_LIDS.get(LidColor.RED).get(), 3, fan + " on a wooden lid");
        }

        check(h, !AllFanProcessingTypes.SMOKING.canProcess(wetGreen, level), "smoking takes a coating without recipe");
        check(h, !AllFanProcessingTypes.SMOKING.canProcess(bare, level), "smoking takes a wet lid without component");
        // Create's blasting fan destroys any non-fire-resistant item without a recipe: no recipe = burnt lid.
        List<ItemStack> burnt = AllFanProcessingTypes.BLASTING.process(wetGreen, level);
        check(h, burnt != null && burnt.isEmpty(), "a wet lid without a campfire recipe was not burnt: " + burnt);
        // Furnaces never fire lids; other items still reach Create's own recipes.
        for (RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> type
                : List.of(RecipeType.SMELTING, RecipeType.BLASTING, RecipeType.SMOKING)) {
            check(h, level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(wetRed), level).isEmpty(),
                    type + " has a recipe for a wet lid");
        }
        check(h, AllFanProcessingTypes.BLASTING.canProcess(new ItemStack(Items.RAW_IRON), level), "lava fan lost raw iron");
        check(h, AllFanProcessingTypes.SMOKING.canProcess(new ItemStack(Items.BEEF), level), "fire fan lost raw beef");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fanSplashingAndHauntingMatchComponents(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Item blueLid = FmItems.LIDS.get(LidColor.BLUE).get();
        ItemStack hydrophobic = wet(blueLid, Coat.HYDROPHOBIC, 2);
        ItemStack luminescent = wet(blueLid, Coat.LUMINESCENT, 3);

        check(h, AllFanProcessingTypes.SPLASHING.canProcess(hydrophobic, level), "splashing does not take the hydrophobic lid");
        expect(h, AllFanProcessingTypes.SPLASHING.process(hydrophobic, level), FmItems.SPECIAL_LIDS.get(Ball.DIVE).get(), 2, "splashing");
        check(h, !AllFanProcessingTypes.SPLASHING.canProcess(luminescent, level), "splashing takes the luminescent lid");
        check(h, AllFanProcessingTypes.HAUNTING.canProcess(luminescent, level), "haunting does not take the luminescent lid");
        expect(h, AllFanProcessingTypes.HAUNTING.process(luminescent, level), FmItems.SPECIAL_LIDS.get(Ball.MOON).get(), 3, "haunting");
        check(h, !AllFanProcessingTypes.HAUNTING.canProcess(hydrophobic, level), "haunting takes the hydrophobic lid");
        h.succeed();
    }

    /** What a client (and JEI on it) receives: the ingredient and Create's recipe after network sync. */
    @GameTest(template = "empty")
    public static void componentIngredientsSurviveSync(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var access = level.registryAccess();
        ItemStack wetRed = wet(FmItems.BLANK_BALL_LID.get(), Coat.RED, 1);
        ItemStack wetBlue = wet(FmItems.BLANK_BALL_LID.get(), Coat.BLUE, 1);

        Recipe<?> firing = recipe(level, fmId("campfire_cooking/red_ball_lid"));
        Ingredient ingredient = firing.getIngredients().get(0);
        check(h, ingredient.getCustomIngredient() instanceof DataComponentIngredient, "not a component ingredient: " + ingredient);
        ItemStack[] displayed = ingredient.getItems();
        check(h, displayed.length == 1 && ItemStack.isSameItemSameComponents(displayed[0], wetRed),
                "displayed stacks (JEI uses these): " + List.of(displayed));

        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ingredient);
        Ingredient synced = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
        check(h, synced.test(wetRed) && !synced.test(wetBlue), "synced ingredient matches wrongly");

        for (ResourceLocation id : List.of(fmId("splashing/dive_ball_lid"), fmId("filling/wet_ball_lid/red"))) {
            Recipe<?> original = recipe(level, id);
            Recipe<?> copy = roundTrip(original, access);
            check(h, copy.getIngredients().size() == original.getIngredients().size(), id + ": ingredients lost in sync");
            check(h, ItemStack.isSameItemSameComponents(copy.getResultItem(access), original.getResultItem(access)),
                    id + ": result changed in sync: " + copy.getResultItem(access));
        }
        Recipe<?> splashingCopy = roundTrip(recipe(level, fmId("splashing/dive_ball_lid")), access);
        check(h, splashingCopy.getIngredients().get(0).test(wet(FmItems.LIDS.get(LidColor.BLUE).get(), Coat.HYDROPHOBIC, 1)),
                "synced splashing recipe does not match");
        Recipe<?> fillingCopy = roundTrip(recipe(level, fmId("filling/wet_ball_lid/red")), access);
        check(h, fillingCopy.getResultItem(access).has(FmComponents.COATING.get()), "synced filling result lost its coating");
        h.succeed();
    }

    // Configs

    @GameTest(template = "empty")
    public static void configLoadOrder(GameTestHelper h) {
        check(h, ConfigLoadProbe.checked(), "the load probe condition was never evaluated");
        check(h, ConfigLoadProbe.commonLoadedAtFirstCheck(), "common config was not loaded at the first recipe load");
        check(h, !ConfigLoadProbe.serverLoadedAtFirstCheck(),
                "server config WAS loaded at the first recipe load: recipe flags could move to the server config");
        check(h, FmConfig.SERVER_SPEC.isLoaded(), "server config is not loaded after start");
        check(h, FmConfig.SERVER.low.min.get() == 32 && FmConfig.SERVER.high.exactMax.get() == 208 && FmConfig.SERVER.highOvercharged.exactMax.get() == 228 && FmConfig.SERVER.highStrict.exactMax.get() == 246, "server config values");
        var recipes = h.getLevel().getRecipeManager();
        check(h, recipes.byKey(testId("config_on")).isPresent(), "recipe with factoriomon:config useNewAge=true is missing");
        check(h, recipes.byKey(testId("config_off")).isEmpty(), "recipe with not(factoriomon:config) is present");
        h.succeed();
    }

    // Helpers

    private static void check(GameTestHelper h, boolean condition, String message) {
        if (!condition) {
            h.fail(message);
        }
    }

    private static long countTag(net.minecraft.tags.TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).map(set -> (long) set.size()).orElse(0L);
    }

    private static ItemStack wet(Item base, Coat coat, int count) {
        return WetBallLidItem.withCoating(FmItems.WET_BALL_LID.get(), Coating.of(base, coat), count);
    }

    private static void expect(GameTestHelper h, List<ItemStack> result, Item item, int count, String what) {
        check(h, result != null && result.size() == 1 && result.get(0).is(item) && result.get(0).getCount() == count,
                what + ": got " + result + ", expected " + count + " " + item);
    }

    private static ResourceLocation testId(String path) {
        return ResourceLocation.fromNamespaceAndPath("factoriomon_test", path);
    }

    private static ResourceLocation fmId(String path) {
        return FactorioMon.id(path);
    }

    private static Recipe<?> recipe(ServerLevel level, ResourceLocation id) {
        return level.getRecipeManager().byKey(id).map(RecipeHolder::value)
                .orElseThrow(() -> new IllegalStateException("recipe missing: " + id));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Recipe<?> roundTrip(Recipe<?> recipe, net.minecraft.core.RegistryAccess access) {
        RecipeSerializer serializer = recipe.getSerializer();
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        serializer.streamCodec().encode(buf, recipe);
        return (Recipe<?>) serializer.streamCodec().decode(buf);
    }

    private static JsonObject lang(String code) {
        String path = "/assets/" + FactorioMon.ID + "/lang/" + code + ".json";
        try (InputStream in = FactorioMon.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException(path + " not on the classpath: run ./gradlew runData");
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
