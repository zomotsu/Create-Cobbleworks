package dev.factoriomon.config;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.calibrator.CalibrationMath;
import dev.factoriomon.content.vat.VatMath;
import dev.factoriomon.content.worker.WorkerMath;
import dev.factoriomon.data.FmLang;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Two config files (DESIGN.md, section 6).
 * <ul>
 * <li>{@code config/factoriomon-common.toml}: flags that change which recipes exist (final balance: {@code recipes.bottleCapsSilver}, and {@code automation.healingMachineRequiresWrench}, read on the fly). Read by the
 * {@code factoriomon:config} recipe condition, so they must be loaded before the first datapack load.
 * NeoForge loads COMMON configs at mod construction.</li>
 * <li>{@code config/factoriomon-server.toml} is the base; {@code <world>/serverconfig/factoriomon-server.toml}, if it exists, overrides it
 * (NeoForge 21.1: {@code ServerLifecycleHooks.handleServerAboutToStart} calls {@code ConfigTracker.loadConfigs(SERVER, FMLPaths.CONFIGDIR, <world>/serverconfig)}).
 * All 71 keys are synchronised to clients for goggles and JEI. Numbers read on the fly by the Calibrator.
 * NeoForge loads SERVER configs in {@code ServerLifecycleHooks.handleServerAboutToStart}, after the world's
 * first datapack load, and {@code ModConfigSpec.ConfigValue.get()} throws before that. Hence the split.</li>
 * </ul>
 */
public final class FmConfig {
    public static final Common COMMON;
    public static final ModConfigSpec COMMON_SPEC;
    public static final Server SERVER;
    public static final ModConfigSpec SERVER_SPEC;

    static {
        FmLang.both("factoriomon.configuration.title", "Create: Cobbleworks Configuration", "Настройки Create: Cobbleworks");
        FmLang.both("factoriomon.configuration.section.factoriomon.common.toml", "Common settings", "Общие настройки");
        FmLang.both("factoriomon.configuration.section.factoriomon.common.toml.title", "Create: Cobbleworks: common settings",
                "Create: Cobbleworks: общие настройки");
        FmLang.both("factoriomon.configuration.section.factoriomon.server.toml", "World settings", "Настройки мира");
        FmLang.both("factoriomon.configuration.section.factoriomon.server.toml.title", "Create: Cobbleworks: world settings",
                "Create: Cobbleworks: настройки мира");

        var common = new ModConfigSpec.Builder().configure(Common::new);
        COMMON = common.getLeft();
        COMMON_SPEC = common.getRight();
        var server = new ModConfigSpec.Builder().configure(Server::new);
        SERVER = server.getLeft();
        SERVER_SPEC = server.getRight();
    }

    private FmConfig() {
    }

    public static final class Common {
        public final ModConfigSpec.BooleanValue disableCobblemonBallCrafting;
        /** 1.1.0: one plain Poké Ball at the crafting table while Cobblemon's own recipes are off. */
        public final ModConfigSpec.BooleanValue starterPokeBall;
        /** 1.1.0: "Next: …" in the tooltips of parts. */
        public final ModConfigSpec.BooleanValue nextStepHints;
        public final ModConfigSpec.BooleanValue useNewAge;
        public final ModConfigSpec.BooleanValue useDragonsPlusFreezing;
        public final ModConfigSpec.BooleanValue useDragonsPlusEnding;
        public final ModConfigSpec.BooleanValue evolutionStones;
        /** 0.9.0: Dragons Plus "Bulk Coloring" of the Red Card (paper under a fan behind liquid red dye). */
        public final ModConfigSpec.BooleanValue useDragonsPlusColoring;
        public final ModConfigSpec.BooleanValue createMachines;
        /** 0.9.0 (phase 5): Create: Slice & Dice's Slicer cuts the apricorn lids like the Saw. */
        public final ModConfigSpec.BooleanValue sliceAndDiceCutting;
        /** 0.9.0 (phase 5): the Golden Cap of Brendon's Bottle Caps on a sequenced assembly (with New Age; also read by {@code RecipeRemovals}). */
        public final ModConfigSpec.BooleanValue bottleCapsGolden;
        /** 0.9.0 (phase 5): three silver caps and a vitamin make one silver cap in a Basin (off by default). */
        public final ModConfigSpec.BooleanValue bottleCapsRemint;
        /**
         * 0.9.0 (final balance): the six silver caps of Brendon's Bottle Caps on expensive sequenced assemblies (a stamped blank, the
         * vitamin of the stat, mint leaves, diamonds, gilded enamel, 75 000 FE or a precision mechanism and an electron tube, the Press);
         * their crafting table recipes are removed (also read by {@code RecipeRemovals}). Off by default.
         */
        public final ModConfigSpec.BooleanValue bottleCapsSilver;
        /** 0.9.0 (phase 5): Tera Shards of any type are recycled into one type in a Basin (off by default). */
        public final ModConfigSpec.BooleanValue teraShardRecycling;
        /** 0.9.0: read by {@code RecipeRemovals}, not by a recipe condition, so it is not in {@link #flags}. */
        public final ModConfigSpec.BooleanValue replaceAbilityPatchRecipe;
        public final ModConfigSpec.BooleanValue cutRawApricorns;
        public final ModConfigSpec.EnumValue<CookingMode> cookingMode;
        public final ModConfigSpec.EnumValue<HeldItemMode> heldItemMode;
        public final ModConfigSpec.BooleanValue harvestApricorns;
        public final ModConfigSpec.BooleanValue keepApricornLeaves;
        public final ModConfigSpec.BooleanValue harvestBerries;
        public final ModConfigSpec.BooleanValue harvestHeartyGrains;
        public final ModConfigSpec.BooleanValue harvestRevivalHerbs;
        public final ModConfigSpec.BooleanValue harvestTumblestone;
        public final ModConfigSpec.BooleanValue cobblemonDisplaySources;
        public final ModConfigSpec.BooleanValue gildedChests;
        public final ModConfigSpec.BooleanValue campfirePots;
        public final ModConfigSpec.BooleanValue fossilMachines;
        public final ModConfigSpec.BooleanValue displayCases;
        /** 1.1.0: the TM Machine takes and gives items through funnels, chutes and Mechanical Arms. */
        public final ModConfigSpec.BooleanValue tmMachines;
        /** 0.9.0: Healing Machine takes Forge Energy (with Create: New Age) and charges in seconds instead of minutes. */
        public final ModConfigSpec.BooleanValue healingMachinePower;
        /** 0.9.0: the Restoration Tank takes organic slurry through pipes (a fluid capability); off: only items, as in 0.8.0. */
        public final ModConfigSpec.BooleanValue restorationTankSlurry;
        /** 0.9.0: the Restoration Tank takes Forge Energy and finishes sooner; since 1.1.0 without Create: New Age too. */
        public final ModConfigSpec.BooleanValue restorationTankPower;
        /**
         * 0.9.0 (final balance): only the Healing Machine ({@code cobblemon:healing_machine}, never the PC) gives its item when it is
         * dismantled with a Create Wrench (Shift + right click); broken any other way it drops nothing. Off by default; read on the fly.
         */
        public final ModConfigSpec.BooleanValue healingMachineRequiresWrench;
        /** Flags the {@code factoriomon:config} recipe condition can read, by name. */
        private final Map<String, ModConfigSpec.BooleanValue> flags = new LinkedHashMap<>();

