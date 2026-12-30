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
    /** 1.7.0: what each player chooses for themselves. */
    public static final Client CLIENT;
    public static final ModConfigSpec CLIENT_SPEC;
    public static final Server SERVER;
    public static final ModConfigSpec SERVER_SPEC;
    /** 1.3.0: headings of the settings screen: path of the option that opens a group, translation key. */
    public static final Map<String, String> HEADINGS = new LinkedHashMap<>();
    /** 1.3.0: options that do nothing without another mod: path, mod id. */
    public static final Map<String, String> NEEDS = Map.ofEntries(Map.entry("recipes.useNewAge", "create_new_age"),
            Map.entry("recipes.useDragonsPlusFreezing", "create_dragons_plus"), Map.entry("recipes.useDragonsPlusEnding", "create_dragons_plus"),
            Map.entry("recipes.useDragonsPlusColoring", "create_dragons_plus"), Map.entry("recipes.sliceAndDiceCutting", "sliceanddice"),
            Map.entry("recipes.replaceAbilityPatchRecipe", "mega_showdown"), Map.entry("recipes.teraShardRecycling", "mega_showdown"),
            Map.entry("recipes.formLine", "mega_showdown"),
            Map.entry("recipes.bottleCapsGolden", "brendons_bottlecaps"), Map.entry("recipes.bottleCapsSilver", "brendons_bottlecaps"),
            Map.entry("recipes.bottleCapsRemint", "brendons_bottlecaps"), Map.entry("recipes.raidDensLine", "cobblemonraiddens"),
            Map.entry("automation.healingMachinePower", "create_new_age"));

    static {
        FmLang.both("factoriomon.configuration.title", "Create: Cobbleworks Configuration", "Настройки Create: Cobbleworks");
        FmLang.both("factoriomon.configuration.section.factoriomon.common.toml", "Recipes and automation", "Рецепты и автоматизация");
        FmLang.both("factoriomon.configuration.section.factoriomon.common.toml.title", "Recipes and automation", "Рецепты и автоматизация");
        FmLang.both("factoriomon.configuration.section.factoriomon.client.toml", "Map of the radar", "Карта радара");
        FmLang.both("factoriomon.configuration.section.factoriomon.client.toml.title", "Map of the radar", "Карта радара");
        FmLang.both("factoriomon.configuration.section.factoriomon.server.toml", "Machines and Pokémon: numbers", "Машины и покемоны: числа");
        FmLang.both("factoriomon.configuration.section.factoriomon.server.toml.title", "Machines and Pokémon", "Машины и покемоны");
        FmLang.both(key("default"), "Default: %s", "По умолчанию: %s");
        FmLang.both(key("needs"), "Needs %s. It is not installed, so this does nothing now.", "Нужен мод %s. Он не установлен, поэтому сейчас настройка ничего не меняет.");
        FmLang.both(key("reenter"), "Applies after you enter the world again.", "Подействует, когда снова зайдёте в мир.");

        FmConfigHints.register();

        var common = new ModConfigSpec.Builder().configure(Common::new);
        COMMON = common.getLeft();
        COMMON_SPEC = common.getRight();
        var client = new ModConfigSpec.Builder().configure(Client::new);
        CLIENT = client.getLeft();
        CLIENT_SPEC = client.getRight();
        var server = new ModConfigSpec.Builder().configure(Server::new);
        SERVER = server.getLeft();
        SERVER_SPEC = server.getRight();
    }

    private FmConfig() {
    }

    public static final class Client {
        public final ModConfigSpec.EnumValue<MapRange> radarMapRange;

        Client(ModConfigSpec.Builder b) {
            String en = "How much of your render distance the map of the Pokémon Radar shows. Less is easier for the computer. The radar still tells you about Pokémon further away.";
            texts("radarMapRange", "Map distance", "Дальность карты", en,
                    "Какую часть вашей прогрузки показывает карта радара. Чем меньше, тем легче компьютеру. О покемонах дальше края радар всё равно подскажет.");
            FmLang.both(key("radarMapRange.quarter"), "25%", "25%");
            FmLang.both(key("radarMapRange.half"), "50%", "50%");
            FmLang.both(key("radarMapRange.most"), "75%", "75%");
            FmLang.both(key("radarMapRange.full"), "100%", "100%");
            radarMapRange = b.comment(en).translation(key("radarMapRange")).defineEnum("radarMapRange", MapRange.FULL);
        }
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
        /** 1.3.0: the raid line for Cobblemon Raid Dens (also read by {@code RecipeRemovals}). */
        public final ModConfigSpec.BooleanValue raidDensLine;
        /** 0.9.0 (phase 5): Tera Shards of any type are recycled into one type in a Basin (off by default). */
        public final ModConfigSpec.BooleanValue teraShardRecycling;
        /** 1.3.0: the form items of Mega Showdown on Create's machines. */
        public final ModConfigSpec.BooleanValue formLine;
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
                    "Which recipes exist. Leave and enter the world (or use /reload) after a change.",
                    "Какие рецепты есть в игре. После изменения перезайдите в мир (или введите /reload).");

            heading("recipes.disableCobblemonBallCrafting", "Main", "Главное");
            disableCobblemonBallCrafting = flag(b, "recipes.disableCobblemonBallCrafting", true,
                    "Poké Balls only on lines", "Покеболы только на линии",
                    "On: Cobblemon's 46 Poké Balls cannot be made at the crafting table, only on the lines of this mod. "
                            + "Off: the crafting table works too.",
                    "Вкл: 46 покеболов Cobblemon нельзя сделать на верстаке, только на линиях этого мода. "
                            + "Выкл: верстак тоже работает.");
            starterPokeBall = flag(b, "recipes.starterPokeBall", true,
                    "Starter Poké Ball", "Стартовый покебол",
                    "On: one plain Poké Ball can be made at the crafting table from four red apricorns and a copper ingot, to start without machines. "
                            + "Only matters while \"Poké Balls only on lines\" is on.",
                    "Вкл: один обычный покебол можно сделать на верстаке из четырёх красных априкорнов и медного слитка, чтобы начать без машин. "
                            + "Важно, только когда включено «Покеболы только на линии».");
            cutRawApricorns = flag(b, "recipes.cutRawApricorns", true,
                    "Saw raw apricorns", "Пилить сырые априкорны",
                    "On: the Saw cuts any apricorn into blank lids. Off (harder): only washed apricorns, which are left over from making apricorn sap.",
                    "Вкл: пила режет на пустые крышки любые априкорны. Выкл (сложнее): только мытые, которые остаются после варки априсока.");
            // 0.4.0 (DESIGN.md 17): one switch for both halves, so the campfire pot and our recipes never load together.
            String cookEn = "Campfire pot (POT): as in Cobblemon. Create machines (CREATE): the pot is switched off, and medicine, candies, sweets and vitamins are made "
                    + "by the Mixer, the Compactor, assembly lines and the Apothecary Vat. Pots already placed keep their items. "
                    + "Of the seasoned dishes only Poké Bait can be made then.";
            texts("recipes.cookingMode", "Medicine and candies", "Лекарства и конфеты", cookEn,
                    "Котелок (POT): как в Cobblemon. Машины Create (CREATE): котелок отключён, а лекарства, конфеты, сладости и витамины делают "
                            + "смешиватель, уплотнитель, сборочные линии и Аптечный чан. Уже стоящие котелки хранят свои предметы. "
                            + "Из блюд с приправами тогда делается только приманка.");
            for (CookingMode mode : CookingMode.values()) {
                FmLang.both(mode.translationKey(), mode == CookingMode.POT ? "Campfire pot" : "Create machines",
                        mode == CookingMode.POT ? "Котелок" : "Машины Create");
            }
            cookingMode = b.comment(cookEn).translation(key("recipes.cookingMode")).defineEnum("cookingMode", CookingMode.POT);
            // 0.5.0 (DESIGN.md 18): one switch for both halves, so the crafting table recipes of held items and our
            // lines never load together.
            String heldEn = "Crafting table (VANILLA): held items are made as Cobblemon and Mega Showdown say. Create machines (CREATE): those recipes are removed, "
                    + "and held items, mega stones and form items are made only on Create's machines.";
            texts("recipes.heldItemMode", "Held items", "Держимые предметы", heldEn,
                    "Верстак (VANILLA): держимые предметы делаются, как в Cobblemon и Mega Showdown. Машины Create (CREATE): те рецепты убраны, "
                            + "держимые предметы, мегакамни и предметы форм делаются только на машинах Create.");
            for (HeldItemMode mode : HeldItemMode.values()) {
                FmLang.both(mode.translationKey(), mode == HeldItemMode.VANILLA ? "Crafting table" : "Create machines",
                        mode == HeldItemMode.VANILLA ? "Верстак" : "Машины Create");
            }
            heldItemMode = b.comment(heldEn).translation(key("recipes.heldItemMode")).defineEnum("heldItemMode", HeldItemMode.VANILLA);
            createMachines = flag(b, "recipes.createMachines", false,
                    "Machines in a Basin", "Машины Cobblemon в чаше",
                    "On: the PC, Healing Machine, Fossil Analyzer, Monitor and Restoration Tank are pressed in a Basin and not made at the crafting table. "
                            + "Off: the crafting table, as in Cobblemon.",
                    "Вкл: ПК, лечебная машина, анализатор окаменелостей, отслеживатель данных и восстанавливающий резервуар прессуются в чаше, а не делаются на верстаке. "
                            + "Выкл: верстак, как в Cobblemon.");
            evolutionStones = flag(b, "recipes.evolutionStones", false,
                    "Evolution stones on Create", "Камни эволюции на Create",
                    "On: Crushing Wheels get about 1.5 stones from an ore, and machines turn one stone into another. Off: stones come only from ores, as in Cobblemon.",
                    "Вкл: дробильные колёса дают около 1,5 камня из руды, а машины превращают один камень в другой. Выкл: камни только из руд, как в Cobblemon.");

            heading("recipes.useNewAge", "Create: New Age", "Create: New Age");
            useNewAge = flag(b, "recipes.useNewAge", true,
                    "Recipes with charging", "Рецепты с зарядкой",
                    "On: some recipes need the Energiser and overcharged gold. Off: they are made without energy, as if the mod were missing.",
                    "Вкл: часть рецептов требует Электризатор и заряженное золото. Выкл: они делаются без энергии, как будто этого мода нет.");

            heading("recipes.useDragonsPlusFreezing", "Create: Dragons Plus", "Create: Dragons Plus");
            useDragonsPlusFreezing = flag(b, "recipes.useDragonsPlusFreezing", true,
                    "Freezing of lids", "Заморозка крышек",
                    "On: Dive, Net and Lure Ball lids can also be made by fan freezing. Off: only by fan washing.",
                    "Вкл: крышки дайвбола, нетбола и люрбола можно делать и заморозкой под вентилятором. Выкл: только промывкой.");
            useDragonsPlusEnding = flag(b, "recipes.useDragonsPlusEnding", true,
                    "Dragon's Breath", "Драконье дыхание",
                    "On: Dragon's Breath is used for the lids of the Dream and Beast Balls and for the Dragon Scale. Off: the Dream lid is made only by haunting, "
                            + "the Beast lid only with an echo shard, and the Dragon Scale is not made.",
                    "Вкл: драконьим дыханием делают крышки дримбола и бистбола и драконью чешую. Выкл: крышка дримбола только призрачным огнём, "
                            + "крышка бистбола только с эхо-осколком, а чешуя не делается.");
            useDragonsPlusColoring = flag(b, "recipes.useDragonsPlusColoring", true,
                    "Red Card by fan dyeing", "Покраска карточки",
                    "On: the Red Card can also be made by dyeing paper under a fan. Off: only by a Deployer with red dye.",
                    "Вкл: красную карточку можно делать и покраской бумаги под вентилятором. Выкл: только автономным активатором с красным красителем.");

            heading("recipes.sliceAndDiceCutting", "Create: Slice & Dice", "Create: Slice & Dice");
            sliceAndDiceCutting = flag(b, "recipes.sliceAndDiceCutting", true,
                    "Slicer cuts lids", "Резчик режет крышки",
                    "On: the Slicer cuts apricorns and stripped logs into lids, like the Saw. Off: only the Saw.",
                    "Вкл: резчик делает крышки из априкорнов и очищенных брёвен, как пила. Выкл: только пила.");

            heading("recipes.replaceAbilityPatchRecipe", "Mega Showdown", "Mega Showdown");
            // 0.9.0 (PLAN_090 1.2): the Ability Patch chain replaces the crafting table recipe of Mega Showdown
            replaceAbilityPatchRecipe = flag(b, "recipes.replaceAbilityPatchRecipe", true,
                    "Ability Patch from the vat", "Пластырь только из чана",
                    "On: the Ability Patch is made only by the chain with the Apothecary Vat, not at the crafting table. "
                            + "Only matters while \"Medicine and candies\" is set to Create machines. Off: the crafting table recipe stays.",
                    "Вкл: пластырь способности делается только цепочкой с Аптечным чаном, а не на верстаке. "
                            + "Важно, только когда в «Лекарства и конфеты» выбраны машины Create. Выкл: рецепт на верстаке остаётся.");
            teraShardRecycling = flag(b, "recipes.teraShardRecycling", false,
                    "Recycle Tera Shards", "Переработка тера-осколков",
                    "On: a Basin turns a gem and four Tera Shards of any type into six shards of the gem's type.",
                    "Вкл: чаша превращает самоцвет и четыре тера-осколка любого типа в шесть осколков типа самоцвета.");

            formLine = flag(b, "recipes.formLine", true,
                    "Form items on a line", "Предметы форм на линии",
                    "On: machines make the plates of Arceus, the memories of Silvally, the orbs, masks and other form items that Mega Showdown has no recipe for. "
                            + "Off: they come only from other mods.",
                    "Вкл: машины делают плиты Арсеуса, диски памяти Сильвалли, сферы, маски и другие предметы форм, для которых в Mega Showdown нет рецептов. "
                            + "Выкл: их дают только другие моды.");

            heading("recipes.bottleCapsGolden", "Brendon's Bottle Caps", "Brendon's Bottle Caps");
            bottleCapsGolden = flag(b, "recipes.bottleCapsGolden", true,
                    "Golden Cap on a line", "Золотая крышка на линии",
                    "On: the Golden Cap is made on an assembly line from six different silver caps, gilded enamel and a charge, not at the crafting table. "
                            + "Needs Create: New Age too; without it the crafting table recipe stays.",
                    "Вкл: золотая крышка собирается на линии из шести разных серебряных, позолоченной эмали и заряда, а не на верстаке. "
                            + "Нужен ещё и Create: New Age, без него остаётся рецепт на верстаке.");
            bottleCapsSilver = flag(b, "recipes.bottleCapsSilver", false,
                    "Silver caps on a line", "Серебряные на линии",
                    "On: silver caps are made on expensive assembly lines (a stamped blank, a vitamin, mint leaves, diamonds, gilded enamel and a charge), "
                            + "not at the crafting table. Off: the crafting table, as in Bottle Caps.",
                    "Вкл: серебряные крышки собираются на дорогих линиях (штампованная заготовка, витамин, листья мяты, алмазы, позолоченная эмаль и заряд), "
                            + "а не на верстаке. Выкл: верстак, как в Bottle Caps.");
            bottleCapsRemint = flag(b, "recipes.bottleCapsRemint", false,
                    "Swap silver caps 3 to 1", "Обмен серебряных 3 на 1",
                    "On: a Basin turns any three silver caps and a vitamin into one cap of that vitamin's stat.",
                    "Вкл: чаша превращает любые три серебряные крышки и витамин в одну крышку характеристики этого витамина.");

            heading("recipes.raidDensLine", "Cobblemon Raid Dens", "Cobblemon Raid Dens");
            raidDensLine = flag(b, "recipes.raidDensLine", true,
                    "Cheers and Wishing Pieces", "Крики и осколки желаний",
                    "On: machines make cheers and Wishing Pieces from raidite, and the Wishing Pieces from 3 and from 5 stars are no longer made at the crafting table. "
                            + "Off: as in Raid Dens.",
                    "Вкл: машины делают из рейдита крики и осколки желаний, а осколки от 3 и от 5 звёзд больше не делаются на верстаке. "
                            + "Выкл: как в Raid Dens.");
            b.pop();
            for (var value : List.of(disableCobblemonBallCrafting, useNewAge, useDragonsPlusFreezing, cutRawApricorns,
                    useDragonsPlusEnding, evolutionStones, createMachines, useDragonsPlusColoring, sliceAndDiceCutting,
                    bottleCapsGolden, bottleCapsRemint, bottleCapsSilver, teraShardRecycling, starterPokeBall, raidDensLine, formLine)) {
                flags.put(value.getPath().get(value.getPath().size() - 1), value);
            }

            // 0.2.0 (DESIGN_0_2.md): Create machines with Cobblemon blocks. Read at use, not cached.
            section(b, "automation", "Create and Cobblemon", "Create и Cobblemon",
                    "Which Cobblemon blocks Create's machines work with. Applies at once; funnels and pipes already placed may need the world to be entered again.",
                    "С какими блоками Cobblemon работают машины Create. Действует сразу; уже стоящим шлюзам и трубам может понадобиться перезаход в мир.");

            heading("automation.harvestApricorns", "Harvester", "Комбайн");
            harvestApricorns = flag(b, "automation.harvestApricorns", true,
                    "Pick apricorns", "Собирать априкорны",
                    "On: harvesters pick ripe apricorns, and new ones grow on the tree.",
                    "Вкл: комбайн собирает спелые априкорны, на дереве растут новые.");
            keepApricornLeaves = flag(b, "automation.keepApricornLeaves", true,
                    "Spare apricorn leaves", "Беречь листья априкорна",
                    "On: harvesters do not cut apricorn leaves. Off: they cut them, and the apricorns on them fall off.",
                    "Вкл: комбайн не срезает листья априкорна. Выкл: срезает, и априкорны на них падают.");
            harvestBerries = flag(b, "automation.harvestBerries", true,
                    "Pick berries", "Собирать ягоды",
                    "On: harvesters pick ripe berries, with mutations, as by hand. The bush stays.",
                    "Вкл: комбайн собирает спелые ягоды, с мутациями, как рукой. Куст остаётся.");
            harvestHeartyGrains = flag(b, "automation.harvestHeartyGrains", true,
                    "Reap hearty grains", "Жать сытные злаки",
                    "On: harvesters reap the ripe top half, and the bottom half grows again.",
                    "Вкл: комбайн срезает спелую верхнюю половину, нижняя растёт заново.");
            harvestRevivalHerbs = flag(b, "automation.harvestRevivalHerbs", true,
                    "Cut Revival Herbs", "Срезать траву оживления",
                    "On: harvesters cut only ripe herbs; the herb grows again but loses its mutation. Off: Create cuts it its own way, and the mutation stays.",
                    "Вкл: комбайн срезает только спелую траву; она отрастает, но теряет мутацию. Выкл: Create режет по-своему, и мутация остаётся.");
            harvestTumblestone = flag(b, "automation.harvestTumblestone", true,
                    "Pick Tumblestone", "Собирать кувыркамень",
                    "On: harvesters pick full-grown clusters and plant one stone back. It grows beside lava or a magma block. Off: harvesters stop in front of it.",
                    "Вкл: комбайн собирает выросшие друзы и сажает один камень обратно. Он растёт рядом с лавой или блоком магмы. Выкл: комбайн упирается в него.");

            heading("automation.gildedChests", "Funnels, arms and pipes", "Шлюзы, руки и трубы");
            gildedChests = flag(b, "automation.gildedChests", true,
                    "Gilded chests", "Позолоченные сундуки",
                    "On: funnels and chutes put items in from any side but the bottom and take them from below; Mechanical Arms and contraptions work too. "
                            + "Never the Gimmighoul chest.",
                    "Вкл: шлюзы и жёлобы кладут с любой стороны, кроме низа, а забирают снизу; механические руки и движущиеся конструкции тоже работают. "
                            + "Сундук Гиммигула не трогается никогда.");
            campfirePots = flag(b, "automation.campfirePots", true,
                    "Campfire pots", "Котелки",
                    "On: ingredients go in, seasonings only from above, and only the cooked dish comes out.",
                    "Вкл: ингредиенты кладутся внутрь, приправы только сверху, а забирается лишь готовое блюдо.");
            fossilMachines = flag(b, "automation.fossilMachines", true,
                    "Fossil machines", "Машина окаменелостей",
                    "On: fossils go into the analyzer and organic material into the tank. Returned items come out of the tank.",
                    "Вкл: окаменелости кладутся в анализатор, органика в резервуар. Возвращаемые предметы забираются из резервуара.");
            displayCases = flag(b, "automation.displayCases", true,
                    "Display cases", "Витрины",
                    "On: one item goes in and is taken out from below.", "Вкл: кладётся один предмет, забирается снизу.");
            tmMachines = flag(b, "automation.tmMachines", true,
                    "TM Machines", "ТМ станок",
                    "On: blank TMs and ingredients go in, finished TMs come out. The machine takes items only while it prints or has a redstone signal.",
                    "Вкл: пустые ТМ и ингредиенты кладутся внутрь, готовые ТМ забираются. Станок берёт предметы, только пока печатает или получает сигнал редстоуна.");
            restorationTankSlurry = flag(b, "automation.restorationTankSlurry", true,
                    "Slurry into the tank", "Пульпа в резервуар",
                    "On: pipes and Spouts can fill the Restoration Tank with Organic Slurry while it is not running. Off: only items, as in Cobblemon.",
                    "Вкл: трубы и дозаторы заливают в восстанавливающий резервуар питательную пульпу, пока он не работает. Выкл: только предметы, как в Cobblemon.");

            heading("automation.healingMachinePower", "Energy (FE)", "Энергия (FE)");
            healingMachinePower = flag(b, "automation.healingMachinePower", false,
                    "Healing Machine", "Лечебная машина",
                    "On: the Healing Machine takes energy from a connector in INERT mode and charges in seconds. Without energy it charges slowly by itself. "
                            + "Off: as in Cobblemon. Its numbers: Machines and Pokémon, Healing Machine.",
                    "Вкл: лечебная машина берёт энергию от коннектора в режиме INERT и заряжается за секунды. Без энергии заряжается сама, медленно. "
                            + "Выкл: как в Cobblemon. Её числа: «Машины и покемоны», «Лечебная машина».");
            restorationTankPower = flag(b, "automation.restorationTankPower", true,
                    "Restoration Tank", "Восстан. резервуар",
                    "On: the Restoration Tank works faster while it has energy, from Poké Generators or other mods. Off: the speed of Cobblemon. "
                            + "Its numbers: Machines and Pokémon, Restoration Tank.",
                    "Вкл: восстанавливающий резервуар работает быстрее, пока есть энергия, от Поке-генераторов или других модов. Выкл: скорость Cobblemon. "
                            + "Его числа: «Машины и покемоны», «Восстан. резервуар».");

            heading("automation.healingMachineRequiresWrench", "Other", "Другое");
            healingMachineRequiresWrench = flag(b, "automation.healingMachineRequiresWrench", false,
                    "Healing Machine: wrench", "Лечебная: только ключом",
                    "On: the Healing Machine drops only when taken down with a Create Wrench (Shift + right click). Broken any other way it drops nothing. "
                            + "Off: as in Cobblemon.",
                    "Вкл: лечебную машину можно забрать только ключом Create (Shift + ПКМ). Сломанная иначе, она ничего не роняет. "
                            + "Выкл: как в Cobblemon.");
            cobblemonDisplaySources = flag(b, "automation.cobblemonDisplaySources", true,
                    "Data on Create displays", "Данные на табло Create",
                    "On: Display Links show the Healing Machine charge, Restoration Tank progress, TM Machine work and the number of Pokémon in a Pasture.",
                    "Вкл: табло показывают заряд лечебной машины, ход восстанавливающего резервуара, работу ТМ станка и число покемонов на пастбище.");
            b.pop();

            section(b, "hints", "Hints", "Подсказки", "Help for new players.", "Помощь новичкам.");
            nextStepHints = flag(b, "hints.nextStep", true,
                    "\"Next step\" on parts", "Следующий шаг у деталей",
                    "On: the tooltip of a part says what to do with it next. Each player sets this for themselves.",
                    "Вкл: в подсказке детали написано, что с ней делать дальше. Каждый игрок настраивает это у себя.");
            b.pop();
        }

        public Map<String, ModConfigSpec.BooleanValue> flags() {
            return Collections.unmodifiableMap(flags);
        }
    }

    public static final class Server {
        public final ModConfigSpec.BooleanValue radarEnabled;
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
            heading("radar", "Pokémon Radar", "Радар покемонов");
            section(b, "radar", "Radar", "Радар", "Radar access", "Доступ к радару");
            radarEnabled = flag(b, "radar.enabled", true, "Allow radar", "Разрешить радар",
                    "Allow maps and tracking beams on this server.", "Разрешить карты и лучи слежения на сервере.");
            b.pop();
            CalibrationMath.Settings c = CalibrationMath.Settings.DEFAULTS;
            heading("calibrator", "Poké Balls", "Покеболы");
            section(b, "calibrator", "Ball Calibrator", "Калибратор шаров",
                    "How fast the Calibrator must turn for each kind of ball, and what it uses. Applies at once.",
                    "С какой скоростью крутить Калибратор для разных шаров и сколько он тратит. Действует сразу.");
            heading("calibrator.stressLight", "The machine", "Работа машины");
            stressLight = number(b, "calibrator.stressLight", c.stressLight(), 0.0, 256.0,
                    "Stress: light", "Нагрузка: обычная",
                    "SU per RPM while idle and with copper and ancient balls.", "Сколько ен на об/мин в простое и с медными и древними шарами.");
            stressHeavy = number(b, "calibrator.stressHeavy", c.stressHeavy(), 0.0, 256.0,
                    "Stress: heavy", "Нагрузка: высокая",
                    "SU per RPM with iron, overcharged and elite balls.", "Сколько ен на об/мин с железными, заряженными и элитными шарами.");
            timeMultiplier = number(b, "calibrator.timeMultiplier", c.timeMultiplier(), 0.1, 10.0,
                    "Working time, ×", "Время работы, ×",
                    "2 is twice as long, 0.5 is twice as fast. At 1 a ball takes 3 to 10 seconds.",
                    "2: вдвое дольше, 0.5: вдвое быстрее. При 1 шар занимает от 3 до 10 секунд.");
            enamelPerBall = integer(b, "calibrator.enamelPerBall", c.enamelPerBall(), 0, 1000,
                    "Enamel per ball, mB", "Эмаль на шар, мВ",
                    "How much boiled enamel one ball takes from the tank. Enamel is one of the three quality levers.",
                    "Сколько варёной эмали уходит из бака на один шар. Эмаль: один из трёх рычагов качества.");
            heading("calibrator.copper", "Speed for each kind of ball", "Скорость для разных шаров");
            copper = new Window(b, "copper", "Copper balls", "Медные шары", "The plain Poké Ball, Premier, Cherish and the coloured balls. Window \"Copper\" on the goggles.",
                    "Обычный покебол, премьербол, черишбол и цветные шары. На очках это окно «Медные».", CalibrationMath.DEFAULT_COPPER);
            copperFine = new Window(b, "copperFine", "Great, Park, Safari", "Улучшенные медные", "Great, Park and Safari Balls. Window \"Improved copper\" on the goggles.",
                    "Грейтбол, паркбол и сафарибол. На очках это окно «Улучшенные медные».", CalibrationMath.DEFAULT_COPPER_FINE);
            high = new Window(b, "high", "Iron balls", "Железные шары", "Ultra, Fast, Heal, Luxury and other balls on an iron mechanism. Window \"High\" on the goggles.",
                    "Ультрабол, фастбол, хилбол, лакшерибол и другие шары на железном механизме. На очках это окно «Высокие».", CalibrationMath.DEFAULT_HIGH);
            highOvercharged = new Window(b, "highOvercharged", "Overcharged balls", "Заряженные шары", "Quick, Timer, Repeat, Dive, Net and Dusk. Window \"Overcharged\" on the goggles.",
                    "Квикбол, таймербол, репитбол, дайвбол, нетбол и даскбол. На очках это окно «Заряженные».", CalibrationMath.DEFAULT_HIGH_OVERCHARGED);
            highStrict = new Window(b, "highStrict", "Elite balls", "Элитные шары", "Master, Beast and Dream. Without Create: New Age also the balls that it would charge. Window \"Strict\" on the goggles.",
                    "Мастербол, бистбол и дримбол. Без Create: New Age ещё и шары, которые он заряжает. На очках это окно «Строгие».", CalibrationMath.DEFAULT_HIGH_STRICT);
            low = new Window(b, "low", "Ancient balls", "Древние шары", "All ancient balls. Window \"Low\" on the goggles.",
                    "Все древние шары. На очках это окно «Низкие».", CalibrationMath.DEFAULT_LOW);
            b.pop();

            section(b, "scrap", "Failed balls", "Брак",
                    "How often the Calibrator spoils a ball.", "Как часто Калибратор портит шар.");
            scrapEnabled = flag(b, "scrap.enabled", c.scrapEnabled(), "Balls can fail", "Шары портятся",
                    "Off: the Calibrator never spoils a ball.", "Выкл: Калибратор никогда не портит шары.");
            scrapMultiplier = number(b, "scrap.multiplier", c.scrapMultiplier(), 0.0, 3.0, "Chance to fail, ×", "Шанс брака, ×",
                    "2 is twice as often. Elite balls never fail.", "2: вдвое чаще. Элитные шары не портятся никогда.");
            b.pop();

            section(b, "yield", "Balls at a time", "Сколько шаров выходит",
                    "How many balls one calibration gives.", "Сколько шаров даёт одна калибровка.");
            yieldScale = number(b, "yield.scale", c.yieldScale(), 0.1, 4.0, "Balls, ×", "Шаров, ×",
                    "2 is twice as many. There is always at least one ball.", "2: вдвое больше. Меньше одного шара не бывает.");
            yieldLevers = flag(b, "yield.levers", c.yieldLevers(), "More for quality", "Больше за качество",
                    "On: the three quality levers (precision die, enamel, exact speed) give more balls. Off: they only save balls from failing.",
                    "Вкл: три рычага качества (прецизионная оснастка, эмаль, точная скорость) дают больше шаров. Выкл: они только спасают от брака.");
            b.pop();

            // 0.7.0 (DESIGN.md 22.3): the Apothecary Vat
            heading("apothecaryVat", "Other machines", "Другие машины");
            section(b, "apothecaryVat", "Apothecary Vat", "Аптечный чан",
                    "What powers the vat and how much it uses. Applies at once.", "От чего работает чан и сколько тратит. Действует сразу.");
            texts("apothecaryVat.powerSource", "Power source", "Источник питания",
                    "Automatic: energy with Create: New Age, else a Blaze Burner below. Energy: tiers I to VI. "
                            + "Blaze Burner: a lit one gives tier II, a seething one tier IV. Either: the stronger of the two. "
                            + "With New Age, the Ability Patch needs tier V, which a burner cannot give.",
                    "Автоматически: энергия, если есть Create: New Age, иначе горелка снизу. Энергия: ступени I-VI. "
                            + "Горелка: горящая даёт ступень II, раскалённая IV. Любой: что сильнее. "
                            + "С New Age пластырю способности нужна ступень V, горелка её не даёт.");
            for (VatPowerSource source : VatPowerSource.values()) {
                String[] names = switch (source) {
                    case AUTO -> new String[]{"Automatic", "Автоматически"};
                    case ENERGY -> new String[]{"Energy (FE)", "Энергия (FE)"};
                    case HEAT -> new String[]{"Blaze Burner", "Горелка"};
                    case EITHER -> new String[]{"Either", "Любой"};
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
                        "Energy the vat needs for this tier. Working speed: ×" + VatMath.MULTIPLIERS[t] + ". Each tier must need more than the one before, or all go back to the defaults.",
                        "Сколько энергии нужно чану для этой ступени. Скорость работы: ×" + VatMath.MULTIPLIERS[t] + ". Каждая ступень должна требовать больше прошлой, иначе все вернутся к обычным.");
            }
            vatTimeMultiplier = number(b, "apothecaryVat.timeMultiplier", 1.0, 0.1, 10.0,
                    "Working time, ×", "Время варки, ×",
                    "2 is twice as long, 0.5 is twice as fast.", "2: вдвое дольше, 0.5: вдвое быстрее.");
            b.pop();

            // 0.9.0 (PLAN_090 2.2): the Healing Machine on Forge Energy; read on the fly
            section(b, "healingMachine", "Healing Machine", "Лечебная машина",
                    "Only matters while its energy is on: Recipes and automation, Create and Cobblemon, Healing Machine. Applies at once.",
                    "Важно, только когда включена её энергия: «Рецепты и автоматизация», «Create и Cobblemon», «Лечебная машина». Действует сразу.");
            healingEmergencySeconds = number(b, "healingMachine.emergencySeconds", HealingSettings.DEFAULTS.emergencySeconds(), 1.0, 7200.0,
                    "Charge, no energy, s", "Зарядка без энергии, с",
                    "Seconds to charge an empty machine without energy.",
                    "За сколько секунд пустая машина заряжается без энергии.");
            healingPoweredSeconds = number(b, "healingMachine.poweredSeconds", HealingSettings.DEFAULTS.poweredSeconds(), 0.5, 900.0,
                    "Charge with energy, s", "Зарядка с энергией, с",
                    "Seconds to charge an empty machine while it has energy.", "За сколько секунд пустая машина заряжается с энергией.");
            healingFePerCharge = integer(b, "healingMachine.fePerCharge", HealingSettings.DEFAULTS.fePerCharge(), 100, 1_000_000,
                    "Cost of a charge unit, FE", "Цена единицы заряда, FE",
                    "A full charge is 6 units, so it costs six times this.", "Полный заряд это 6 единиц, то есть он стоит в шесть раз больше.");
            healingMaxReceive = integer(b, "healingMachine.maxReceive", HealingSettings.DEFAULTS.maxReceive(), 1, 1_000_000,
                    "Intake, FE per tick", "Приём, FE за тик", "The most energy it takes from a cable in one tick.",
                    "Сколько энергии самое большее он берёт из кабеля за тик.");
            healingBuffer = integer(b, "healingMachine.buffer", HealingSettings.DEFAULTS.buffer(), 1000, 10_000_000,
                    "Energy store, FE", "Запас энергии, FE", "How much energy the machine stores.", "Сколько энергии хранит машина.");
            b.pop();

            // 0.9.0 (PLAN_090 3.2): the Restoration Tank on slurry and Forge Energy; read on the fly
            section(b, "restorationTank", "Restoration Tank", "Восстан. резервуар",
                    "The Restoration Tank for fossils: slurry and energy. Applies at once.",
                    "Восстанавливающий резервуар для окаменелостей: пульпа и энергия. Действует сразу.");
            restorationSlurryPerPoint = integer(b, "restorationTank.slurryPerPoint", RestorationSettings.DEFAULTS.slurryPerPoint(), 1, 1000,
                    "Slurry per point, mB", "Пульпа на очко, мВ",
                    "A full tank needs 128 points. An item of organic material is worth about 2.",
                    "Полному резервуару нужно 128 очков. Предмет органики стоит около 2.");
            restorationFePerExtraTick = integer(b, "restorationTank.fePerExtraTick", RestorationSettings.DEFAULTS.fePerExtraTick(), 1, 100_000,
                    "Cost of speed, FE", "Цена ускорения, FE",
                    "FE for each tick saved. A restoration takes 14 400 ticks; at the default numbers the speed-up costs about 691 200 FE per Pokémon.",
                    "FE за каждый сэкономленный тик. Восстановление идёт 14 400 тиков; при обычных числах ускорение стоит около 691 200 FE на покемона.");
            restorationMaxSpeedup = integer(b, "restorationTank.maxSpeedup", RestorationSettings.DEFAULTS.maxSpeedup(), 1, 8,
                    "Fastest, ×", "Ускорение, до ×",
                    "How many times faster it can be with energy. 4: 12 minutes become 3. 1: never faster.",
                    "Во сколько раз быстрее он может работать с энергией. 4: вместо 12 минут 3. 1: не ускоряется.");
            restorationMaxReceive = integer(b, "restorationTank.maxReceive", RestorationSettings.DEFAULTS.maxReceive(), 1, 1_000_000,
                    "Intake, FE per tick", "Приём, FE за тик", "The most energy it takes from a cable in one tick.",
                    "Сколько энергии самое большее он берёт из кабеля за тик.");
            restorationBuffer = integer(b, "restorationTank.buffer", RestorationSettings.DEFAULTS.buffer(), 1000, 10_000_000,
                    "Energy store, FE", "Запас энергии, FE", "How much energy the tank stores.", "Сколько энергии хранит резервуар.");
            b.pop();

            // 1.1.0 (PLAN_110 6): Pokémon of a Pasture at work; read on the fly
            WorkerMath.Settings w = WorkerMath.Settings.DEFAULTS;
            heading("workers", "Pokémon", "Покемоны");
            section(b, "workers", "Pokémon at work", "Покемоны-рабочие",
                    "Pokémon of a Pasture that work at Poké blocks. Applies at once.", "Покемоны с пастбища, которые работают у Поке-блоков. Действует сразу.");
            heading("workers.enabled", "Main", "Главное");
            workersEnabled = flag(b, "workers.enabled", w.enabled(), "Pokémon work", "Покемоны работают",
                    "Off: all Poké blocks stand still.", "Выкл: все Поке-блоки стоят.");
            workersVisible = flag(b, "workers.visible", w.visible(), "Seen at work", "Видно за работой",
                    "On: a Pokémon runs on the Treadmill and stands at its block. Off: they work the same but stroll around the Pasture.",
                    "Вкл: покемон бежит по дорожке и стоит у своего блока. Выкл: работают так же, но гуляют у пастбища.");
            workersOffline = flag(b, "workers.workWhenOwnerOffline", w.workWhenOwnerOffline(), "Work without the owner", "Работа без хозяина",
                    "Off: Pokémon stop while their owner is not on the server.", "Выкл: покемоны не работают, пока хозяина нет на сервере.");
            workersMaxPerDynamo = integer(b, "workers.maxPerDynamo", w.maxPerDynamo(), 1, 16, "Workers per block", "Рабочих на блок",
                    "How many Pokémon can work at one block.", "Сколько покемонов может работать у одного блока.");
            heading("workers.suPerLevel", "Power and berries", "Сила и ягоды");
            workersSuPerLevel = number(b, "workers.suPerLevel", w.suPerLevel(), 0.1, 100.0, "Power per level", "Сила за уровень",
                    "Power a Pokémon gives for each level, before its type and stats. For the Dynamo 1 power is 1.25 SU, for the Treadmill 1.5 SU; a Water Wheel gives 256 SU.",
                    "Сколько силы даёт покемон за каждый уровень, без учёта типа и характеристик. У динамо 1 сила это 1,25 ен, у дорожки 1,5 ен; водяное колесо даёт 256 ен.");
            workersTeamworkMultiplier = number(b, "workers.teamworkMultiplier", w.teamworkMultiplier(), 1.0, 4.0, "Same species bonus, ×", "Бонус одного вида, ×",
                    "Power of a full crew of one species. 1: no bonus.", "Сила полной бригады из одного вида. 1: без бонуса.");
            workersHungryMultiplier = number(b, "workers.hungryMultiplier", w.hungryMultiplier(), 0.0, 1.0, "Power without berries, ×", "Сила без ягод, ×",
                    "0.5: a hungry crew gives half its power. 1: berries are not needed.", "0.5: голодная бригада даёт половину силы. 1: ягоды не нужны.");
            workersBerryMinutes = integer(b, "workers.berryMinutes", w.berryMinutes(), 1, 1440, "Minutes per berry", "Минут на ягоду",
                    "How long one berry feeds one Pokémon. Only working time counts.", "На сколько одной ягоды хватает одному покемону. Считается только время работы.");
            workersFavouriteMultiplier = number(b, "workers.favouriteMultiplier", w.favouriteMultiplier(), 1.0, 10.0, "Favourite berry, ×", "Любимая ягода, ×",
                    "How many times longer a berry lasts if the whole crew likes it. 1: taste does not matter.",
                    "Во сколько раз дольше хватает ягоды, которую любит вся бригада. 1: вкус не важен.");
            heading("workers.hearthNeedsBurner", "Blocks", "Отдельные блоки");
            workersHearthNeedsBurner = flag(b, "workers.hearthNeedsBurner", w.hearthNeedsBurner(), "Hearth: needs a burner", "Очаг: нужна горелка",
                    "On: the Poké Hearth superheats, and brings a boiler to full heat, only with a Blaze Burner set into it. Hearths placed before 1.3.0 never need one.",
                    "Вкл: Поке-очаг перегревает и даёт котлу полное тепло только со вставленной горелкой всполоха. Очагам, поставленным до 1.3.0, она не нужна.");
            workersHeatPower = integer(b, "workers.heatPower", w.heatPower(), 1, 1_000_000, "Hearth: heat from", "Очаг: нагрев от",
                    "Power needed to heat like a lit Blaze Burner.", "Сколько силы нужно, чтобы греть как горящая горелка всполоха.");
            workersSuperheatPower = integer(b, "workers.superheatPower", w.superheatPower(), 1, 1_000_000, "Hearth: superheat from", "Очаг: перегрев от",
                    "Power needed to heat like a seething Blaze Burner.", "Сколько силы нужно, чтобы греть как раскалённая горелка всполоха.");
            workersWaterPower = number(b, "workers.waterPower", w.waterPower(), 0.1, 100_000.0, "Spring: power per mB", "Родник: сила на 1 мВ",
                    "Power needed for 1 mB of water per tick. Lower gives more water.", "Сколько силы нужно на 1 мВ воды в тик. Чем меньше, тем больше воды.");
            workersIcePower = integer(b, "workers.icePower", w.icePower(), 1, 1_000_000, "Freezer: power per ice", "Морозильник: сила на лёд",
                    "Power needed for one block of ice per second. Lower gives more ice.", "Сколько силы нужно на один лёд в секунду. Чем меньше, тем больше льда.");
            workersEnergyPower = number(b, "workers.energyPower", w.energyPower(), 0.1, 100_000.0, "Generator: power per FE", "Генератор: сила на 1 FE",
                    "Power needed for 1 FE per tick. Lower gives more energy.", "Сколько силы нужно на 1 FE в тик. Чем меньше, тем больше энергии.");
            workersTreadmillMaxWidth = number(b, "workers.treadmillMaxWidth", w.treadmillMaxWidth(), 0.5, 4.0, "Treadmill: widest", "Дорожка: ширина до",
                    "Pokémon wider than this, in blocks, do not fit on the Poké Treadmill.", "Покемоны шире этого, в блоках, не помещаются на Поке-дорожку.");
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
        /** 1.3.0: the Blaze Burner in the Poké Hearth. */
        public final ModConfigSpec.BooleanValue workersHearthNeedsBurner;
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
                s.workersVisible.get(), s.workersTreadmillMaxWidth.get(), s.workersHearthNeedsBurner.get());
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

        Window(ModConfigSpec.Builder b, String id, String en, String ru, String tipEn, String tipRu, CalibrationMath.Window def) {
            int min = def.min();
            int max = def.max();
            int exactMin = def.exactMin();
            int exactMax = def.exactMax();
            String path = "calibrator." + id;
            section(b, path, en, ru, tipEn, tipRu);
            this.min = integer(b, path + ".min", min, 1, 256, "Slowest, RPM", "Не медленнее, об/мин",
                    "Slower than this the ball is not made.", "Медленнее этого шар не делается.");
            this.max = integer(b, path + ".max", max, 1, 256, "Fastest, RPM", "Не быстрее, об/мин",
                    "Faster than this the ball is not made, and an ancient ball breaks.", "Быстрее этого шар не делается, а древний ломается.");
            this.exactMin = integer(b, path + ".exactMin", exactMin, 1, 256, "Exact speed, from", "Точная скорость, от",
                    "Inside the exact speed fewer balls fail and more come out. It is one of the three quality levers.",
                    "При точной скорости меньше брака и больше шаров. Это один из трёх рычагов качества.");
            this.exactMax = integer(b, path + ".exactMax", exactMax, 1, 256, "Exact speed, to", "Точная скорость, до",
                    "Inside the exact speed fewer balls fail and more come out. It is one of the three quality levers.",
                    "При точной скорости меньше брака и больше шаров. Это один из трёх рычагов качества.");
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

    /** Name of an optional mod for the settings screen, also when it is not installed. */
    public static String modName(String modId) {
        return switch (modId) {
            case "create_new_age" -> "Create: New Age";
            case "create_dragons_plus" -> "Create: Dragons Plus";
            case "sliceanddice" -> "Create: Slice & Dice";
            case "mega_showdown" -> "Cobblemon: Mega Showdown";
            case "brendons_bottlecaps" -> "Brendon's Bottle Caps";
            case "cobblemonraiddens" -> "Cobblemon Raid Dens";
            default -> modId;
        };
    }

    /** A line above the option or section {@code path} on the settings screen; the files do not know it. */
    private static void heading(String path, String en, String ru) {
        HEADINGS.put(path, key("heading." + path));
        FmLang.both(key("heading." + path), en, ru);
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