        Common(ModConfigSpec.Builder b) {
            section(b, "recipes", "Recipes", "Рецепты",
                    "Change which recipes exist. Applied when datapacks load: restart the world or use /reload.",
                    "Меняют набор рецептов. Применяются при загрузке датапаков: перезапуск мира или /reload.");
            disableCobblemonBallCrafting = flag(b, "recipes.disableCobblemonBallCrafting", true,
                    "Replace Cobblemon's crafting table recipes of Poké Balls", "Убрать верстачные рецепты покеболов Cobblemon",
                    "Cobblemon's own crafting recipes of the 46 balls are replaced by conditional copies that exist only when this is off.",
                    "Рецепты 46 шаров Cobblemon на верстаке заменяются копиями, которые есть, только когда опция выключена.");
            starterPokeBall = flag(b, "recipes.starterPokeBall", true,
                    "Starter Poké Ball at the crafting table", "Стартовый покебол на верстаке",
                    "Four red apricorns and a copper ingot make one plain Poké Ball, so a new world can start without machines. "
                            + "The production line gives far more balls per apricorn. Works only while Cobblemon's own recipes are replaced.",
                    "Четыре красных априкорна и медный слиток дают один обычный покебол, чтобы начать мир без машин. "
                            + "Линия даёт намного больше шаров с априкорна. Работает, только пока рецепты Cobblemon убраны.");
            useNewAge = flag(b, "recipes.useNewAge", true,
                    "Use Create: New Age steps when it is installed", "Шаги Create: New Age, если он установлен",
                    "Off: recipes without the Energiser and without overcharged gold, as if New Age were missing.",
                    "Выключено: рецепты без Электризатора и заряженного золота, как будто New Age нет.");
            useDragonsPlusFreezing = flag(b, "recipes.useDragonsPlusFreezing", true,
                    "Allow Create: Dragons Plus freezing for Dive, Net and Lure lids", "Заморозка Create: Dragons Plus для крышек дайвбола, нетбола и люрбола",
                    "Off: only fan washing makes these lids.", "Выключено: эти крышки делаются только промывкой вентилятором.");
            useDragonsPlusEnding = flag(b, "recipes.useDragonsPlusEnding", true,
                    "Allow Create: Dragons Plus Dragon's Breath for the Dream lid, the Beast lid and Dragon Scale", "Драконье дыхание Create: Dragons Plus для крышек дримбола и бистбола и драконьей чешуи",
                    "Off: the Dream lid is made only by haunting, the Beast lid only with an echo shard, and the Dragon Scale is not made.",
                    "Выключено: крышка дримбола делается только призрачным огнём, крышка бистбола — только с эхо-осколком, драконья чешуя не делается.");
            useDragonsPlusColoring = flag(b, "recipes.useDragonsPlusColoring", true,
                    "Allow Create: Dragons Plus Bulk Coloring for the Red Card", "Массовая покраска Create: Dragons Plus для красной карточки",
                    "Off: the Red Card is made only by the Deployer (paper and red dye), as without Dragons Plus.",
                    "Выключено: красная карточка делается только автономным активатором (бумага и красный краситель), как без Dragons Plus.");
            evolutionStones = flag(b, "recipes.evolutionStones", false,
                    "Evolution stones on Create", "Камни эволюции на Create",
                    "On: crushing wheels make stones from every stone ore of Cobblemon and Mega Showdown (1.5 stones on average) and fans, "
                            + "a Mixer and the Energiser turn one stone into another. Off: stones come only from the ores, as in Cobblemon.",
                    "Включено: дробильные колёса делают камни из всех руд камней Cobblemon и Mega Showdown (в среднем 1,5 камня), "
                            + "а вентиляторы, смешиватель и электризатор превращают один камень в другой. Выключено: камни только из руд, как в Cobblemon.");
            createMachines = flag(b, "recipes.createMachines", false,
                    "Cobblemon machines on Create", "Машины Cobblemon на Create",
                    "On: the PC, Healing Machine, Fossil Analyzer, Monitor and Restoration Tank are pressed in a Basin and their crafting table "
                            + "recipes are removed. Off: the crafting table, as in Cobblemon.",
                    "Включено: ПК, лечебная машина, анализатор окаменелостей, отслеживатель данных и восстанавливающий резервуар прессуются в чаше, их верстачные "
                            + "рецепты убираются. Выключено: верстак, как в Cobblemon.");
            cutRawApricorns = flag(b, "recipes.cutRawApricorns", true,
                    "Saw raw apricorns into blank lids", "Распил сырых априкорнов в пустые крышки",
                    "Off (hardcore): the Saw cuts only washed apricorns, the by-product of apricorn sap in a Mixer, into blank lids and crumb.",
                    "Выключено (хардкор): пила режет на пустые крышки и крошку только мытые априкорны — побочный продукт априсока в смешивателе.");
            // 0.4.0 (DESIGN.md 17): one switch for both halves, so the campfire pot and our recipes never load together.
            texts("recipes.cookingMode", "Cooking of sweets and medicines", "Варка сладостей и лекарств",
                    "POT: Cobblemon's campfire pot as it is. CREATE: the campfire pot is switched off (its cooking and crafting "
                            + "recipes are removed, placed pots keep their items) and Create's Mixer, Compactor and sequenced "
                            + "assembly cook Exp. Candies, Rare Candy, stat candies, medicine, Revives, sweets and Fresh-Start Mochi; "
                            + "the Apothecary Vat brews the strong medicine, vitamins and X items. "
                            + "Seasoned dishes other than Poké Bait are not made in CREATE (the vat seasons the bait).",
                    "POT: котелок Cobblemon как есть. CREATE: котелок отключён (его рецепты варки и крафта убираются, "
                            + "поставленные котелки хранят предметы), а конфеты опыта, Редкую конфету, конфеты характеристик, "
                            + "лекарства, Оживления, сладости и Моти нового начала делают смешиватель, уплотнитель и сборочная линия Create, "
                            + "сильные лекарства, витамины и X-предметы — Аптечный чан. "
                            + "Блюда с приправами, кроме приманки, в CREATE не делаются (приманку приправляет чан).");
            for (CookingMode mode : CookingMode.values()) {
                FmLang.both(mode.translationKey(),
                        mode == CookingMode.POT ? "Cobblemon campfire pot" : "Create Basin and Mixer",
                        mode == CookingMode.POT ? "Котелок Cobblemon" : "Чаша и смешиватель Create");
            }
            cookingMode = b.comment("POT: Cobblemon's campfire pot as it is. CREATE: the campfire pot is switched off and "
                            + "Create's machines cook (Create: Cobbleworks recipes). Never both.")
                    .translation(key("recipes.cookingMode"))
                    .defineEnum("cookingMode", CookingMode.POT);
            // 0.5.0 (DESIGN.md 18): one switch for both halves, so the crafting table recipes of held items and our
            // lines never load together.
            texts("recipes.heldItemMode", "Held items", "Держимые предметы",
                    "VANILLA: held items of Cobblemon and Mega Showdown are made as those mods say. CREATE: their crafting "
                            + "table, smithing table and brewing stand recipes are removed and Create's lines make them: "
                            + "type boosters, weather rocks, EV items, evolution items and battle items on sequenced "
                            + "assembly, legendary orbs and drives on Mechanical Crafters.",
                    "VANILLA: держимые предметы Cobblemon и Mega Showdown делаются, как в этих модах. CREATE: их рецепты "
                            + "верстака, кузнечного стола и зельеварки убираются, и их делают линии Create: усилители типа, "
                            + "погодные камни, предметы EV, предметы эволюции и боевые предметы на сборочной линии, "
                            + "легендарные сферы и драйвы на механическом сборщике.");
            for (HeldItemMode mode : HeldItemMode.values()) {
                FmLang.both(mode.translationKey(),
                        mode == HeldItemMode.VANILLA ? "Crafting table and the mods' own recipes" : "Create lines",
                        mode == HeldItemMode.VANILLA ? "Верстак и рецепты модов" : "Линии Create");
            }
            heldItemMode = b.comment("VANILLA: the crafting table and the mods' own recipes. CREATE: those recipes are "
                            + "removed and Create's lines make held items (Create: Cobbleworks recipes). Never both.")
                    .translation(key("recipes.heldItemMode"))
                    .defineEnum("heldItemMode", HeldItemMode.VANILLA);
            // 0.9.0 (PLAN_090 1.2): the Ability Patch chain replaces the crafting table recipe of Mega Showdown
            replaceAbilityPatchRecipe = flag(b, "recipes.replaceAbilityPatchRecipe", true,
                    "Ability Patch only from the vat chain", "Пластырь способности только по цепочке чана",
                    "On: in cooking mode CREATE the crafting table recipe of Mega Showdown for the Ability Patch is removed, so only the "
                            + "chain of the Energiser (or an assembly), the Apothecary Vat and the ending (or the Mixer) makes it. "
                            + "Off, or in mode POT: the recipe of Mega Showdown stays. Without Mega Showdown there is nothing to remove.",
                    "Включено: в режиме варки CREATE верстачный рецепт пластыря способности из Mega Showdown убирается, и пластырь делает только "
                            + "цепочка электризатора (или сборки), Аптечного чана и обволакивания (или смешивателя). "
                            + "Выключено или в режиме POT: рецепт Mega Showdown остаётся. Без Mega Showdown снимать нечего.");
            // 0.9.0 (phase 5): soft compatibilities
            sliceAndDiceCutting = flag(b, "recipes.sliceAndDiceCutting", true,
                    "Create: Slice & Dice cuts apricorn lids", "Create: Slice & Dice режет крышки из априкорнов",
                    "On: the Slicer of Slice & Dice makes blank lids from apricorns and apricorn lids from stripped logs, like the Saw. "
                            + "Off, or without that mod: only the Saw.",
                    "Включено: резчик Slice & Dice делает пустые крышки из априкорнов и априкорновые крышки из очищенных брёвен, как пила. "
                            + "Выключено или без этого мода: только пила.");
            bottleCapsGolden = flag(b, "recipes.bottleCapsGolden", true,
                    "Golden Cap on a sequenced assembly", "Золотая крышка на сборочной линии",
                    "On (with Create: New Age and Brendon's Bottle Caps): the Golden Cap is assembled from six different silver caps, gilded enamel "
                            + "and a charge, and its crafting table recipe is removed. Without New Age the crafting table recipe stays. The silver caps are never touched.",
                    "Включено (с Create: New Age и Brendon's Bottle Caps): золотая крышка собирается из шести разных серебряных, позолоченной эмали "
                            + "и заряда, её верстачный рецепт убирается. Без New Age верстачный рецепт остаётся. Серебряные крышки не трогаются.");
            bottleCapsRemint = flag(b, "recipes.bottleCapsRemint", false,
                    "Remint silver caps 3 to 1", "Перечеканка серебряных крышек 3 к 1",
                    "On: a Basin turns three silver caps of any stat and the vitamin of the stat wanted into one cap of that stat. Needs Brendon's Bottle Caps.",
                    "Включено: чаша превращает три серебряные крышки любой характеристики и витамин нужной характеристики в одну крышку этой характеристики. Нужен Brendon's Bottle Caps.");
            bottleCapsSilver = flag(b, "recipes.bottleCapsSilver", false,
                    "Silver caps on expensive assembly lines", "Серебряные крышки на дорогих сборочных линиях",
                    "On (with Brendon's Bottle Caps): the crafting table recipes of the six silver caps are removed and each cap is assembled on a "
                            + "sequenced assembly: a stamped iron or sturdy blank, the vitamin of its stat, mint leaves and diamonds, gilded enamel, then "
                            + "75 000 FE in the Energiser (with Create: New Age) or a precision mechanism and an electron tube (without it), and a Press. "
                            + "Off: the crafting table, as in Bottle Caps.",
                    "Включено (с Brendon's Bottle Caps): верстачные рецепты шести серебряных крышек убираются, и каждая собирается на "
                            + "сборочной линии: штампованная железная или прочная заготовка, витамин своей характеристики, листья мяты и алмазы, "
                            + "позолоченная эмаль, затем 75 000 FE в электризаторе (с Create: New Age) или механизм точности и электронная лампа (без него) и пресс. "
                            + "Выключено: верстак, как в Bottle Caps.");
            teraShardRecycling = flag(b, "recipes.teraShardRecycling", false,
                    "Recycle Tera Shards", "Переработка тера-осколков",
                    "On: a Basin turns a gem and four Tera Shards of any type into six shards of the gem's type (the stonecutter of Mega Showdown "
                            + "gives two from the gem alone, so nothing appears from nowhere). Needs Mega Showdown.",
                    "Включено: чаша превращает самоцвет и четыре тера-осколка любого типа в шесть осколков типа самоцвета (камнерез Mega Showdown "
                            + "даёт два из одного самоцвета, так что из воздуха ничего не берётся). Нужен Mega Showdown.");
            b.pop();
            for (var value : List.of(disableCobblemonBallCrafting, useNewAge, useDragonsPlusFreezing, cutRawApricorns,
                    useDragonsPlusEnding, evolutionStones, createMachines, useDragonsPlusColoring, sliceAndDiceCutting,
                    bottleCapsGolden, bottleCapsRemint, bottleCapsSilver, teraShardRecycling, starterPokeBall)) {
                flags.put(value.getPath().get(value.getPath().size() - 1), value);
            }

            section(b, "hints", "Hints", "Подсказки",
                    "Help for new players.", "Помощь новичкам.");
            nextStepHints = flag(b, "hints.nextStep", true,
                    "Parts say what to do with them next", "Детали подсказывают следующий шаг",
                    "A line in the tooltip of lids, blanks, mechanisms, uncalibrated balls and scrap. Read on the client.",
                    "Строка в подсказке крышек, заготовок, механизмов, неоткалиброванных шаров и брака. Читается на клиенте.");
            b.pop();

            // 0.2.0 (DESIGN_0_2.md): Create machines with Cobblemon blocks. Read at use, not cached.
            section(b, "automation", "Create and Cobblemon blocks", "Create и блоки Cobblemon",
                    "Harvesters, Mechanical Arms, funnels and contraptions with Cobblemon blocks. Off: as without Create: Cobbleworks.",
                    "Комбайны, механические руки, шлюзы и движущиеся конструкции с блоками Cobblemon. Выключено: как без Create: Cobbleworks.");
            harvestApricorns = flag(b, "automation.harvestApricorns", true,
                    "Harvesters pick ripe apricorns", "Комбайн собирает спелые априкорны",
                    "Only ripe ones; the apricorn stays on the tree and grows again.",
                    "Только спелые; априкорн остаётся на дереве и растёт заново.");
            keepApricornLeaves = flag(b, "automation.keepApricornLeaves", true,
                    "Harvesters spare apricorn leaves", "Комбайн не срезает листья априкорнов",
                    "Off: harvesters cut apricorn leaves like other leaves, and the apricorns on them fall off.",
                    "Выключено: комбайн режет их как обычные листья, и априкорны на них падают.");
            harvestBerries = flag(b, "automation.harvestBerries", true,
                    "Harvesters pick ripe berries", "Комбайн собирает спелые ягоды",
                    "Berries with mutations, as by hand; the bush goes back to the flowering stage. Unripe bushes are left alone.",
                    "Ягоды с мутациями, как рукой; куст возвращается к цветению. Незрелые кусты не трогаются.");
            harvestHeartyGrains = flag(b, "automation.harvestHeartyGrains", true,
                    "Harvesters reap ripe hearty grains", "Комбайн жнёт спелые сытные злаки",
                    "The top half is reaped, the bottom half stays and grows again.",
                    "Срезается верхняя половина, нижняя остаётся и растёт заново.");
            harvestRevivalHerbs = flag(b, "automation.harvestRevivalHerbs", true,
                    "Harvesters cut ripe Revival Herbs", "Комбайн срезает спелую траву оживления",
                    "Only ripe ones; the herb regrows from age 0 and loses its mutation (a new mulch is needed). Off: Create cuts it its own way and the mutation stays.",
                    "Только спелую; трава отрастает с нуля и теряет мутацию (нужен новый мульч). Выключено: режет Create по-своему, и мутация остаётся.");
            harvestTumblestone = flag(b, "automation.harvestTumblestone", true,
                    "Harvesters pick Tumblestone", "Комбайн собирает кувыркамень",
                    "Only full-grown clusters of any colour; one stone is planted back and grows again beside lava or a magma block. Off: harvesters stop in front of it, as in Create.",
                    "Только выросшие друзы любого цвета; один камень сажается обратно и снова растёт рядом с лавой или блоком магмы. Выключено: комбайн упирается в него, как в Create.");
            gildedChests = flag(b, "automation.gildedChests", true,
                    "Gilded chests work with Create", "Позолоченные сундуки работают с Create",
                    "Funnels and chutes put in from any side but the bottom and take out only from below, as Cobblemon "
                            + "lets a hopper; Mechanical Arms and contraption storage use the whole chest. Never the Gimmighoul chest.",
                    "Шлюзы и жёлобы кладут с любой стороны, кроме низа, а забирают только снизу, как воронка у Cobblemon; "
                            + "механическая рука и хранилище движущихся конструкций работают со всем сундуком. Сундук Гиммигула — никогда.");
            campfirePots = flag(b, "automation.campfirePots", true,
                    "Campfire pots work with Create", "Котелки работают с Create",
                    "Ingredients into the grid, seasonings from above, only the cooked dish comes out.",
                    "Ингредиенты в сетку, приправы сверху, наружу выходит только готовое блюдо.");
            fossilMachines = flag(b, "automation.fossilMachines", true,
                    "Fossil machines work with Create", "Машина окаменелостей работает с Create",
                    "Fossils into the analyzer and organic material into the tank one at a time; returned items come out of the tank.",
                    "Окаменелости в анализатор и органика в резервуар по одной; из резервуара выходят возвращаемые предметы.");
            displayCases = flag(b, "automation.displayCases", true,
                    "Display cases work with funnels", "Витрины работают со шлюзами",
                    "One item in, taken out from below.", "Один предмет внутрь, забирается снизу.");
            tmMachines = flag(b, "automation.tmMachines", true,
                    "TM Machines work with Create", "ТМ станок работает с Create",
                    "Blank TMs and the ingredients of the chosen move go in, finished TMs come out: funnels, chutes, Mechanical Arms. The machine takes items only while it prints or has a redstone signal, as with a hopper.",
                    "Пустые ТМ и ингредиенты выбранного приёма кладутся внутрь, готовые ТМ забираются: шлюзы, жёлобы, механические руки. Станок принимает предметы, только пока печатает или получает сигнал редстоуна, как и от воронки.");
            healingMachinePower = flag(b, "automation.healingMachinePower", false,
                    "Healing Machine runs on Forge Energy", "Лечебная машина работает на Forge Energy",
                    "Off by default, so installing Create: New Age changes nothing about the Healing Machine. On, with Create: New Age: the "
                            + "Healing Machine takes energy from a connector in INERT mode and charges in seconds (see the "
                            + "healingMachine settings); without power it still charges on its own, in healingMachine.emergencySeconds "
                            + "(120 s by default). Off, or without New Age: the charging of Cobblemon, unchanged.",
                    "По умолчанию выключено, поэтому установка Create: New Age ничего не меняет в лечебной машине. Включено, с Create: New Age: "
                            + "лечебная машина берёт энергию от коннектора в режиме INERT и заряжается за секунды (см. настройки "
                            + "healingMachine); без питания она всё равно заряжается сама, за healingMachine.emergencySeconds "
                            + "(по умолчанию 120 с). Выключено или без New Age: родная зарядка Cobblemon без изменений.");
            restorationTankSlurry = flag(b, "automation.restorationTankSlurry", true,
                    "Restoration Tank takes organic slurry", "Восстанавливающий резервуар принимает питательную пульпу",
                    "Pipes and Spouts can fill the tank with Organic Slurry (25 mB per point of organic material, whole points only, "
                            + "not while it runs). Off: only items, as in Cobblemon.",
                    "Трубы и дозаторы могут заливать в резервуар питательную пульпу (25 мВ на очко органики, только целыми очками, "
                            + "не во время работы). Выключено: только предметы, как в Cobblemon.");
            restorationTankPower = flag(b, "automation.restorationTankPower", true,
                    "Restoration Tank runs on Forge Energy", "Восстанавливающий резервуар работает на Forge Energy",
                    "The tank takes energy, from Poké Generators, Create: New Age or other mods, and finishes faster while its buffer lasts (see the restorationTank "
                            + "settings); every stage of the restoration still shows. Off, or without energy: the speed of Cobblemon.",
                    "Резервуар берёт энергию от Поке-генераторов, Create: New Age или других модов и работает быстрее, пока хватает буфера (см. настройки restorationTank); "
                            + "каждая стадия восстановления по-прежнему видна. Выключено или без энергии: скорость Cobblemon.");
            healingMachineRequiresWrench = flag(b, "automation.healingMachineRequiresWrench", false,
                    "Healing Machine only by Create Wrench", "Лечебная машина только ключом Create",
                    "On: a Healing Machine broken with a pickaxe, a hand, a drill or an explosion drops nothing; Shift + right click with a Create "
                            + "Wrench takes it down and gives the item. Only the Healing Machine: the PC and every other block of Cobblemon are not touched. "
                            + "Read on the fly, no restart needed. Off: Cobblemon's drops.",
                    "Включено: лечебная машина, сломанная киркой, рукой, буром или взрывом, ничего не роняет; Shift + ПКМ ключом Create "
                            + "разбирает её и отдаёт предмет. Только лечебная машина: ПК и другие блоки Cobblemon не трогаются. "
                            + "Читается на лету, перезапуск не нужен. Выключено: дроп Cobblemon.");
            cobblemonDisplaySources = flag(b, "automation.cobblemonDisplaySources", true,
                    "Display Links read Cobblemon machines", "Табло Create читают машины Cobblemon",
                    "Healing Machine charge, Restoration Tank progress, TM Machine work and Pasture count. Off: these sources show nothing.",
                    "Заряд лечебной машины, ход восстанавливающего резервуара, работа ТМ станка и число покемонов на пастбище. Выключено: эти источники пусты.");
            b.pop();
        }

        public Map<String, ModConfigSpec.BooleanValue> flags() {
            return Collections.unmodifiableMap(flags);
        }
    }

    public static final class Server {
        public final ModConfigSpec.DoubleValue stressLight;
        public final ModConfigSpec.DoubleValue stressHeavy;
        public final ModConfigSpec.DoubleValue timeMultiplier;
        public final ModConfigSpec.IntValue enamelPerBall;
        public final Window low;
        public final Window high;
        public final Window highOvercharged;
        public final Window highStrict;
        public final Window copper;
        public final Window copperFine;
        public final ModConfigSpec.BooleanValue scrapEnabled;
        public final ModConfigSpec.DoubleValue scrapMultiplier;
        public final ModConfigSpec.DoubleValue yieldScale;
        public final ModConfigSpec.BooleanValue yieldLevers;

        Server(ModConfigSpec.Builder b) {
            section(b, "calibrator", "Ball Calibrator", "Калибратор шаров",
                    "Read on the fly, no reload needed.", "Читаются на лету, перезагрузка не нужна.");
            stressLight = number(b, "calibrator.stressLight", CalibrationMath.Settings.DEFAULTS.stressLight(), 0.0, 256.0,
                    "Stress, light mode (SU per RPM)", "Нагрузка, лёгкий режим (ен на об/мин)",
                    "Stress impact when idle or running a recipe of the low or a copper window.",
                    "Нагрузка в простое и на рецептах низких оборотов и медных окон.");
            stressHeavy = number(b, "calibrator.stressHeavy", CalibrationMath.Settings.DEFAULTS.stressHeavy(), 0.0, 256.0,
                    "Stress, heavy mode (SU per RPM)", "Нагрузка, тяжёлый режим (ен на об/мин)",
                    "Stress impact while running a high, overcharged or strict recipe.", "Нагрузка на рецептах высоких, заряженных и строгих оборотов.");
            timeMultiplier = number(b, "calibrator.timeMultiplier", CalibrationMath.Settings.DEFAULTS.timeMultiplier(), 0.1, 10.0,
                    "Processing time multiplier", "Множитель времени обработки",
                    "Base times: low window 100 ticks, high and overcharged 60, elite 200.", "Базовое время: низкие обороты 100 тиков, высокие и заряженные 60, элита 200.");
            enamelPerBall = integer(b, "calibrator.enamelPerBall", CalibrationMath.Settings.DEFAULTS.enamelPerBall(), 0, 1000,
                    "Boiled enamel per ball (mB)", "Варёной эмали на шар (мВ)",
                    "Taken from the Calibrator's tank for lever 2.", "Берётся из бака Калибратора для рычага 2.");
            low = new Window(b, "low", "Low", "низких оборотов", CalibrationMath.DEFAULT_LOW);
            high = new Window(b, "high", "High", "высоких оборотов", CalibrationMath.DEFAULT_HIGH);
            highOvercharged = new Window(b, "highOvercharged", "Overcharged", "заряженных шаров", CalibrationMath.DEFAULT_HIGH_OVERCHARGED);
            highStrict = new Window(b, "highStrict", "Strict", "строгих оборотов", CalibrationMath.DEFAULT_HIGH_STRICT);
            copper = new Window(b, "copper", "Copper", "медных шаров", CalibrationMath.DEFAULT_COPPER);
            copperFine = new Window(b, "copperFine", "Improved copper", "улучшенных медных шаров", CalibrationMath.DEFAULT_COPPER_FINE);
            b.pop();

            section(b, "scrap", "Scrap", "Брак", "Deformed casings from calibration.", "Деформированные корпуса при калибровке.");
            scrapEnabled = flag(b, "scrap.enabled", CalibrationMath.Settings.DEFAULTS.scrapEnabled(), "Scrap enabled", "Брак включён",
                    "Off: calibration never fails.", "Выключено: калибровка никогда не даёт брак.");
            scrapMultiplier = number(b, "scrap.multiplier", CalibrationMath.Settings.DEFAULTS.scrapMultiplier(), 0.0, 3.0, "Scrap chance multiplier", "Множитель шанса брака",
                    "Elite balls stay at 0 at any value.", "У элитных шаров брак 0 при любом значении.");
            b.pop();

            section(b, "yield", "Yield", "Выход", "Balls per calibration.", "Шаров за одну калибровку.");
            yieldScale = number(b, "yield.scale", CalibrationMath.Settings.DEFAULTS.yieldScale(), 0.1, 4.0, "Yield multiplier", "Множитель выхода",
                    "Result is never below 1.", "Результат не меньше 1.");
            yieldLevers = flag(b, "yield.levers", CalibrationMath.Settings.DEFAULTS.yieldLevers(), "Levers raise yield", "Рычаги повышают выход",
                    "Off: the yield is always the lever-0 value.", "Выключено: выход всегда как без рычагов.");
            b.pop();

            // 0.7.0 (DESIGN.md 22.3): the Apothecary Vat
            section(b, "apothecaryVat", "Apothecary Vat", "Аптечный чан",
                    "Read on the fly, no reload needed.", "Читаются на лету, перезагрузка не нужна.");
            texts("apothecaryVat.powerSource", "Power source", "Источник питания",
                    "AUTO: energy when Create: New Age is installed, else a Blaze Burner below. ENERGY: Forge Energy, tiers I-VI "
                            + "by the flow. HEAT: a lit Blaze Burner below is tier II, a superheated one tier IV, no energy. "
                            + "EITHER: the higher of the two. With HEAT, and with New Age installed, the recipe of tier V "
                            + "(the Ability Patch) cannot run: heat reaches tier IV at most.",
                    "AUTO: энергия, если установлен Create: New Age, иначе горелка снизу. ENERGY: Forge Energy, ступени I-VI "
                            + "по потоку. HEAT: горящая горелка снизу — ступень II, раскалённая — IV, без энергии. "
                            + "EITHER: большее из двух. При HEAT и установленном New Age рецепт ступени V "
                            + "(пластырь способности) не выполнится: тепло даёт ступень IV не выше.");
            for (VatPowerSource source : VatPowerSource.values()) {
                String[] names = switch (source) {
                    case AUTO -> new String[]{"Automatic", "Автоматически"};
                    case ENERGY -> new String[]{"Energy (FE)", "Энергия (FE)"};
                    case HEAT -> new String[]{"Blaze Burner", "Горелка"};
                    case EITHER -> new String[]{"Either, the higher", "Любой, что сильнее"};
                };
                FmLang.both(source.translationKey(), names[0], names[1]);
            }
            vatPowerSource = b.comment("AUTO: ENERGY with Create: New Age, HEAT without it. ENERGY, HEAT or EITHER.")
                    .translation(key("apothecaryVat.powerSource"))
                    .defineEnum("powerSource", VatPowerSource.AUTO);
            String[] roman = {"I", "II", "III", "IV", "V", "VI"};
            vatThresholds = new ModConfigSpec.IntValue[VatMath.TIERS];
            for (int t = 0; t < VatMath.TIERS; t++) {
                vatThresholds[t] = integer(b, "apothecaryVat.tier" + (t + 1), VatMath.DEFAULT_THRESHOLDS[t], 1, VatMath.MAX_RECEIVE,
                        "Tier " + roman[t] + ", FE per tick", "Ступень " + roman[t] + ", FE за тик",
                        "Drawn while the vat works at this tier (speed ×" + VatMath.MULTIPLIERS[t] + "). Must rise from tier to tier.",
                        "Расход чана на этой ступени (скорость ×" + VatMath.MULTIPLIERS[t] + "). Должен расти от ступени к ступени.");
            }
            vatTimeMultiplier = number(b, "apothecaryVat.timeMultiplier", 1.0, 0.1, 10.0,
                    "Processing time multiplier", "Множитель времени варки",
                    "Recipe times are given for tier I at 128 RPM.", "Время рецептов дано для ступени I и 128 об/мин.");
            b.pop();

            // 0.9.0 (PLAN_090 2.2): the Healing Machine on Forge Energy; read on the fly
            section(b, "healingMachine", "Healing Machine", "Лечебная машина",
                    "With Create: New Age and automation.healingMachinePower. Read on the fly, no reload needed.",
                    "С Create: New Age и automation.healingMachinePower. Читаются на лету, перезагрузка не нужна.");
            healingEmergencySeconds = number(b, "healingMachine.emergencySeconds", HealingSettings.DEFAULTS.emergencySeconds(), 1.0, 7200.0,
                    "Passive charge seconds", "Секунд пассивной зарядки",
                    "Without energy an empty machine charges in this many seconds (120 s = 2 min by default; 1.0.1).",
                    "Без энергии пустая машина заряжается за столько секунд (по умолчанию 120 с = 2 мин; с 1.0.1).");
            healingPoweredSeconds = number(b, "healingMachine.poweredSeconds", HealingSettings.DEFAULTS.poweredSeconds(), 0.5, 900.0,
                    "Seconds to charge with power", "Секунд зарядки с питанием",
                    "An empty machine charges this fast when its buffer is full.", "Пустая машина заряжается за столько, когда буфер полон.");
            healingFePerCharge = integer(b, "healingMachine.fePerCharge", HealingSettings.DEFAULTS.fePerCharge(), 100, 1_000_000,
                    "FE per charge unit", "FE на единицу заряда",
                    "A full machine (6 units) costs 6 x this: 12 000 FE by default.", "Полная машина (6 единиц) стоит 6 × это: по умолчанию 12 000 FE.");
            healingMaxReceive = integer(b, "healingMachine.maxReceive", HealingSettings.DEFAULTS.maxReceive(), 1, 1_000_000,
                    "Intake, FE per tick", "Приём, FE за тик", "At most this much goes into the buffer in one tick.",
                    "Не больше этого попадает в буфер за тик.");
            healingBuffer = integer(b, "healingMachine.buffer", HealingSettings.DEFAULTS.buffer(), 1000, 10_000_000,
                    "Buffer, FE", "Буфер, FE", "The machine stores this much energy.", "Машина хранит столько энергии.");
            b.pop();

            // 0.9.0 (PLAN_090 3.2): the Restoration Tank on slurry and Forge Energy; read on the fly
            section(b, "restorationTank", "Restoration Tank", "Восстанавливающий резервуар",
                    "With automation.restorationTankSlurry and restorationTankPower. Read on the fly, no reload needed.",
                    "С automation.restorationTankSlurry и restorationTankPower. Читаются на лету, перезагрузка не нужна.");
            restorationSlurryPerPoint = integer(b, "restorationTank.slurryPerPoint", RestorationSettings.DEFAULTS.slurryPerPoint(), 1, 1000,
                    "Slurry per point, mB", "Пульпы на очко, мВ",
                    "A full tank is 128 points: 3200 mB by default. Raw material is worth about 2 points per item.",
                    "Полный бак — 128 очков: по умолчанию 3200 мВ. Сырой предмет стоит около 2 очков.");
            restorationFePerExtraTick = integer(b, "restorationTank.fePerExtraTick", RestorationSettings.DEFAULTS.fePerExtraTick(), 1, 100_000,
                    "FE per extra tick", "FE за лишний тик",
                    "Each tick taken off the 14 400 of a restoration costs this much (about 691 200 FE per Pokémon by default).",
                    "Каждый снятый тик из 14 400 стоит столько (по умолчанию около 691 200 FE на покемона).");
            restorationMaxSpeedup = integer(b, "restorationTank.maxSpeedup", RestorationSettings.DEFAULTS.maxSpeedup(), 1, 8,
                    "Top speed-up", "Предел ускорения",
                    "At most this many times faster with a full buffer (4: 12 minutes become 3). 1 turns the speed-up off.",
                    "Не более чем во столько раз быстрее при полном буфере (4: 12 минут становятся тремя). 1 отключает ускорение.");
            restorationMaxReceive = integer(b, "restorationTank.maxReceive", RestorationSettings.DEFAULTS.maxReceive(), 1, 1_000_000,
                    "Intake, FE per tick", "Приём, FE за тик", "At most this much goes into the buffer in one tick.",
                    "Не больше этого попадает в буфер за тик.");
            restorationBuffer = integer(b, "restorationTank.buffer", RestorationSettings.DEFAULTS.buffer(), 1000, 10_000_000,
                    "Buffer, FE", "Буфер, FE", "The tank stores this much energy.", "Бак хранит столько энергии.");
            b.pop();

            // 1.1.0 (PLAN_110 6): Pokémon of a Pasture at work; read on the fly
            WorkerMath.Settings w = WorkerMath.Settings.DEFAULTS;
            section(b, "workers", "Pokémon at work", "Покемоны-рабочие",
                    "Pokémon at work: Dynamo, Treadmill, Hearth, Spring, Freezer. Read on the fly, no reload needed.", "Покемоны-рабочие: динамо, дорожка, очаг, родник, морозильник. Читаются на лету, перезагрузка не нужна.");
            workersEnabled = flag(b, "workers.enabled", w.enabled(), "Pokémon work", "Покемоны работают",
                    "Off: Poké Dynamos stand still and the other blocks rest too.", "Выключено: Поке-динамо и остальные блоки рабочих стоят.");
            workersSuPerLevel = number(b, "workers.suPerLevel", w.suPerLevel(), 0.1, 100.0, "Power per level", "Сила за уровень",
                    "SU per level (power for the other blocks), before type and stat. A Water Wheel gives 256 SU.",
                    "Единиц нагрузки (ен) за уровень (сила для остальных блоков), до множителей типа и характеристики. Водяное колесо даёт 256 ен.");
            workersMaxPerDynamo = integer(b, "workers.maxPerDynamo", w.maxPerDynamo(), 1, 16, "Workers per block", "Рабочих на блок",
                    "At most this many Pokémon work at one block.", "Не больше стольких покемонов работает у одного блока.");
            workersHungryMultiplier = number(b, "workers.hungryMultiplier", w.hungryMultiplier(), 0.0, 1.0, "Power without berries", "Сила без ягод",
                    "Share of the power a hungry crew gives. 1: berries are not needed.", "Доля силы голодной бригады. 1: ягоды не нужны.");
            workersTeamworkMultiplier = number(b, "workers.teamworkMultiplier", w.teamworkMultiplier(), 1.0, 4.0, "Teamwork", "Слаженность",
                    "Power multiplier of a full crew of one species. 1: no bonus.", "Множитель силы полной бригады одного вида. 1: без бонуса.");
            workersBerryMinutes = integer(b, "workers.berryMinutes", w.berryMinutes(), 1, 1440, "Minutes per berry", "Минут на ягоду",
                    "One berry feeds one Pokémon for this long, only while the shaft turns.", "Столько одна ягода кормит одного покемона, только пока вал крутится.");
            workersFavouriteMultiplier = number(b, "workers.favouriteMultiplier", w.favouriteMultiplier(), 1.0, 10.0, "Favourite berries", "Любимые ягоды",
                    "A berry the whole crew likes by nature feeds this many times longer. 1: taste does not matter.",
                    "Ягода, которую по характеру любит вся бригада, кормит во столько раз дольше. 1: вкус не важен.");
            workersHeatPower = integer(b, "workers.heatPower", w.heatPower(), 1, 1_000_000, "Hearth: power to heat", "Очаг: сила для нагрева",
                    "From this power the Poké Hearth heats like a lit Blaze Burner; below it only passively.",
                    "С этой силы Поке-очаг греет как горящая горелка всполоха, ниже — только пассивно.");
            workersSuperheatPower = integer(b, "workers.superheatPower", w.superheatPower(), 1, 1_000_000, "Hearth: power to superheat", "Очаг: сила для перегрева",
                    "From this power the Poké Hearth heats like a seething Blaze Burner.", "С этой силы Поке-очаг греет как раскалённая горелка всполоха.");
            workersWaterPower = number(b, "workers.waterPower", w.waterPower(), 0.1, 100_000.0, "Spring: power per mB", "Родник: сила на мВ",
                    "Power the Poké Spring needs for 1 mB of water per tick.", "Сколько силы нужно Поке-роднику на 1 мВ воды в тик.");
            workersIcePower = integer(b, "workers.icePower", w.icePower(), 1, 1_000_000, "Freezer: power per ice", "Морозильник: сила на лёд",
                    "Power the Poké Freezer needs for one block of ice per second.", "Сколько силы нужно Поке-морозильнику на один лёд в секунду.");
            workersEnergyPower = number(b, "workers.energyPower", w.energyPower(), 0.1, 100_000.0, "Generator: power per FE", "Генератор: сила на FE",
                    "Power the Poké Generator needs for 1 FE per tick.", "Сколько силы нужно Поке-генератору на 1 FE в тик.");
            workersOffline = flag(b, "workers.workWhenOwnerOffline", w.workWhenOwnerOffline(), "Work while the owner is offline", "Работать без владельца",
                    "Off: Pokémon stop working when their owner leaves the server.", "Выключено: покемоны не работают, когда владельца нет на сервере.");
            workersVisible = flag(b, "workers.visible", w.visible(), "Show Pokémon at work", "Показывать покемонов за работой",
                    "A Pokémon runs on the Poké Treadmill, breathes fire at the Poké Hearth, sprays water at the Poké Spring. Off: they work while they stroll around the Pasture.",
                    "Покемон бежит по Поке-дорожке, пускает огонь в Поке-очаг, льёт воду в Поке-родник. Выключено: они работают, гуляя у пастбища.");
            workersTreadmillMaxWidth = number(b, "workers.treadmillMaxWidth", w.treadmillMaxWidth(), 0.5, 4.0, "Treadmill: widest Pokémon", "Дорожка: самый широкий покемон",
                    "Wider Pokémon (in blocks) do not fit on the Poké Treadmill.", "Покемоны шире этого (в блоках) не помещаются на Поке-дорожку.");
            b.pop();
        }

        public final ModConfigSpec.EnumValue<VatPowerSource> vatPowerSource;
        public final ModConfigSpec.IntValue[] vatThresholds;
        public final ModConfigSpec.DoubleValue vatTimeMultiplier;
        /** 0.9.0: the Healing Machine on Forge Energy. */
        public final ModConfigSpec.DoubleValue healingEmergencySeconds;
        public final ModConfigSpec.DoubleValue healingPoweredSeconds;
        public final ModConfigSpec.IntValue healingFePerCharge;
        public final ModConfigSpec.IntValue healingMaxReceive;
        public final ModConfigSpec.IntValue healingBuffer;
        /** 0.9.0: the Restoration Tank on slurry and Forge Energy. */
        public final ModConfigSpec.IntValue restorationSlurryPerPoint;
        public final ModConfigSpec.IntValue restorationFePerExtraTick;
        public final ModConfigSpec.IntValue restorationMaxSpeedup;
        public final ModConfigSpec.IntValue restorationMaxReceive;
        public final ModConfigSpec.IntValue restorationBuffer;
        /** 1.1.0: Pokémon at work. */
        public final ModConfigSpec.BooleanValue workersEnabled;
        public final ModConfigSpec.DoubleValue workersSuPerLevel;
        public final ModConfigSpec.IntValue workersMaxPerDynamo;
        public final ModConfigSpec.DoubleValue workersHungryMultiplier;
        public final ModConfigSpec.DoubleValue workersTeamworkMultiplier;
        public final ModConfigSpec.IntValue workersBerryMinutes;
        public final ModConfigSpec.DoubleValue workersFavouriteMultiplier;
        public final ModConfigSpec.IntValue workersHeatPower;
        public final ModConfigSpec.IntValue workersSuperheatPower;
        public final ModConfigSpec.DoubleValue workersWaterPower;
        public final ModConfigSpec.IntValue workersIcePower;
        public final ModConfigSpec.DoubleValue workersEnergyPower;
        public final ModConfigSpec.BooleanValue workersOffline;
        /** 1.2.0: the Poké Treadmill. */
        public final ModConfigSpec.BooleanValue workersVisible;
        public final ModConfigSpec.DoubleValue workersTreadmillMaxWidth;
    }

    /** Current settings of the Pokémon at work; the defaults before the server config is loaded (as {@link #healing()}). */
    public static WorkerMath.Settings workers() {
        if (!SERVER_SPEC.isLoaded()) {
            return WorkerMath.Settings.DEFAULTS;
        }
        Server s = SERVER;
        return new WorkerMath.Settings(s.workersEnabled.get(), s.workersSuPerLevel.get(), s.workersMaxPerDynamo.get(),
                s.workersHungryMultiplier.get(), s.workersTeamworkMultiplier.get(), s.workersBerryMinutes.get(),
                s.workersFavouriteMultiplier.get(), s.workersHeatPower.get(), s.workersSuperheatPower.get(),
                s.workersWaterPower.get(), s.workersIcePower.get(), s.workersEnergyPower.get(), s.workersOffline.get(),
                s.workersVisible.get(), s.workersTreadmillMaxWidth.get());
    }

    /** Settings of the Restoration Tank (0.9.0, PLAN_090 3.2). */
    public record RestorationSettings(int slurryPerPoint, int fePerExtraTick, int maxSpeedup, int maxReceive, int buffer) {
        public static final RestorationSettings DEFAULTS = new RestorationSettings(25, 64, 4, 1024, 16_000);
    }

    /** Current Restoration Tank settings; the defaults before the server config is loaded (as {@link #healing()}). */
    public static RestorationSettings restoration() {
        if (!SERVER_SPEC.isLoaded()) {
            return RestorationSettings.DEFAULTS;
        }
        Server s = SERVER;
        return new RestorationSettings(s.restorationSlurryPerPoint.get(), s.restorationFePerExtraTick.get(),
                s.restorationMaxSpeedup.get(), s.restorationMaxReceive.get(), s.restorationBuffer.get());
    }

    /** Settings of the Healing Machine (0.9.0, PLAN_090 2.2). */
    public record HealingSettings(double emergencySeconds, double poweredSeconds, int fePerCharge, int maxReceive, int buffer) {
        public static final HealingSettings DEFAULTS = new HealingSettings(120.0, 5.0, 2000, 1024, 12_000);
    }

    /** Current Healing Machine settings; the defaults before the server config is loaded (as {@link #vat()}). */
    public static HealingSettings healing() {
        if (!SERVER_SPEC.isLoaded()) {
            return HealingSettings.DEFAULTS;
        }
        Server s = SERVER;
        return new HealingSettings(s.healingEmergencySeconds.get(), s.healingPoweredSeconds.get(), s.healingFePerCharge.get(),
                s.healingMaxReceive.get(), s.healingBuffer.get());
    }

    /** Settings of the Apothecary Vat; thresholds that do not rise fall back to the defaults. */
    public record VatSettings(VatPowerSource powerSource, int[] thresholds, double timeMultiplier) {
        public static final VatSettings DEFAULTS = new VatSettings(VatPowerSource.AUTO, VatMath.DEFAULT_THRESHOLDS.clone(), 1.0);
    }

    /** Current vat settings; the defaults before the server config is loaded (as {@link #calibrator()}). */
    public static VatSettings vat() {
        if (!SERVER_SPEC.isLoaded()) {
            return VatSettings.DEFAULTS;
        }
        int[] t = new int[VatMath.TIERS];
        for (int i = 0; i < t.length; i++) {
            t[i] = SERVER.vatThresholds[i].get();
        }
        return new VatSettings(SERVER.vatPowerSource.get(), VatMath.sane(t), SERVER.vatTimeMultiplier.get());
    }

    /** RPM window of the Calibrator; the exact window lies inside it (DESIGN.md, section 3.2). */
    public static final class Window {
        public final ModConfigSpec.IntValue min;
        public final ModConfigSpec.IntValue max;
        public final ModConfigSpec.IntValue exactMin;
        public final ModConfigSpec.IntValue exactMax;

        Window(ModConfigSpec.Builder b, String id, String labelEn, String labelRu, CalibrationMath.Window def) {
            int min = def.min();
            int max = def.max();
            int exactMin = def.exactMin();
            int exactMax = def.exactMax();
            String path = "calibrator." + id;
            section(b, path, labelEn + " window", "Окно " + labelRu, "Speeds in RPM, 1 to 256.", "Скорости в об/мин, от 1 до 256.");
            this.min = integer(b, path + ".min", min, 1, 256, "Lowest speed", "Нижняя граница", "Below it the recipe does not start.",
                    "Ниже рецепт не запускается.");
            this.max = integer(b, path + ".max", max, 1, 256, "Highest speed", "Верхняя граница",
                    "Above it: rejected, or destroyed for ancient balls.", "Выше: отказ, у древних шаров разрушение.");
            this.exactMin = integer(b, path + ".exactMin", exactMin, 1, 256, "Exact window, from", "Точное окно, от",
                    "Lever 3.", "Рычаг 3.");
            this.exactMax = integer(b, path + ".exactMax", exactMax, 1, 256, "Exact window, to", "Точное окно, до",
                    "Lever 3.", "Рычаг 3.");
            b.pop();
        }

        CalibrationMath.Window get() {
            return new CalibrationMath.Window(min.get(), max.get(), exactMin.get(), exactMax.get());
        }
    }

    /**
     * Current Calibrator settings. Before the server config is loaded (main menu, item tooltips, the first
     * datapack load) the defaults are returned: {@code ConfigValue.get()} would throw there. Clients receive the
     * server config of the world they join, so goggles and JEI on a client show the server's numbers.
     */
    public static CalibrationMath.Settings calibrator() {
        if (!SERVER_SPEC.isLoaded()) {
            return CalibrationMath.Settings.DEFAULTS;
        }
        Server s = SERVER;
        return new CalibrationMath.Settings(s.stressLight.get(), s.stressHeavy.get(), s.timeMultiplier.get(),
                s.enamelPerBall.get(), s.low.get(), s.high.get(), s.highOvercharged.get(), s.highStrict.get(), s.copper.get(), s.copperFine.get(),
                s.scrapEnabled.get(), s.scrapMultiplier.get(), s.yieldScale.get(), s.yieldLevers.get());
    }

    /**
     * {@code recipes.cookingMode}; its default ({@link CookingMode#POT}) when the common config is not loaded yet.
     * NeoForge loads COMMON configs at mod construction, before the first datapack load, so recipes and the pot filter
     * always see the file's value.
     */
    public static CookingMode cookingMode() {
        return !COMMON_SPEC.isLoaded() ? COMMON.cookingMode.getDefault() : COMMON.cookingMode.get();
    }

    /** {@code recipes.heldItemMode}; its default ({@link HeldItemMode#VANILLA}) when the common config is not loaded yet. */
    public static HeldItemMode heldItemMode() {
        return !COMMON_SPEC.isLoaded() ? COMMON.heldItemMode.getDefault() : COMMON.heldItemMode.get();
    }

    /** An {@code automation.*} flag; its default ({@code true}) when the common config is not loaded yet. */
    public static boolean on(ModConfigSpec.BooleanValue flag) {
        return !COMMON_SPEC.isLoaded() ? flag.getDefault() : flag.get();
    }

    // Helpers. Translation keys carry the full path: leaf names repeat (scrap.multiplier, yield.scale).

    private static String key(String path) {
        return FactorioMon.ID + ".configuration." + path;
    }

    private static void texts(String path, String en, String ru, String tipEn, String tipRu) {
        FmLang.both(key(path), en, ru);
        FmLang.both(key(path) + ".tooltip", tipEn, tipRu);
    }

    private static String leaf(String path) {
        return path.substring(path.lastIndexOf('.') + 1);
    }

    private static void section(ModConfigSpec.Builder b, String path, String en, String ru, String tipEn, String tipRu) {
        texts(path, en, ru, tipEn, tipRu);
        b.comment(tipEn).translation(key(path)).push(leaf(path));
    }

    private static ModConfigSpec.BooleanValue flag(ModConfigSpec.Builder b, String path, boolean def,
                                                   String en, String ru, String tipEn, String tipRu) {
        texts(path, en, ru, tipEn, tipRu);
        return b.comment(tipEn).translation(key(path)).define(leaf(path), def);
    }

    private static ModConfigSpec.DoubleValue number(ModConfigSpec.Builder b, String path, double def, double min, double max,
                                                    String en, String ru, String tipEn, String tipRu) {
        texts(path, en, ru, tipEn, tipRu);
        return b.comment(tipEn).translation(key(path)).defineInRange(leaf(path), def, min, max);
    }

    private static ModConfigSpec.IntValue integer(ModConfigSpec.Builder b, String path, int def, int min, int max,
                                                  String en, String ru, String tipEn, String tipRu) {
        texts(path, en, ru, tipEn, tipRu);
        return b.comment(tipEn).translation(key(path)).defineInRange(leaf(path), def, min, max);
    }
}
