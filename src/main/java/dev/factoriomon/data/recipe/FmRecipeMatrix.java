package dev.factoriomon.data.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.factoriomon.content.Ball;
import dev.factoriomon.content.LidColor;
import dev.factoriomon.cooking.PotRecipeIds;
import dev.factoriomon.data.recipe.BallLines.Line;
import dev.factoriomon.data.recipe.BallLines.Mechanism;
import dev.factoriomon.data.recipe.BallLines.Window;
import dev.factoriomon.helditems.FormItemIds;
import dev.factoriomon.helditems.MegaItemIds;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static dev.factoriomon.data.recipe.J.array;
import static dev.factoriomon.data.recipe.J.fluid;
import static dev.factoriomon.data.recipe.J.fluidResult;
import static dev.factoriomon.data.recipe.J.ingredient;
import static dev.factoriomon.data.recipe.J.item;
import static dev.factoriomon.data.recipe.J.processing;
import static dev.factoriomon.data.recipe.J.result;
import static dev.factoriomon.data.recipe.J.tag;

/**
 * Every recipe of FactorioMon (stage 3, DESIGN.md sections 4, 5 and 7): lids and coatings, enamels and glazes, blanks,
 * bases and mechanisms, the 48 ball assemblies and calibrations, the scrap loop, tooling, the cooking of 0.4.0, the held
 * items of 0.5.0, and conditional copies of Cobblemon's ball crafting recipes. Pure data (Gson only): {@code FmRecipeProvider} writes it in the data run and
 * unit tests check it without a game.
 */
public final class FmRecipeMatrix {
    public static final String NS = BallLines.NS;

    /** One recipe file: {@code data/<namespace>/recipe/<path>.json}. */
    public record Entry(String namespace, String path, JsonObject body, List<Cond> conditions) {
        public String id() {
            return namespace + ":" + path;
        }

        public String type() {
            return body.get("type").getAsString();
        }

        /** Body with {@code neoforge:conditions} first, as NeoForge writes it. */
        public JsonObject file() {
            JsonObject o = new JsonObject();
            if (!conditions.isEmpty()) {
                JsonArray all = new JsonArray();
                conditions.forEach(c -> all.addAll(c.json()));
                o.add("neoforge:conditions", all);
            }
            body.entrySet().forEach(e -> o.add(e.getKey(), e.getValue()));
            return o;
        }

        public boolean activeIn(Cond.Scenario scenario) {
            return conditions.stream().allMatch(c -> c.test(scenario));
        }
    }

    /** Reads a resource of another mod, for example {@code data/cobblemon/recipe/poke_ball.json}. */
    @FunctionalInterface
    public interface Resources {
        Optional<JsonObject> read(String path);
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final List<String> cobblemonCopies = new ArrayList<>();

    private FmRecipeMatrix() {
    }

    public static FmRecipeMatrix build(Resources resources) {
        FmRecipeMatrix m = new FmRecipeMatrix();
        m.tooling();
        m.lids();
        m.dragonsPlus();
        m.evolutionStones();
        m.machines();
        m.enamels();
        m.basesAndMechanisms();
        m.balls();
        m.scrapLoop();
        m.cooking();
        m.vat();
        m.abilityPatch();
        m.softCompat();
        m.raidDens();
        m.heldItems();
        m.megaItems();
        m.formItems();
        m.cobblemonCopies(resources);
        return m;
    }

    public Collection<Entry> entries() {
        return Collections.unmodifiableCollection(entries.values());
    }

    public Optional<Entry> get(String id) {
        return Optional.ofNullable(entries.get(id));
    }

    /** Ids of the copied Cobblemon recipes ({@code cobblemon:<ball>}). */
    public List<String> cobblemonCopies() {
        return Collections.unmodifiableList(cobblemonCopies);
    }

    /** Ticks of a wet lid on a campfire (vanilla food takes 600). */
    public static final int LID_FIRING_TIME = 300;

    // Tooling: the stamp, the precision die and the Calibrator itself

    private void tooling() {
        // The precision mechanism is not first: Booster Energy starts with one on an echo shard.
        put("sequenced_assembly/pokemon_radar", assembly("minecraft:echo_shard", fm("unfinished_radar"),
                fm("pokemon_radar"), 4, List.of(Step.deploy(fm("sturdy_ball_mechanism")),
                        Step.deploy("create:precision_mechanism"), Step.deploy("minecraft:netherite_ingot"),
                        Step.deploy(fm("sturdy_ancient_ball_mechanism")), Step.press())));
        put("crafting/ball_stamp", shaped(fm("ball_stamp"), 1,
                new String[]{" I ", "IAI", " I "}, "I", "#c:ingots/iron", "A", "create:andesite_alloy"));
        // 1.1.0: one ball, not Cobblemon's four: enough to start a world, and the line stays the better deal
        put("crafting/starter_poke_ball", Cond.STARTER_BALL, shaped(cob("poke_ball"), 1,
                new String[]{" A ", "ACA", " A "}, "A", cob("red_apricorn"), "C", "#cobblemon:tier_1_poke_ball_materials"));
        put("crafting/precision_calibration_die", shaped(fm("precision_calibration_die"), 1,
                new String[]{"QBQ", "BMB", "QBQ"}, "Q", "create:polished_rose_quartz", "B", "#c:plates/brass",
                "M", "create:precision_mechanism"));
        put("crafting/ball_calibrator", shaped(fm("ball_calibrator"), 1,
                new String[]{"PGP", "WCW", "PSP"}, "P", "#c:plates/copper", "G", "minecraft:glass", "W", "create:cogwheel",
                "C", "create:andesite_casing", "S", "create:shaft"));
        // 1.1.0 (PLAN_110 2): the Poké Dynamo needs neither brass nor the Nether
        put("crafting/poke_dynamo", shaped(fm("poke_dynamo"), 1,
                new String[]{"LSL", "WCW", "PPP"}, "L", "minecraft:leather", "S", "create:shaft", "W", "create:cogwheel",
                "C", "create:andesite_casing", "P", "cobblemon:apricorn_planks"));
        // 1.2.0 (PLAN_120 5): as early as the dynamo
        put("crafting/poke_treadmill", shaped(fm("poke_treadmill"), 1,
                new String[]{"KKK", "SCS", "PPP"}, "K", "minecraft:dried_kelp", "S", "create:shaft", "C", "create:andesite_casing",
                "P", "cobblemon:apricorn_planks"));
        put("crafting/poke_spring", shaped(fm("poke_spring"), 1,
                new String[]{"CGC", "GTG", "CAC"}, "C", "create:copper_sheet", "G", "minecraft:glass", "T", "create:fluid_tank",
                "A", "create:andesite_casing"));
        put("crafting/poke_generator", shaped(fm("poke_generator"), 1,
                new String[]{"GRG", "CEC", "GAG"}, "G", "create:golden_sheet", "R", "minecraft:lightning_rod", "C", "minecraft:copper_block",
                "E", "create:electron_tube", "A", "create:andesite_casing"));
        put("crafting/poke_freezer", shaped(fm("poke_freezer"), 1,
                new String[]{"ISI", "GTG", "IAI"}, "I", "create:iron_sheet", "S", "minecraft:snow_block", "G", "minecraft:glass",
                "T", "create:fluid_tank", "A", "create:andesite_casing"));
        // Ice of the freezer as snowballs: Casteliacone, snow blocks for the next freezer
        put("milling/snowball_from_ice", time(processing("create:milling", array(item("minecraft:ice")),
                array(result("minecraft:snowball", 4, 1f))), 100));
        // Steady work for the ice: obsidian without pouring lava and water in the world, one block for a bucket of lava as in vanilla
        put("mixing/obsidian_from_ice", processing("create:mixing",
                array(item("minecraft:ice"), fluid("minecraft:lava", 1000)), array(result("minecraft:obsidian"))));
        // Powder snow without waiting for snowfall over a cauldron
        put("mixing/powder_snow_bucket", processing("create:mixing",
                array(item("minecraft:bucket"), item("minecraft:ice"), item("minecraft:snow_block")), array(result("minecraft:powder_snow_bucket"))));
        put("crafting/poke_hearth", shaped(fm("poke_hearth"), 1,
                new String[]{"III", "BFB", "BCB"}, "I", "minecraft:iron_bars", "B", "minecraft:bricks", "F", "minecraft:campfire",
                "C", "create:andesite_casing"));
        // 0.6.0: the Stamp Press is a Mechanical Press with the stamp built in: on a crafting table, or a stamp applied to a
        // placed press by hand (Create's item application keeps the block's facing and drops nothing else)
        JsonObject stampPress = new JsonObject();
        stampPress.addProperty("type", "minecraft:crafting_shapeless");
        stampPress.addProperty("category", "misc");
        stampPress.add("ingredients", array(item("create:mechanical_press"), item(fm("ball_stamp"))));
        stampPress.add("result", J.stack(fm("stamp_press"), 1));
        put("crafting/stamp_press", stampPress);
        put("item_application/stamp_press", processing("create:item_application",
                array(item("create:mechanical_press"), item(fm("ball_stamp"))), array(result(fm("stamp_press")))));
        // 0.6.2: Sandpaper needs two apricorn crumbs on top of paper and sand. Both of Create's recipes are replaced under their
        // own ids (FactorioMon loads after Create), so there is exactly one way to make each paper. The crumb comes from a
        // washed apricorn in a Millstone or Crushing Wheels, which need no Sandpaper themselves.
        for (String[] paper : new String[][]{{"sand_paper", "c:sands/colorless"}, {"red_sand_paper", "c:sands/red"}}) {
            JsonObject sandpaper = new JsonObject();
            sandpaper.addProperty("type", "minecraft:crafting_shapeless");
            sandpaper.addProperty("category", "misc");
            sandpaper.add("ingredients", array(item("minecraft:paper"), tag(paper[1]), item(fm("apricorn_crumb")),
                    item(fm("apricorn_crumb"))));
            sandpaper.add("result", J.stack("create:" + paper[0], 1));
            add(new Entry("create", "crafting/materials/" + paper[0], sandpaper, List.of()));
        }
        // 0.6.0: a baked apricorn from a Smoker or a campfire (a Furnace makes dye, Cobblemon's recipe)
        put("smoking/baked_apricorn", cooking("minecraft:smoking", tag("cobblemon:apricorns"), fm("baked_apricorn"), 100));
        put("campfire_cooking/baked_apricorn", cooking("minecraft:campfire_cooking", tag("cobblemon:apricorns"),
                fm("baked_apricorn"), 600));
    }

    // Lids (DESIGN.md 4.1)

    private void lids() {
        // Raw apricorns: only while cutRawApricorns is on (0.3.0, a hardcore switch). Washed apricorns always work.
        put("cutting/blank_ball_lid", Cond.RAW_APRICORN_CUTTING, time(processing("create:cutting", array(tag("cobblemon:apricorns")),
                array(result(fm("blank_ball_lid"), 2))), 50));
        put("cutting/blank_ball_lid_from_washed_apricorn", time(processing("create:cutting",
                array(tag(NS + ":washed_apricorns")),
                array(result(fm("blank_ball_lid"), 2), result(fm("apricorn_crumb")))), 50));
        put("cutting/apricorn_ball_lid", time(processing("create:cutting", array(item("cobblemon:stripped_apricorn_log")),
                array(result(fm("apricorn_ball_lid"), 4))), 50));
        put("compacting/apricorn_ball_lid", processing("create:compacting",
                array(item(fm("apricorn_crumb")), item(fm("apricorn_crumb")), item(fm("apricorn_crumb"))),
                array(result(fm("apricorn_ball_lid")))));
        put("milling/apricorn_crumb", time(processing("create:milling", array(tag(NS + ":washed_apricorns")),
                array(result(fm("apricorn_crumb"), 3))), 150));
        put("crushing/apricorn_crumb", time(processing("create:crushing", array(tag(NS + ":washed_apricorns")),
                array(result(fm("apricorn_crumb"), 3), result(fm("apricorn_crumb"), 1, 0.25f))), 150));

        // Coloured lids (0.3.0): sap of a colour in a Spout on a blank lid (modern) or on a wooden lid (ancient) ->
        // wet lid -> fired on a campfire or a soul campfire. No furnace, blast furnace or smoker takes a wet lid; Create
        // fans (lava, fire, campfire) fire it through the same campfire recipes (FanFiringMixin).
        String wood = fm("apricorn_ball_lid");
        for (LidColor c : LidColor.values()) {
            JsonObject coating = J.coating(fm("blank_ball_lid"), c.id);
            put("filling/wet_ball_lid/" + c.id, processing("create:filling",
                    array(item(fm("blank_ball_lid")), fluid("#" + NS + ":enamel/" + c.id, 100)),
                    array(J.withComponents(result(fm("wet_ball_lid")), coating))));
            put("campfire_cooking/" + c.id + "_ball_lid", cooking("minecraft:campfire_cooking",
                    J.withComponents(fm("wet_ball_lid"), coating), fm(c.id + "_ball_lid"), LID_FIRING_TIME));
            JsonObject woodCoating = J.coating(wood, c.id);
            put("filling/wet_ball_lid/apricorn_" + c.id, processing("create:filling",
                    array(item(wood), fluid("#" + NS + ":enamel/" + c.id, 100)),
                    array(J.withComponents(result(fm("wet_ball_lid")), woodCoating))));
            put("campfire_cooking/coated_" + c.id + "_ball_lid", cooking("minecraft:campfire_cooking",
                    J.withComponents(fm("wet_ball_lid"), woodCoating), fm("coated_" + c.id + "_ball_lid"), LID_FIRING_TIME));
        }

        // Fan special lids: coloured lid + special enamel -> wet lid -> washing / freezing or soul fire
        fanLid(Ball.DIVE, LidColor.BLUE, "hydrophobic", "splashing");
        fanLid(Ball.NET, LidColor.BLACK, "hydrophobic", "splashing");
        fanLid(Ball.LURE, LidColor.RED, "hydrophobic", "splashing");
        fanLid(Ball.DUSK, LidColor.GREEN, "luminescent", "haunting");
        fanLid(Ball.MOON, LidColor.BLUE, "luminescent", "haunting");
        fanLid(Ball.DREAM, LidColor.PINK, "luminescent", "haunting");

        // Heated basin lids (Mechanical Press + Basin over a Blaze Burner)
        put("compacting/heavy_ball_lid", heated(processing("create:compacting",
                array(item(fm("black_ball_lid")), tag("c:plates/iron"), tag("c:plates/iron"), fluid(fm("obsidian_enamel"), 100)),
                array(result(fm("heavy_ball_lid"))))));
        put("compacting/luxury_ball_lid", Cond.NEW_AGE, heated(processing("create:compacting",
                array(item(fm("black_ball_lid")), item("create_new_age:overcharged_gold"), item("create_new_age:overcharged_gold"),
                        fluid(fm("gilded_enamel"), 100)),
                array(result(fm("luxury_ball_lid"))))));
        put("compacting/luxury_ball_lid", Cond.NO_NEW_AGE, heated(processing("create:compacting",
                array(item(fm("black_ball_lid")), tag("c:plates/gold"), tag("c:plates/gold"), fluid(fm("gilded_enamel"), 100)),
                array(result(fm("luxury_ball_lid"))))));
        put("compacting/ancient_heavy_ball_lid", heated(processing("create:compacting",
                array(item(fm("coated_black_ball_lid")), fluid(fm("obsidian_enamel"), 100)),
                array(result(fm("ancient_heavy_ball_lid"))))));
        // 1.0.4: the leaden and gigaton lids start from the heavy ancient lid, not from the coated lid. On the coated lid the heavy
        // recipe lay inside both: with less than 250 mB of enamel, or the iron block or the fourth nugget arriving late, the Basin made
        // heavy lids instead
        put("compacting/ancient_leaden_ball_lid", heated(processing("create:compacting",
                array(item(fm("ancient_heavy_ball_lid")), tag("c:nuggets/iron"), tag("c:nuggets/iron"), tag("c:nuggets/iron"),
                        tag("c:nuggets/iron"), fluid(fm("obsidian_enamel"), 100)),
                array(result(fm("ancient_leaden_ball_lid"))))));
        put("compacting/ancient_gigaton_ball_lid", heated(processing("create:compacting",
                array(item(fm("ancient_heavy_ball_lid")), tag("c:storage_blocks/iron"), fluid(fm("obsidian_enamel"), 150)),
                array(result(fm("ancient_gigaton_ball_lid"))))));

        // Elite lids: Mechanical Crafters
        put("mechanical_crafting/master_ball_lid", mechanical(fm("master_ball_lid"),
                new String[]{" QNQ ", " AQA ", "QSPSQ", " AQA ", "  Q  "},
                "Q", "create:polished_rose_quartz", "A", fm("elite_alloy"), "S", "minecraft:shulker_shell", "P", fm("pink_ball_lid"),
                "N", "minecraft:nether_star"));
        put("mechanical_crafting/beast_ball_lid", Cond.NEW_AGE, beastLid(Cond.NEW_AGE, "minecraft:echo_shard"));
        put("mechanical_crafting/beast_ball_lid", Cond.NO_NEW_AGE, beastLid(Cond.NO_NEW_AGE, "minecraft:echo_shard"));
        put("mechanical_crafting/ancient_origin_ball_lid", mechanical(fm("ancient_origin_ball_lid"),
                new String[]{"TNT", "ARA", "TNT"},
                "T", "cobblemon:black_tumblestone", "N", "minecraft:netherite_scrap", "A", fm("elite_alloy"),
                "R", fm("coated_red_ball_lid")));
    }

    /** The Beast lid grid; the pairs with an echo shard and with Dragon's Breath differ in the one cell {@code E} (0.8.0). */
    private static JsonObject beastLid(Cond age, String centre) {
        return mechanical(fm("beast_ball_lid"), new String[]{"GEG", "ABA", "GEG"},
                "G", age == Cond.NEW_AGE ? "create_new_age:overcharged_gold" : "#c:plates/gold", "E", centre,
                "A", fm("elite_alloy"), "B", fm("blue_ball_lid"));
    }

    /**
     * 0.8.0, Create: Dragons Plus (DESIGN.md 21): Dragon's Breath is renewable there already (a dripstone duplicates it), so
     * these only add paths, each with a way without the mod: the Beast lid with Dragon's Breath instead of the echo shard,
     * and the Dragon Scale (a phantom membrane filled with breath). The Dream lid's ending twin is in {@link #fanLid}.
     */
    private void dragonsPlus() {
        put("filling/dragon_scale", List.of(Cond.DRAGONS_PLUS_ENDING), processing("create:filling",
                array(item("minecraft:phantom_membrane"), fluid("create_dragons_plus:dragon_breath", 250)),
                array(result("cobblemon:dragon_scale"))));
        for (Cond age : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
            put("mechanical_crafting/beast_ball_lid_dragon_breath", List.of(Cond.DRAGONS_PLUS_ENDING, age),
                    beastLid(age, "minecraft:dragon_breath"));
        }
    }

    // 0.8.0 phase 3: evolution stones (DESIGN.md 21). Everything here is behind recipes.evolutionStones (off by default).

    public static final List<String> STONES = List.of("dawn", "dusk", "fire", "ice", "leaf", "moon", "shiny", "sun", "thunder", "water");
    /** Chance of a stone to survive the fan; the rest is the price of the transmutation. */
    public static final float FAN_CHANCE = 0.75f;

    private void evolutionStones() {
        for (String s : STONES) {
            stoneOre("cobblemon:" + s + "_stone_ore", s, "minecraft:cobblestone", List.of(Cond.EVOLUTION_STONES));
            stoneOre("cobblemon:deepslate_" + s + "_stone_ore", s, "minecraft:cobbled_deepslate", List.of(Cond.EVOLUTION_STONES));
            // the meteorid ore: the base block of the ore is not known from the jar, so no by-product
            put("crushing/evolution_stone/mega_meteorid_" + s + "_ore", List.of(Cond.EVOLUTION_STONES, Cond.MEGA_SHOWDOWN),
                    time(processing("create:crushing", array(item("mega_showdown:mega_meteorid_" + s + "_ore")),
                            array(result("cobblemon:" + s + "_stone"), result("cobblemon:" + s + "_stone", 1, 0.5f),
                                    result("create:experience_nugget", 1, 0.75f))), 250));
        }
        stoneOre("cobblemon:nether_fire_stone_ore", "fire", "minecraft:netherrack", List.of(Cond.EVOLUTION_STONES));
        stoneOre("cobblemon:dripstone_moon_stone_ore", "moon", "minecraft:dripstone_block", List.of(Cond.EVOLUTION_STONES));
        stoneOre("cobblemon:terracotta_sun_stone_ore", "sun", "minecraft:terracotta", List.of(Cond.EVOLUTION_STONES));

        // Fans: the stone is lost when the throw fails (Create removes an item with no result)
        fanStone("haunting", "moon", "dusk", List.of(Cond.EVOLUTION_STONES));
        fanStone("splashing", "fire", "water", List.of(Cond.EVOLUTION_STONES));
        fanStone("freezing", "water", "ice", List.of(Cond.EVOLUTION_STONES, Cond.DRAGONS_PLUS));
        fanStone("ending", "dusk", "dawn", List.of(Cond.EVOLUTION_STONES, Cond.DRAGONS_PLUS_ENDING));

        // Paid transmutations, always successful
        JsonObject thunder = processing("create_new_age:energising", array(item("cobblemon:water_stone")),
                array(result("cobblemon:thunder_stone")));
        thunder.addProperty("energy_needed", 20000);
        // a lone New Age recipe: it has no fallback and so no pair suffix (the pair check knows it by name)
        add(new Entry(NS, "energising/evolution_stone/thunder_stone", thunder, List.of(Cond.EVOLUTION_STONES, Cond.NEW_AGE)));
        put("mixing/evolution_stone/sun_stone", List.of(Cond.EVOLUTION_STONES), heated(processing("create:mixing",
                array(item("cobblemon:fire_stone"), item("minecraft:glowstone_dust"), item("minecraft:glowstone_dust"),
                        item("minecraft:glowstone_dust"), item("minecraft:glowstone_dust")),
                array(result("cobblemon:sun_stone")))));
        put("mixing/evolution_stone/leaf_stone", List.of(Cond.EVOLUTION_STONES), processing("create:mixing",
                array(item("cobblemon:water_stone"), tag("minecraft:leaves"), tag("minecraft:leaves"), tag("minecraft:leaves"),
                        tag("minecraft:leaves")),
                array(result("cobblemon:leaf_stone"))));
        // 1.1.0: work for the Poké Freezer; needs no Dragons Plus and never fails, but blue ice is 81 blocks of ice
        put("mixing/evolution_stone/ice_stone", List.of(Cond.EVOLUTION_STONES), processing("create:mixing",
                array(item("cobblemon:water_stone"), item("minecraft:blue_ice")), array(result("cobblemon:ice_stone"))));
        put("mixing/evolution_stone/shiny_stone", List.of(Cond.EVOLUTION_STONES), superheated(processing("create:mixing",
                array(item("cobblemon:moon_stone"), item("minecraft:amethyst_shard"), item("minecraft:amethyst_shard"),
                        item("minecraft:glowstone_dust")),
                array(result("cobblemon:shiny_stone")))));
    }

    /** A stone ore crushed: one stone, a second one half of the time, experience and the rock around it. */
    private void stoneOre(String ore, String stone, String rock, List<Cond> conds) {
        String id = ore.substring(ore.indexOf(':') + 1);
        put("crushing/evolution_stone/" + id, conds, time(processing("create:crushing", array(item(ore)),
                array(result("cobblemon:" + stone + "_stone"), result("cobblemon:" + stone + "_stone", 1, 0.5f),
                        result("create:experience_nugget", 1, 0.75f), result(rock, 1, 0.125f))), 250));
    }

    private void fanStone(String type, String from, String to, List<Cond> conds) {
        String machine = type.equals("freezing") || type.equals("ending") ? "create_dragons_plus:" + type : "create:" + type;
        put(type + "/evolution_stone/" + to + "_stone", conds, processing(machine,
                array(item("cobblemon:" + from + "_stone")), array(result("cobblemon:" + to + "_stone", 1, FAN_CHANCE))));
    }

    // 0.8.0 phase 4: Cobblemon's technical blocks on Create's press (DESIGN.md 21). Behind recipes.createMachines (off by default).

    /** The five blocks whose crafting table recipe is switched off (the tag {@code create_mode/machines}) when the flag is on. */
    public static final List<String> MACHINES = List.of("pc", "healing_machine", "fossil_analyzer", "monitor", "restoration_tank");

    private void machines() {
        List<Cond> on = List.of(Cond.CREATE_MACHINES);
        put("compacting/machine/pc", on, processing("create:compacting",
                array(item("create:copper_casing"), tag("c:glass_blocks"), tag("c:glass_blocks"), tag("c:plates/iron"),
                        item("minecraft:smooth_stone")), array(result("cobblemon:pc"))));
        put("compacting/machine/healing_machine", on, processing("create:compacting",
                array(item("create:copper_casing"), item("cobblemon:max_revive"), item("cobblemon:sun_stone"), tag("c:plates/iron"), tag("c:plates/iron"),
                        item("minecraft:redstone")), array(result("cobblemon:healing_machine"))));
        put("compacting/machine/fossil_analyzer", on, processing("create:compacting",
                array(item("create:andesite_casing"), item("minecraft:amethyst_shard"), item("minecraft:cobbled_deepslate"),
                        item("minecraft:cobbled_deepslate"), item("minecraft:redstone")), array(result("cobblemon:fossil_analyzer"))));
        put("compacting/machine/monitor", on, processing("create:compacting",
                array(item("create:copper_casing"), tag("c:glass_blocks"), item("minecraft:redstone_torch"), tag("c:plates/iron")),
                array(result("cobblemon:monitor"))));
        put("compacting/machine/restoration_tank", on, processing("create:compacting",
                array(item("create:fluid_tank"), item("cobblemon:revive"), item("minecraft:composter")),
                array(result("cobblemon:restoration_tank"))));
    }

    private void fanLid(Ball ball, LidColor color, String coat, String fanType) {
        String base = fm(color.id + "_ball_lid");
        JsonObject coating = J.coating(base, coat);
        String lid = fm(ball.cobblemonId + "_lid");
        put("filling/wet_ball_lid/" + color.id + "_" + coat, processing("create:filling",
                array(item(base), fluid(fm(coat + "_enamel"), 100)),
                array(J.withComponents(result(fm("wet_ball_lid")), coating))));
        put(fanType + "/" + ball.cobblemonId + "_lid", processing("create:" + fanType,
                array(J.withComponents(fm("wet_ball_lid"), coating)), array(result(lid))));
        if (ball == Ball.DREAM && fanType.equals("haunting")) {
            put("ending/" + ball.cobblemonId + "_lid", Cond.DRAGONS_PLUS_ENDING, processing("create_dragons_plus:ending",
                    array(J.withComponents(fm("wet_ball_lid"), coating)), array(result(lid))));
        }
        if (fanType.equals("splashing")) {
            put("freezing/" + ball.cobblemonId + "_lid", Cond.DRAGONS_PLUS, processing("create_dragons_plus:freezing",
                    array(J.withComponents(fm("wet_ball_lid"), coating)), array(result(lid))));
        }
    }

    // Enamels, glazes, dusts, patina and the fallback sap (DESIGN.md 2.3, 4.4)

    private void enamels() {
        put("mixing/boiled_enamel", heated(processing("create:mixing",
                array(item("minecraft:sugar"), fluid("#" + NS + ":apricorn_saps", 250)),
                array(fluidResult(fm("boiled_enamel"), 250)))));
        put("mixing/hydrophobic_enamel", heated(processing("create:mixing",
                array(tag(NS + ":hydrophobic_agents"), fluid("#" + NS + ":enamel/blue", 250)),
                array(fluidResult(fm("hydrophobic_enamel"), 250)))));
        put("mixing/luminescent_enamel", heated(processing("create:mixing",
                array(item("minecraft:amethyst_shard"), item("minecraft:amethyst_shard"), item("minecraft:glowstone_dust"),
                        fluid("#" + NS + ":enamel/green", 250)),
                array(fluidResult(fm("luminescent_enamel"), 250)))));
        put("mixing/gilded_enamel", heated(processing("create:mixing",
                array(tag("c:nuggets/gold"), tag("c:nuggets/gold"), tag("c:nuggets/gold"), item("minecraft:quartz"),
                        fluid("#" + NS + ":enamel/yellow", 250)),
                array(fluidResult(fm("gilded_enamel"), 250)))));
        put("mixing/obsidian_enamel", heated(processing("create:mixing",
                array(item("create:powdered_obsidian"), item("create:powdered_obsidian"), fluid("#" + NS + ":enamel/black", 250)),
                array(fluidResult(fm("obsidian_enamel"), 250)))));
        put("mixing/tumblestone_glaze", processing("create:mixing",
                array(item(fm("tumblestone_dust")), item(fm("tumblestone_dust")), fluid("minecraft:water", 250)),
                array(fluidResult(fm("tumblestone_glaze"), 250))));
        put("mixing/sky_glaze", processing("create:mixing",
                array(item(fm("sky_tumblestone_dust")), item(fm("sky_tumblestone_dust")), fluid("minecraft:water", 250)),
                array(fluidResult(fm("sky_glaze"), 250))));
        // 0.9.0 (PLAN_090 3.2): four berries, apricorns, mint leaves or roots and water make the slurry the Restoration Tank takes (no
        // heat, no condition: harmless without the tank, and a fertilizer for Slice & Dice's Sprinkler)
        // 1.0.4: and bone meal. The mixer takes the recipe with the most ingredients, so without it the slurry took any Basin with
        // four leeks, berries or apricorns and water, and the Medicinal Brew, the caramel or a sap never started there
        put("mixing/organic_slurry", processing("create:mixing",
                array(tag(NS + ":slurry_organics"), tag(NS + ":slurry_organics"), tag(NS + ":slurry_organics"),
                        tag(NS + ":slurry_organics"), item("minecraft:bone_meal"), fluid("minecraft:water", 250)),
                array(fluidResult(fm("organic_slurry"), 250))));
        put("mixing/patina_solution", processing("create:mixing",
                array(item("create:crushed_raw_copper"), item("minecraft:bone_meal"), fluid("minecraft:water", 1000)),
                array(fluidResult(fm("patina_solution"), 1000))));

        // Tumblestone dusts: Millstone 4, Crushing Wheels 4 + 25 % one more
        for (String stone : List.of("tumblestone", "sky_tumblestone")) {
            put("milling/" + stone + "_dust", time(processing("create:milling", array(item("cobblemon:" + stone)),
                    array(result(fm(stone + "_dust"), 4))), 150));
            put("crushing/" + stone + "_dust", time(processing("create:crushing", array(item("cobblemon:" + stone)),
                    array(result(fm(stone + "_dust"), 4), result(fm(stone + "_dust"), 1, 0.25f))), 150));
        }

        // Factory patina: copper block -> exposed -> weathered -> oxidized, 250 mB per step
        String[] copper = {"copper_block", "exposed_copper", "weathered_copper", "oxidized_copper"};
        for (int i = 0; i + 1 < copper.length; i++) {
            put("filling/" + copper[i + 1], processing("create:filling",
                    array(item("minecraft:" + copper[i]), fluid(fm("patina_solution"), 250)),
                    array(result("minecraft:" + copper[i + 1]))));
        }

        // Apricorn sap: apricorn + water in an unheated Mixer, the washed apricorn as a by-product
        for (LidColor c : LidColor.values()) {
            put("mixing/" + c.id + "_apricorn_sap", processing("create:mixing",
                    array(item("cobblemon:" + c.id + "_apricorn"), fluid("minecraft:water", 1000)),
                    array(fluidResult(fm(c.id + "_apricorn_sap"), 1500), result(fm("washed_apricorn")))));
        }

        // Elite alloy, superheated
        put("mixing/elite_alloy", superheated(processing("create:mixing",
                array(tag("c:ingots/netherite"), item("minecraft:netherite_scrap"), item("minecraft:echo_shard"),
                        fluid(fm("gilded_enamel"), 100)),
                array(result(fm("elite_alloy"))))));
    }

    // Blanks, bases and mechanisms (DESIGN.md 4.2)

    private void basesAndMechanisms() {
        // 0.6.0: the Stamp Press makes every blank. Copper: an ingot is stamped, a Saw cuts the blank into the base (a
        // blank is no copper plate, so New Age's wire recipe never competes and the Saw needs no filter). The other tiers:
        // a sheet is stamped, a Press flattens the blank into the base, as with the stamp in a Deployer before.
        blank("copper", null, "#c:ingots/copper");
        put("cutting/copper_ball_base", time(processing("create:cutting", array(item(fm("stamped_copper_blank"))),
                array(result(fm("copper_ball_base")))), 100));
        blank("iron", null, "#c:plates/iron");
        blank("brass", Cond.NEW_AGE, "create_new_age:overcharged_golden_sheet");
        blank("brass", Cond.NO_NEW_AGE, "#c:plates/brass");
        blank("sturdy", null, "create:sturdy_sheet");
        for (String tier : List.of("iron", "brass", "sturdy")) {
            put("pressing/" + tier + "_ball_base", processing("create:pressing",
                    array(item(fm("stamped_" + tier + "_blank"))), array(result(fm(tier + "_ball_base")))));
        }

        String quartz = "create:polished_rose_quartz";
        // 0.5.0: the copper mechanism before brass: a dry core in an unheated Mixer (base, copper block, shaft), then
        // soldered with lava and quenched with water by Spouts and pressed
        put("mixing/unsoldered_copper_core", processing("create:mixing",
                array(item(fm("copper_ball_base")), tag("c:storage_blocks/copper"), item("create:shaft")),
                array(result(fm("unsoldered_copper_core")))));
        mechanism(Mechanism.COPPER, null, fm("unsoldered_copper_core"),
                Step.spout("minecraft:lava", COPPER_SOLDER_LAVA), Step.spout("minecraft:water", COPPER_QUENCH_WATER), Step.press());
        mechanism(Mechanism.IRON, null, fm("iron_ball_base"),
                Step.deploy("#c:ingots/brass"), Step.press(), Step.deploy(quartz), Step.deploy(Mechanism.COPPER.item));
        mechanism(Mechanism.BRASS, Cond.NEW_AGE, fm("brass_ball_base"),
                Step.deploy("create_new_age:overcharged_gold"), Step.deploy(quartz), Step.deploy(Mechanism.IRON.item),
                Step.energise(5_000));
        mechanism(Mechanism.BRASS, Cond.NO_NEW_AGE, fm("brass_ball_base"),
                Step.deploy("#c:plates/gold"), Step.deploy(quartz), Step.deploy(Mechanism.IRON.item));
        mechanism(Mechanism.STURDY, null, fm("sturdy_ball_base"),
                Step.deploy(quartz), Step.deploy(Mechanism.BRASS.item), Step.spout("minecraft:lava", 250), Step.press());

        String wood = fm("apricorn_ball_lid");
        mechanism(Mechanism.COPPER_ANCIENT, null, wood,
                Step.deploy("#c:plates/copper"), Step.deploy("cobblemon:tumblestone"),
                Step.spout(fm("patina_solution"), ANCIENT_PATINA), Step.saw());
        mechanism(Mechanism.IRON_ANCIENT, null, wood,
                Step.deploy("#c:plates/iron"), Step.deploy(Mechanism.COPPER_ANCIENT.item), Step.saw());
        mechanism(Mechanism.BRASS_ANCIENT, null, wood,
                Step.deploy("#c:plates/brass"), Step.deploy(quartz), Step.deploy(Mechanism.IRON_ANCIENT.item), Step.saw());
        mechanism(Mechanism.STURDY_ANCIENT, null, wood,
                Step.deploy("create:powdered_obsidian"), Step.deploy("cobblemon:black_tumblestone"),
                Step.deploy(Mechanism.BRASS_ANCIENT.item), Step.press());
    }

    /** Lava and water (mB) of the copper mechanism assembly (0.5.0). */
    public static final int COPPER_SOLDER_LAVA = 50;
    public static final int COPPER_QUENCH_WATER = 250;
    /** Patina Solution (mB) of the copper ancient mechanism; every ancient mechanism contains one. */
    public static final int ANCIENT_PATINA = 250;

    private void blank(String tier, Cond cond, String material) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "factoriomon:stamping");
        o.add("ingredients", array(ingredient(material)));
        o.add("results", array(result(fm("stamped_" + tier + "_blank"))));
        put("stamping/stamped_" + tier + "_blank", cond, o);
    }

    private void mechanism(Mechanism m, Cond cond, String start, Step... steps) {
        String transitional = fm(m.ancient ? "unfinished_ancient_mechanism" : "unfinished_mechanism");
        put("sequenced_assembly/mechanism/" + m.item.substring(NS.length() + 1), cond,
                assembly(start, transitional, m.item, List.of(steps)));
    }

    // The 48 balls (DESIGN.md 7)

    /** Calibrations of lines whose Energiser step is dropped without New Age: HIGH-strict for modern balls, time ×1.5. */
    public static final double NO_NEW_AGE_TIME = 1.5;
    public static final int HIGH_TIME = 60;
    public static final int ELITE_TIME = 200;

    private void balls() {
        for (Line line : BallLines.LINES.values()) {
            String name = line.ball().cobblemonId;
            if (!line.assembled()) {
                // 0.5.0, modern copper: Press over a Basin or a Spout, no assembly
                BallLines.Made made = line.made();
                JsonArray in = new JsonArray();
                made.items().forEach(i -> in.add(ingredient(i)));
                if (made.fluid() != null) {
                    in.add(fluid(made.fluid(), made.amount()));
                }
                put((made.basin() ? "compacting" : "filling") + "/ball/" + name,
                        processing(made.type(), in, array(result(line.uncalibrated()))));
                put("calibrating/" + name, calibrating(line, line.window(), 0));
            } else if (line.needsNewAgePair()) {
                put("sequenced_assembly/ball/" + name, Cond.NEW_AGE,
                        assembly(line.mechanism().item, line.uncalibrated(), line.uncalibrated(), line.steps()));
                put("sequenced_assembly/ball/" + name, Cond.NO_NEW_AGE,
                        assembly(line.mechanism().item, line.uncalibrated(), line.uncalibrated(), line.stepsWithoutNewAge()));
                put("calibrating/" + name, Cond.NEW_AGE, calibrating(line, line.window(), 0));
                int base = line.elite() ? ELITE_TIME : HIGH_TIME;
                Window window = line.ancient() ? line.window() : Window.HIGH_STRICT;
                put("calibrating/" + name, Cond.NO_NEW_AGE, calibrating(line, window, (int) Math.round(base * NO_NEW_AGE_TIME)));
            } else {
                put("sequenced_assembly/ball/" + name,
                        assembly(line.mechanism().item, line.uncalibrated(), line.uncalibrated(), line.steps()));
                put("calibrating/" + name, calibrating(line, line.window(), 0));
            }
        }
    }

    /**
     * Ancient balls shatter above their window ({@code destroy}); elite balls never fail, so the elite ancient
     * Origin ball waits above its window instead (decision of stage 3, DESIGN.md 13).
     */
    private static JsonObject calibrating(Line line, Window window, int ticks) {
        boolean destroy = line.ancient() && !line.elite();
        JsonObject o = new JsonObject();
        o.addProperty("type", NS + ":calibrating");
        o.add("ingredient", item(line.uncalibrated()));
        o.add("result", J.stack(line.result(), 1));
        o.addProperty("window", window.json);
        o.add("yield", J.ints(line.yields()));
        if (line.scrapChance() > 0) {
            o.addProperty("scrap_chance", line.scrapChance());
        }
        if (line.scrapChance() > 0 || destroy) {
            o.add("scrap", J.stack(line.mechanism().scrap, 1));
        }
        o.addProperty("overspeed", destroy ? "destroy" : "reject");
        if (ticks > 0) {
            o.addProperty("processing_time", ticks);
        }
        if (line.elite()) {
            o.addProperty("elite", true);
        } else if (line.zeroScrapLevers() != 3) {
            o.addProperty("zero_scrap_levers", line.zeroScrapLevers());
        }
        if (!line.dupe()) {
            o.addProperty("dupe", false);
        }
        return o;
    }

    private static JsonObject assembly(String start, String transitional, String result, List<Step> steps) {
        return assembly(start, transitional, result, 1, steps);
    }

    private static JsonObject assembly(String start, String transitional, String result, int loops, List<Step> steps) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "create:sequenced_assembly");
        o.add("ingredient", ingredient(start));
        o.addProperty("loops", loops);
        o.add("results", array(result(result)));
        JsonArray sequence = new JsonArray();
        steps.forEach(s -> sequence.add(s.json(transitional)));
        o.add("sequence", sequence);
        o.add("transitional_item", J.stack(transitional, 1));
        return o;
    }

    // Scrap loop (DESIGN.md 4.3)

    private void scrapLoop() {
        casing("deformed_copper_casing", Mechanism.COPPER, null);
        casing("deformed_iron_casing", Mechanism.IRON, null);
        casing("deformed_brass_casing", Mechanism.BRASS, Cond.NEW_AGE);
        casing("deformed_brass_casing", Mechanism.BRASS, Cond.NO_NEW_AGE);

        // Splintered ancient casing: wood does not melt; the copper of the copper ancient mechanism every ancient
        // mechanism contains comes back from Crushing Wheels only.
        String splinter = fm("splintered_ancient_casing");
        JsonArray crushed = array(result(fm("apricorn_crumb"), 2), result(fm("tumblestone_dust"), 1, 0.5f));
        ScrapCost.crushed(ScrapCost.mechanism(Mechanism.COPPER_ANCIENT, false)).forEach((metal, n) ->
                ScrapCost.asStacks(metal, n).forEach(s -> crushed.add(result((String) s[0], (Integer) s[1]))));
        put("crushing/splintered_ancient_casing", time(processing("create:crushing", array(item(splinter)), crushed), 200));
        put("milling/splintered_ancient_casing", time(processing("create:milling", array(item(splinter)),
                array(result(fm("apricorn_crumb"), 2), result(fm("tumblestone_dust"), 1, 0.5f))), 200));
    }

    private void casing(String casing, Mechanism m, Cond cond) {
        var cost = ScrapCost.mechanism(m, cond != Cond.NO_NEW_AGE);
        JsonArray out = new JsonArray();
        ScrapCost.crushed(cost).forEach((metal, n) ->
                ScrapCost.asStacks(metal, n).forEach(s -> out.add(result((String) s[0], (Integer) s[1]))));
        out.add(result(fm("apricorn_crumb"), 1, 0.5f));
        put("crushing/" + casing, cond, time(processing("create:crushing", array(item(fm(casing))), out), 250));
        if (cond != Cond.NO_NEW_AGE) {
            // The furnace result is the same with and without New Age (copper is the largest metal of every tier).
            ScrapCost.Metal main = ScrapCost.mainMetal(cost);
            int ingots = ScrapCost.smeltedIngots(cost);
            put("smelting/" + casing, cooking("minecraft:smelting", item(fm(casing)), main.ingot, ingots, 200));
            put("blasting/" + casing, cooking("minecraft:blasting", item(fm(casing)), main.ingot, ingots, 100));
        }
    }

    // Cooking in Create's machines (0.4.0, DESIGN.md 17): only in cooking mode CREATE, when the campfire pot is off.
    // Every recipe here has the CREATE_COOKING condition; the caramel ties the branch to the apricorn sap economy.

    public static final String CARAMEL = NS + ":apricorn_caramel";
    /** Caramel per step of the Exp. Candy ladder, XS to XL (mB). */
    public static final int[] CANDY_CARAMEL = {25, 100, 150, 250, 250};
    /** Exp. Candies, smallest first. */
    public static final List<String> EXP_CANDIES = List.of("xs", "s", "m", "l", "xl");
    /**
     * The twelve stat (IV) candies of Cobblemon 1.8: candy, berry, and the second ingredient (honeycomb raises the IV,
     * the Enigma Berry lowers it). As in Cobblemon's campfire pot recipes {@code <candy>_xl}: XL + 4 + 4 → 3.
     */
    public static final List<String[]> STAT_CANDIES = List.of(
            new String[]{"health_candy", "cobblemon:pomeg_berry", "minecraft:honeycomb"},
            new String[]{"mighty_candy", "cobblemon:kelpsy_berry", "minecraft:honeycomb"},
            new String[]{"tough_candy", "cobblemon:qualot_berry", "minecraft:honeycomb"},
            new String[]{"smart_candy", "cobblemon:hondew_berry", "minecraft:honeycomb"},
            new String[]{"courage_candy", "cobblemon:grepa_berry", "minecraft:honeycomb"},
            new String[]{"quick_candy", "cobblemon:tamato_berry", "minecraft:honeycomb"},
            new String[]{"sickly_candy", "cobblemon:pomeg_berry", "cobblemon:enigma_berry"},
            new String[]{"weak_candy", "cobblemon:kelpsy_berry", "cobblemon:enigma_berry"},
            new String[]{"brittle_candy", "cobblemon:qualot_berry", "cobblemon:enigma_berry"},
            new String[]{"numb_candy", "cobblemon:hondew_berry", "cobblemon:enigma_berry"},
            new String[]{"coward_candy", "cobblemon:grepa_berry", "cobblemon:enigma_berry"},
            new String[]{"slow_candy", "cobblemon:tamato_berry", "cobblemon:enigma_berry"});
    /** Sweets for Milcery's evolution and the dye of each, as in Cobblemon's campfire pot recipes. */
    public static final List<String[]> SWEETS = List.of(
            new String[]{"berry_sweet", "blue"}, new String[]{"clover_sweet", "green"},
            new String[]{"flower_sweet", "orange"}, new String[]{"love_sweet", "pink"},
            new String[]{"ribbon_sweet", "purple"}, new String[]{"star_sweet", "yellow"},
            new String[]{"strawberry_sweet", "red"});

    private void cooking() {
        Cond c = Cond.CREATE_COOKING;
        // Caramel: any apricorn sap + honey + a crumb (not sugar: sap + sugar is the boiled enamel)
        put("mixing/apricorn_caramel", c, heated(processing("create:mixing",
                array(item(fm("apricorn_crumb")), fluid("#" + NS + ":apricorn_saps", 250), fluid("#c:honey", 250)),
                array(fluidResult(CARAMEL, 500)))));

        // Exp. Candies: XS from Create's experience nuggets or sculk, then the campfire pot's ratios (6 XS, 3 S, 3 M,
        // 3 L) with caramel and heat; XL only on a sequenced assembly line.
        JsonArray xp = array(item("create:experience_nugget"), item("minecraft:sculk"));
        put("mixing/exp_candy_xs", c, heated(processing("create:mixing",
                array(xp, xp.deepCopy(), fluid(CARAMEL, CANDY_CARAMEL[0])), array(result("cobblemon:exp_candy_xs")))));
        int[] ladder = {6, 3, 3};
        for (int i = 1; i <= 3; i++) {
            JsonArray in = new JsonArray();
            for (int n = 0; n < ladder[i - 1]; n++) {
                in.add(item("cobblemon:exp_candy_" + EXP_CANDIES.get(i - 1)));
            }
            in.add(fluid(CARAMEL, CANDY_CARAMEL[i]));
            put("compacting/exp_candy_" + EXP_CANDIES.get(i), c, heated(processing("create:compacting", in,
                    array(result("cobblemon:exp_candy_" + EXP_CANDIES.get(i))))));
        }
        put("sequenced_assembly/exp_candy_xl", c, assembly("cobblemon:exp_candy_l", fm("unfinished_exp_candy"),
                "cobblemon:exp_candy_xl", List.of(Step.deploy("cobblemon:exp_candy_l"), Step.deploy("cobblemon:exp_candy_l"),
                        Step.spout(CARAMEL, CANDY_CARAMEL[4]), Step.press())));

        // Rare Candy: one XL (about one level at level 99) with caramel and gilded enamel, superheated
        put("compacting/rare_candy", c, superheated(processing("create:compacting",
                array(item("cobblemon:exp_candy_xl"), fluid(CARAMEL, 250), fluid(fm("gilded_enamel"), 100)),
                array(result("cobblemon:rare_candy")))));

        // Stat candies: only the XL recipe of the pot (3 candies), plus caramel and heat
        for (String[] s : STAT_CANDIES) {
            JsonArray in = array(item("cobblemon:exp_candy_xl"));
            for (int n = 0; n < 4; n++) {
                in.add(item(s[1]));
            }
            for (int n = 0; n < 4; n++) {
                in.add(item(s[2]));
            }
            in.add(fluid(CARAMEL, 100));
            put("compacting/" + s[0], c, heated(processing("create:compacting", in, array(result("cobblemon:" + s[0], 3)))));
        }

        // Medicinal Brew: Cobblemon's brewing stand recipe stays; this one is for automation (bottle and water, as the pot
        // takes the bottle). 0.7.0: no heat (in the pack the Blaze Burner is lit only at a fortress spawner)
        put("mixing/medicinal_brew", c, processing("create:mixing",
                array(item("cobblemon:medicinal_leek"), item("minecraft:glass_bottle"), fluid("minecraft:water", 250)),
                array(result("cobblemon:medicinal_brew"))));
        // 0.7.0 (DESIGN.md 22.2): the early medicine without heat: the brewing stand's Potion, Super Potion and Ether on the
        // brew, and the pot's status heals (a bottle, the berry and water)
        for (String[] m : MIXER_MEDICINE) {
            put("mixing/" + m[0], c, processing("create:mixing",
                    array(item("cobblemon:medicinal_brew"), ingredient(m[1])), array(result("cobblemon:" + m[0]))));
        }
        for (String[] m : STATUS_HEALS) {
            put("mixing/" + m[0], c, processing("create:mixing",
                    array(item("minecraft:glass_bottle"), item(m[1]), fluid("minecraft:water", 250)),
                    array(result("cobblemon:" + m[0]))));
        }

        // Revives: about 2.5 times the pot's price. 0.7.0: both without heat; the Max Revive (the Healing Machine needs one)
        // keeps its price. Mega Showdown's soups moved to the Apothecary Vat (vat()).
        // 0.7.2: the Revive has a timer between crafts: processing_time 1000 (Create: ticks = log2(int(512/rpm)) * ceil(0.15 * time) + 1,
        // about 24.5 s at 64 rpm, 17 s at 128, 9.5 s at 256, plus ~2 s of wind-up). Max Revive: + 250 mB of honey.
        // 0.9.0 (PLAN_090 1.2): a Big Root (1.0.1: a Superb Remedy), sugar and 250 mB of water, unheated; the brew, the heal powder and the honey are
        // gone from it (the Max Revive keeps its two Revives, the Vivichoke, the melon and 250 mB of honey).
        put("mixing/revive", c, time(processing("create:mixing",
                array(item("cobblemon:superb_remedy"), item("minecraft:sugar"), fluid("minecraft:water", 250)),
                array(result("cobblemon:revive"))), REVIVE_TIME));
        // Final balance: the Vivichoke or the Heal Powder (the tag factoriomon:max_revive_herbs), so the Heal Powder of the Revival Herb
        // is not a dead end once its crafting table recipe is gone. A tag, not a compound ingredient: JEI cycles it and the tests read one entry.
        put("mixing/max_revive", c, processing("create:mixing",
                array(item("cobblemon:revive"), item("cobblemon:revive"), tag(MAX_REVIVE_HERBS),
                        item("minecraft:glistering_melon_slice"), fluid("#c:honey", MAX_REVIVE_HONEY)),
                array(result("cobblemon:max_revive"))));

        // Evolution items: the seven sweets (Milcery) and the Whipped Dream (Swirlix), unheated
        for (String[] s : SWEETS) {
            put("mixing/" + s[0], c, processing("create:mixing",
                    array(tag("c:dyes/" + s[1]), item("minecraft:sugar"), fluid(CARAMEL, 100)),
                    array(result("cobblemon:" + s[0]))));
        }
        put("mixing/whipped_dream", c, processing("create:mixing",
                array(item("minecraft:sweet_berries"), item("minecraft:sugar"), fluid("#c:milk", 250), fluid(CARAMEL, 100)),
                array(result("cobblemon:whipped_dream"))));

        // The only mochi left: it resets EVs
        put("mixing/fresh_start_mochi", c, heated(processing("create:mixing",
                array(item("cobblemon:hearty_grains"), item("cobblemon:enigma_berry"), fluid("#c:honey", 250)),
                array(result("cobblemon:fresh_start_mochi", 3)))));
        // 0.9.0: the six EV mochi and the Poké Bait of the pot (its recipes are removed in CREATE), with 250 mB of honey
        // instead of the honey bottle
        for (String[] m : EV_MOCHI) {
            put("mixing/" + m[0], c, heated(processing("create:mixing",
                    array(item("cobblemon:hearty_grains"), item("cobblemon:" + m[1] + "_berry"), fluid("#c:honey", 250)),
                    array(result("cobblemon:" + m[0], 3)))));
        }
        put("mixing/poke_bait", c, processing("create:mixing",
                array(tag("c:mushrooms"), item("minecraft:wheat"), fluid("#c:honey", 250)),
                array(result("cobblemon:poke_bait", 4))));
        // Final balance: the Remedy line of the crafting table (removed in CREATE by RecipeRemovals), with the exact ingredients of
        // Cobblemon 1.8.4: a Remedy and a remedy berry; the Fine Remedy and an Energy Root (1.0.4: the second way of the table, a Remedy, a remedy berry and a root, is not on the Mixer).
        // Unheated. The Superb Remedy takes 250 mB of water. The first tier (a Big Root alone) is Cobblemon's own Create milling
        // (cobblemon:mod_compatibility/create/milling/big_root: a Remedy and, at 75 %, another), which stays. 1.0.1: the Revive now takes a Superb Remedy.


        // Ice for a burn: two Burn Heals from one berry. The ice stands in for the water, so the recipe of STATUS_HEALS is not inside this one
        put("mixing/burn_heal_from_ice", c, processing("create:mixing",
                array(item("minecraft:glass_bottle"), item("minecraft:glass_bottle"), item("cobblemon:rawst_berry"), item("minecraft:ice")),
                array(result("cobblemon:burn_heal", 2))));
        String berries = "cobblemon:remedy_berries";
        put("mixing/fine_remedy", c, processing("create:mixing",
                array(item("cobblemon:remedy"), tag(berries)), array(result("cobblemon:fine_remedy"))));
        put("mixing/superb_remedy", c, processing("create:mixing",
                array(item("cobblemon:fine_remedy"), item("cobblemon:energy_root"), fluid("minecraft:water", SUPERB_REMEDY_WATER)),
                array(result("cobblemon:superb_remedy"))));
        // 1.0.4: no Superb Remedy straight from a Remedy: the Fine Remedy lay inside it, so a Mixer still waiting for the root or the water
        // made Fine Remedies. The line is Remedy → Fine Remedy → Superb Remedy.
        potDishes(c);
    }

    /**
     * 1.0.0 (PLAN_100 phases C to F): the dishes of the pot that cooking mode CREATE used to lose. The bases are Mixer recipes without heat; the
     * seasoning is the vat's ({@link #VAT_SEASONED}). Every recipe takes the pot's items one to one, a milk or honey bottle becoming 250 mB.
     */
    private void potDishes(Cond c) {
        String grains = "cobblemon:hearty_grains";
        JsonObject milk = fluid("#c:milk", 250);
        JsonObject honey = fluid("#c:honey", 250);
        // Aprijuice (phase C): apricorn, Pep-Up Flower and Energy Root, no water (the sap is an apricorn and water), no heat
        for (String colour : PotRecipeIds.COLOURS) {
            put("mixing/aprijuice/" + colour, c, processing("create:mixing",
                    array(item("cobblemon:" + colour + "_apricorn"), item(PEP_UP), item("cobblemon:energy_root")),
                    array(result("cobblemon:aprijuice_" + colour))));
        }
        // Poké Snack (phase D): 3 milk, 2 honey, a Vivichoke and 3 grains of the pot's pattern
        put("mixing/poke_snack", c, time(processing("create:mixing",
                array(item("cobblemon:vivichoke"), item(grains), item(grains), item(grains), fluid("#c:milk", 750), fluid("#c:honey", 500)),
                array(result("cobblemon:poke_snack"))), 200));
        // Sinister Tea, Ponigiri and Poké Cake (phase E)
        JsonArray bowls = array(item("minecraft:bowl"), item("minecraft:bowl"), item("minecraft:bowl"));
        put("mixing/sinister_tea", c, processing("create:mixing", with(bowls, fluid("minecraft:water", 250)),
                array(result("cobblemon:sinister_tea", 3))));
        put("mixing/sinister_tea_with_milk", c, processing("create:mixing", with(bowls, milk.deepCopy()),
                array(result("cobblemon:sinister_tea", 3))));
        for (String[] cup : TEACUPS) {
            JsonArray cups = array(item("cobblemon:" + cup[0]), item("cobblemon:" + cup[0]), item("cobblemon:" + cup[0]));
            put("mixing/sinister_tea_" + cup[0], c, processing("create:mixing", with(cups, fluid("minecraft:water", 250)),
                    array(teaInCup(cup[0], Integer.parseInt(cup[1])))));
            put("mixing/sinister_tea_" + cup[0] + "_with_milk", c, processing("create:mixing", with(cups, milk.deepCopy()),
                    array(teaInCup(cup[0], Integer.parseInt(cup[1])))));
        }
        put("mixing/ponigiri", c, processing("create:mixing",
                array(item(grains), item(grains), item(grains), item("minecraft:dried_kelp")), array(result("cobblemon:ponigiri", 3))));
        put("mixing/poke_cake", c, processing("create:mixing",
                array(item("minecraft:sugar"), item("minecraft:sugar"), item("cobblemon:vivichoke"), item(grains), item(grains), item(grains),
                        fluid("#c:milk", 750)),
                array(result("cobblemon:poke_cake"))));
        // The fourteen dishes without seasoning (phase F)
        dish(c, "big_malasada", 1, array(item("minecraft:wheat"), item("minecraft:sugar"), item("minecraft:melon"), milk.deepCopy()));
        dish(c, "casteliacone", 1, array(item("minecraft:wheat"), item("minecraft:snowball"), item("minecraft:sugar"), milk.deepCopy()));
        dish(c, "lava_cookie", 4, array(item(grains), item(grains), item("minecraft:dried_kelp"), item("minecraft:magma_cream")));
        dish(c, "old_gateau", 1, array(item("minecraft:potato"), item("minecraft:beetroot"), item("minecraft:sugar"), honey.deepCopy()));
        dish(c, "jubilife_muffin", 1, array(item(grains), item(grains), item("minecraft:sweet_berries"), honey.deepCopy()));
        dish(c, "lumiose_galette", 2, array(item("minecraft:wheat"), item("minecraft:sugar"), item("minecraft:glow_berries"), milk.deepCopy()));
        dish(c, "pewter_crunchies", 1, array(item(grains), item(grains), item("minecraft:pumpkin_seeds"), honey.deepCopy()));
        dish(c, "sweet_heart", 1, array(item("cobblemon:eggant_berry"), item("minecraft:cocoa_beans"), item("minecraft:cocoa_beans"), item("minecraft:sugar")));
        dish(c, "candied_apple", 1, array(ingredient("minecraft:apple|#cobblemon:apples"), item("minecraft:sugar"), item("minecraft:stick")));
        dish(c, "candied_berry", 1, array(tag("cobblemon:berries"), tag("cobblemon:berries"), tag("cobblemon:berries"), item("minecraft:stick"),
                item("minecraft:sugar")));
        dish(c, "potato_mochi", 4, array(item(grains), item("minecraft:potato"), honey.deepCopy()));
        dish(c, "smoked_tail_curry", 1, array(item(grains), item("cobblemon:tasty_tail"), item("minecraft:carrot"), item("cobblemon:galarica_nuts")));
        dish(c, "open_faced_sandwich", 1, array(item("minecraft:bread"), item("minecraft:egg"), tag("c:foods/raw_meat"), tag("cobblemon:sandwich_veggies")));
        dish(c, "vivichoke_dip", 1, array(item("cobblemon:vivichoke"), item("minecraft:bowl"), ingredient("#c:foods/bread"), milk.deepCopy()));
    }

    /** The 14 dishes of the pot without seasoning: a Mixer recipe each, no heat (the Basin's items first, fluids last). */
    public static final List<String> POT_DISHES = List.of("big_malasada", "casteliacone", "lava_cookie", "old_gateau", "jubilife_muffin",
            "lumiose_galette", "pewter_crunchies", "sweet_heart", "candied_apple", "candied_berry", "potato_mochi", "smoked_tail_curry",
            "open_faced_sandwich", "vivichoke_dip");

    /** The two empty cups of the pot's tea recipes and their {@code custom_model_data}, as in Cobblemon's recipes of 1.8.4. */
    public static final List<String[]> TEACUPS = List.of(new String[]{"unremarkable_teacup", "3"}, new String[]{"masterpiece_teacup", "2"});

    /** A Sinister Tea that is drunk from a cup and gives it back: the components of the pot's recipe, written into Create's output. */
    private static JsonObject teaInCup(String cup, int model) {
        JsonObject back = new JsonObject();
        back.addProperty("id", "cobblemon:" + cup);
        JsonObject food = new JsonObject();
        food.addProperty("nutrition", 0);
        food.addProperty("saturation", 0);
        food.addProperty("can_always_eat", true);
        food.add("using_converts_to", back);
        JsonObject components = new JsonObject();
        components.add("minecraft:food", food);
        components.addProperty("minecraft:custom_model_data", model);
        return J.withComponents(result("cobblemon:sinister_tea", 3), components);
    }

    private void dish(Cond c, String name, int count, JsonArray ingredients) {
        put("mixing/food/" + name, c, processing("create:mixing", ingredients, array(result("cobblemon:" + name, count))));
    }

    /** The items of {@code items} with a fluid ingredient appended. */
    private static JsonArray with(JsonArray items, JsonObject fluid) {
        JsonArray all = items.deepCopy();
        all.add(fluid);
        return all;
    }

    /** 0.9.0: the EV mochi of the pot (group {@code ev_mochi}, 3 each) and the berry of each. */
    public static final List<String[]> EV_MOCHI = List.of(
            new String[]{"health_mochi", "pomeg"}, new String[]{"muscle_mochi", "kelpsy"},
            new String[]{"resist_mochi", "qualot"}, new String[]{"genius_mochi", "hondew"},
            new String[]{"clever_mochi", "grepa"}, new String[]{"swift_mochi", "tamato"});

    /** 0.7.2: the Revive's Create processing time (see cooking()); 100 is Create's default speed factor 1. */
    public static final int REVIVE_TIME = 1000;
    /** 0.7.2: honey in a Max Revive, mB (0.9.0: a Revive takes water, not honey). */
    public static final int MAX_REVIVE_HONEY = 250;
    /** Final balance: the Max Revive takes either of these (an item tag of ours, both entries required). */
    public static final String MAX_REVIVE_HERBS = NS + ":max_revive_herbs";
    /** Final balance: water of the Superb Remedy on the Mixer, mB. */
    public static final int SUPERB_REMEDY_WATER = 250;

    /** 0.7.0: the brew's medicine on the Mixer, unheated: item, second ingredient (as at Cobblemon's brewing stand). */
    public static final List<String[]> MIXER_MEDICINE = List.of(
            new String[]{"potion", "cobblemon:oran_berry"},
            new String[]{"super_potion", "#cobblemon:super_potion_ingredients"},
            new String[]{"ether", "cobblemon:leppa_berry"});
    /** 0.7.0: the status heals of the pot and the brewing stand: a glass bottle, the berry and 250 mB of water. */
    public static final List<String[]> STATUS_HEALS = List.of(
            new String[]{"antidote", "cobblemon:pecha_berry"},
            new String[]{"awakening", "cobblemon:chesto_berry"},
            new String[]{"burn_heal", "cobblemon:rawst_berry"},
            new String[]{"ice_heal", "cobblemon:aspear_berry"},
            new String[]{"paralyze_heal", "cobblemon:cheri_berry"},
            new String[]{"full_heal", "cobblemon:lum_berry"});

    // The Apothecary Vat (0.7.0, DESIGN.md 22): only in cooking mode CREATE. Each recipe: result id (and count), the item
    // ingredients, water in mB, base ticks at tier I and 128 RPM, and the lowest power tier (I..III) it runs at.

    public static final String VAT_TYPE = NS + ":apothecary_brewing";
    public static final String VAT = NS + ":apothecary_vat";

    /** A recipe of the vat; {@code result} is {@code ns:path}, {@code inputs} item or tag references. */
    public record VatRecipe(String path, String result, int count, List<String> inputs, int water, int ticks, int minTier,
                            Seasoning seasoning) {
        public VatRecipe(String path, String result, int count, List<String> inputs, int water, int ticks, int minTier) {
            this(path, result, count, inputs, water, ticks, minTier, null);
        }
    }

    /**
     * 1.0.0: the seasoning of a vat recipe (the inputs after the first are seasonings): names of Cobblemon's processors and whether the result is a
     * copy of the first input. {@link #BAIT} is written as the old flag {@code bait_seasoning}, so the files of 0.9.0 do not change.
     */
    public record Seasoning(List<String> processors, boolean copyBase) {
        public static final Seasoning BAIT = new Seasoning(List.of("spawn_bait", "food_colour"), false);
    }

    private static final String BREW = "cobblemon:medicinal_brew";
    private static final String PEP_UP = "cobblemon:pep_up_flower";

    public static final List<VatRecipe> VAT_RECIPES = vatRecipes();

    private static List<VatRecipe> vatRecipes() {
        List<VatRecipe> v = new ArrayList<>();
        // Potions and PP: the brewing stand's chains, a tier up for each step
        v.add(new VatRecipe("hyper_potion", "cobblemon:hyper_potion", 1, List.of(BREW, "cobblemon:sitrus_berry"), 100, 200, 1));
        v.add(new VatRecipe("max_potion", "cobblemon:max_potion", 1, List.of("cobblemon:hyper_potion", "cobblemon:vivichoke"), 100, 400, 2));
        v.add(new VatRecipe("full_restore", "cobblemon:full_restore", 1, List.of("cobblemon:max_potion", "cobblemon:lum_berry"), 100, 600, 3));
        v.add(new VatRecipe("full_heal", "cobblemon:full_heal", 1, List.of("#cobblemon:full_heal_bottles", PEP_UP), 100, 160, 1));
        v.add(new VatRecipe("elixir", "cobblemon:elixir", 1, List.of(BREW, "cobblemon:hopo_berry"), 100, 200, 1));
        v.add(new VatRecipe("max_ether", "cobblemon:max_ether", 1, List.of("cobblemon:ether", PEP_UP), 100, 400, 2));
        v.add(new VatRecipe("max_elixir", "cobblemon:max_elixir", 1, List.of("cobblemon:elixir", PEP_UP), 100, 400, 2));
        v.add(new VatRecipe("pp_up", "cobblemon:pp_up", 1, List.of(BREW, "cobblemon:vivichoke"), 100, 300, 2));
        v.add(new VatRecipe("pp_max", "cobblemon:pp_max", 1, List.of("cobblemon:pp_up", "cobblemon:energy_root"), 100, 600, 3));
        // Vitamins: a PP Up and the berry, as at the brewing stand
        for (String[] vit : new String[][]{{"hp_up", "pomeg"}, {"protein", "kelpsy"}, {"iron", "qualot"}, {"calcium", "hondew"},
                {"zinc", "grepa"}, {"carbos", "tamato"}}) {
            v.add(new VatRecipe(vit[0], "cobblemon:" + vit[0], 1, List.of("cobblemon:pp_up", "cobblemon:" + vit[1] + "_berry"), 100, 300, 2));
        }
        // Battle items of the pot (cut in mode CREATE until 0.7.0): bottle, Pep-Up Flower, bone meal and the berry give 4
        for (String[] x : new String[][]{{"x_accuracy", "micle"}, {"x_attack", "liechi"}, {"x_defence", "ganlon"},
                {"x_special_attack", "petaya"}, {"x_special_defence", "apicot"}, {"x_speed", "salac"},
                {"dire_hit", "tamato"}, {"guard_spec", "starf"}}) {
            v.add(new VatRecipe(x[0], "cobblemon:" + x[0], 4, List.of("minecraft:glass_bottle", PEP_UP, "minecraft:bone_meal",
                    "cobblemon:" + x[1] + "_berry"), 250, 160, 1));
        }
        v.add(new VatRecipe("ability_capsule", "cobblemon:ability_capsule", 1, List.of("create:precision_mechanism", BREW, "create:precision_mechanism",
                "minecraft:netherite_scrap", "minecraft:echo_shard", "minecraft:netherite_scrap"), 500, 1200, 4));
        return List.copyOf(v);
    }

    /** Mega Showdown's soups (moved from the Mixer): a chain, so no recipe's inputs are inside another's. */
    public static final List<VatRecipe> VAT_SOUPS = List.of(
            new VatRecipe("max_honey", "mega_showdown:max_honey", 1, List.of("mega_showdown:max_mushroom", "minecraft:honeycomb"), 100, 120, 1),
            new VatRecipe("max_soup", "mega_showdown:max_soup", 1, List.of("mega_showdown:max_mushroom", "mega_showdown:max_mushroom",
                    "mega_showdown:max_mushroom", "minecraft:bowl"), 250, 200, 2),
            new VatRecipe("sweet_max_soup", "mega_showdown:sweet_max_soup", 1, List.of("mega_showdown:max_soup", "mega_showdown:max_honey"),
                    100, 300, 2));

    private void vat() {
        Cond c = Cond.CREATE_COOKING;
        // The vat itself: brass era, Create's parts only (a Basin in a brass casing, a Fluid Tank over it, electron tubes)
        put("crafting/apothecary_vat", c, shaped(VAT, 1, new String[]{"PTP", "EBE", "PCP"}, "P", "#c:plates/copper",
                "T", "create:fluid_tank", "E", "create:electron_tube", "B", "create:basin", "C", "create:brass_casing"));
        for (VatRecipe r : VAT_RECIPES) {
            put("apothecary_brewing/" + r.path(), c, vatBody(r));
        }
        List<Cond> mega = List.of(Cond.CREATE_COOKING, Cond.MEGA_SHOWDOWN);
        for (VatRecipe r : VAT_SOUPS) {
            put("apothecary_brewing/" + r.path(), mega, vatBody(r));
        }
        // 0.9.0 (PLAN_090 1.2): seasoned bait, the 21 mints in two sizes, and the dormant Ability Patch in a New Age pair
        for (VatRecipe r : VAT_BAIT) {
            put("apothecary_brewing/" + r.path(), c, vatBody(r));
        }
        for (VatRecipe r : VAT_MINTS) {
            put("apothecary_brewing/" + r.path(), c, vatBody(r));
        }
        // 1.0.0 (PLAN_100 1): seasoned aprijuice, Poké Snack and Sinister Tea: the base from the Mixer, the seasonings here
        for (VatRecipe r : VAT_SEASONED) {
            put("apothecary_brewing/" + r.path(), c, vatBody(r));
        }
        for (Cond age : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
            put("apothecary_brewing/dormant_ability_patch", List.of(c, age),
                    vatBody(age == Cond.NEW_AGE ? VAT_DORMANT_NEW_AGE : VAT_DORMANT_NO_NEW_AGE));
        }
    }

    /** 1.0.0: the tags of the seasonings the pot takes for the juice, the tea and the snack ({@code seasoningTag} of its recipes). */
    public static final String FLAVOUR_SEASONING_TAG = "#cobblemon:recipe_filters/flavour_seasoning";
    public static final String TEA_SEASONING_TAG = "#cobblemon:recipe_filters/tea_seasoning";
    public static final String APRIJUICES_TAG = "#cobblemon:aprijuices";

    /**
     * 1.0.0 (PLAN_100 1, phases C, D, E): the seasoning steps of the vat. The base item (the first input) comes from the Mixer; one to three seasonings
     * from the pot's tag turn it into a copy of itself with the seasoning written in ({@code copy_base}). Aprijuice: tier I, the ride boosts of
     * the berries; Sinister Tea: tier I, ingredients, colour and effects; Poké Snack: tier II (a strong spawn bait), colour, ingredients, bait.
     * The results are examples for JEI: at run time the result is the base.
     */
    public static final List<VatRecipe> VAT_SEASONED = vatSeasoned();

    private static List<VatRecipe> vatSeasoned() {
        List<VatRecipe> v = new ArrayList<>();
        for (int n = 1; n <= 3; n++) {
            v.add(seasonedStep("aprijuice_seasoned_" + n, APRIJUICES_TAG, "cobblemon:aprijuice_red", FLAVOUR_SEASONING_TAG, n, 100, 1,
                    List.of("ride_boosts")));
            v.add(seasonedStep("sinister_tea_seasoned_" + n, "cobblemon:sinister_tea", "cobblemon:sinister_tea", TEA_SEASONING_TAG, n, 100, 1,
                    List.of("ingredient", "food_colour", "mob_effects")));
            v.add(seasonedStep("poke_snack_seasoned_" + n, "cobblemon:poke_snack", "cobblemon:poke_snack", BAIT_SEASONING_TAG, n, 200, 2,
                    List.of("food_colour", "ingredient", "spawn_bait")));
        }
        return List.copyOf(v);
    }

    private static VatRecipe seasonedStep(String path, String base, String example, String seasoningTag, int seasonings, int ticks, int tier,
                                         List<String> processors) {
        List<String> in = new ArrayList<>();
        in.add(base);
        for (int i = 0; i < seasonings; i++) {
            in.add(seasoningTag);
        }
        return new VatRecipe(path, example, 1, in, 0, ticks, tier, new Seasoning(processors, true));
    }

    /** Cobblemon's tag of the seasonings a Poké Bait takes at the pot ({@code seasoningTag} of its recipe). */
    public static final String BAIT_SEASONING_TAG = "#cobblemon:recipe_filters/bait_seasoning";

    /**
     * 0.9.0: the seasoned bait. The vat, not the Mixer, because our code writes the effects into the result
     * ({@code bait_seasoning}); the base bait is the first input, the seasonings are the rest.
     */
    public static final List<VatRecipe> VAT_BAIT = vatBait();

    private static List<VatRecipe> vatBait() {
        List<VatRecipe> v = new ArrayList<>();
        for (int n = 1; n <= 3; n++) {
            List<String> in = new ArrayList<>();
            in.add("cobblemon:poke_bait");
            for (int i = 0; i < n; i++) {
                in.add(BAIT_SEASONING_TAG);
            }
            v.add(new VatRecipe("poke_bait_seasoned_" + n, "cobblemon:poke_bait", 1, in, 0, 100, 1, Seasoning.BAIT));
        }
        return List.copyOf(v);
    }

    /**
     * 0.9.0: the 21 mints as at Cobblemon's crafting table: nature, colour of the leaf of the raised stat and colour of the
     * leaf of the lowered one ({@code null}: the Serious Mint takes four white leaves).
     */
    public static final String[][] MINTS = {
            {"adamant", "red", "cyan"}, {"bold", "blue", "red"}, {"brave", "red", "green"}, {"calm", "pink", "red"},
            {"careful", "pink", "cyan"}, {"gentle", "pink", "blue"}, {"hasty", "green", "blue"}, {"impish", "blue", "cyan"},
            {"jolly", "green", "cyan"}, {"lax", "blue", "pink"}, {"lonely", "red", "blue"}, {"mild", "cyan", "blue"},
            {"modest", "cyan", "red"}, {"naive", "green", "pink"}, {"naughty", "red", "pink"}, {"quiet", "cyan", "green"},
            {"rash", "cyan", "pink"}, {"relaxed", "blue", "green"}, {"sassy", "pink", "green"}, {"serious", "white", null},
            {"timid", "green", "red"}};

    /** The berry of the vat's mint recipes by the colour of the raised leaf. */
    public static String mintBerry(String colour) {
        return "cobblemon:" + switch (colour) {
            case "red" -> "figy";
            case "blue" -> "iapapa";
            case "cyan" -> "wiki";
            case "pink" -> "aguav";
            case "green" -> "mago";
            case "white" -> "persim";
            default -> throw new IllegalArgumentException(colour);
        } + "_berry";
    }

    /** One mint from 3 + 1 leaves (tier I, 4 white for the Serious) and two from 5 + 2 (tier II, 7 white): a leaf saved on every two. */
    public static final List<VatRecipe> VAT_MINTS = vatMints();

    private static List<VatRecipe> vatMints() {
        List<VatRecipe> v = new ArrayList<>();
        for (String[] m : MINTS) {
            String up = "cobblemon:" + m[1] + "_mint_leaf";
            String down = m[2] == null ? null : "cobblemon:" + m[2] + "_mint_leaf";
            String result = "cobblemon:" + m[0] + "_mint";
            v.add(new VatRecipe("mint/" + m[0], result, 1, mintInputs(up, down, down == null ? 4 : 3, 1, m[1]), 250, 200, 1));
            v.add(new VatRecipe("mint/" + m[0] + "_batch", result, 2, mintInputs(up, down, down == null ? 7 : 5, 2, m[1]), 400, 300, 2));
        }
        return List.copyOf(v);
    }

    private static List<String> mintInputs(String up, String down, int ups, int downs, String colour) {
        List<String> in = new ArrayList<>();
        for (int i = 0; i < ups; i++) {
            in.add(up);
        }
        if (down != null) {
            for (int i = 0; i < downs; i++) {
                in.add(down);
            }
        }
        in.add(mintBerry(colour));
        return List.copyOf(in);
    }

    // The Ability Patch (0.9.0, PLAN_090 1.2): a chain of three machines, each step with a way without the mod of its machine.

    public static final String CHARGED_CAPSULE = NS + ":charged_ability_capsule";
    public static final String DORMANT_PATCH = NS + ":dormant_ability_patch";
    /** FE the Energiser takes to charge a capsule (more than its buffer is fine: it adds progress tick by tick). */
    public static final int ABILITY_CHARGE_FE = 1_500_000;
    /** Gilded enamel of the assembly without New Age, mB. */
    public static final int ABILITY_CHARGE_ENAMEL = 1000;

    /** In the order the vat draws them in JEI (three per row), symmetric: echo, capsule, echo / alloy, star, alloy / echo, capsule, echo. */
    private static final List<String> DORMANT_INPUTS = List.of(
            "minecraft:echo_shard", CHARGED_CAPSULE, "minecraft:echo_shard",
            NS + ":elite_alloy", "minecraft:nether_star", NS + ":elite_alloy",
            "minecraft:echo_shard", CHARGED_CAPSULE, "minecraft:echo_shard");
    /** With New Age the vat must run at tier V (electric only), without it at tier IV (the superheated Blaze Burner). */
    public static final VatRecipe VAT_DORMANT_NEW_AGE = new VatRecipe("dormant_ability_patch", DORMANT_PATCH, 1, DORMANT_INPUTS,
            1000, 2400, 5);
    public static final VatRecipe VAT_DORMANT_NO_NEW_AGE = new VatRecipe("dormant_ability_patch", DORMANT_PATCH, 1, DORMANT_INPUTS,
            1000, 4800, 4);

    /**
     * The paths are the plan's, not pair suffixes: the Energiser recipe and the assembly are in two folders, and so are the
     * ending and the Mixer recipe. Each half is added with its own path; the test
     * {@code abilityPatchChainIsClosedInEveryScenario} checks that exactly one half of every step loads.
     */
    private void abilityPatch() {
        Cond c = Cond.CREATE_COOKING;
        JsonObject charge = processing("create_new_age:energising", array(item("cobblemon:ability_capsule")),
                array(result(CHARGED_CAPSULE)));
        charge.addProperty("energy_needed", ABILITY_CHARGE_FE);
        add(new Entry(NS, "energising/charged_ability_capsule", charge, List.of(c, Cond.NEW_AGE)));
        add(new Entry(NS, "sequenced_assembly/charged_ability_capsule",
                assembly("cobblemon:ability_capsule", BATTLE_TRANSITIONAL, CHARGED_CAPSULE,
                        List.of(Step.deploy("minecraft:nether_star"), Step.spout(fm("gilded_enamel"), ABILITY_CHARGE_ENAMEL),
                                Step.press())),
                List.of(c, Cond.NO_NEW_AGE)));
        put("ending/ability_patch", List.of(c, Cond.DRAGONS_PLUS_ENDING), processing("create_dragons_plus:ending",
                array(item(DORMANT_PATCH)), array(result("cobblemon:ability_patch"))));
        put("mixing/ability_patch", List.of(c, Cond.NO_DRAGONS_PLUS_ENDING), superheated(processing("create:mixing",
                array(item(DORMANT_PATCH), item("minecraft:dragon_breath"), item("minecraft:dragon_breath"),
                        item("minecraft:dragon_breath"), item("minecraft:dragon_breath"), item("minecraft:end_crystal"),
                        item("minecraft:shulker_shell"), item("minecraft:shulker_shell")),
                array(result("cobblemon:ability_patch")))));
    }

    // Soft compatibilities (0.9.0, PLAN_090 phase 5): Brendon's Bottle Caps, Create: Slice & Dice and the Tera Shards of Mega Showdown.
    // Every recipe is conditional on the mod being loaded and a flag; without the mod no chain of ours breaks.

    /** The six silver caps of Brendon's Bottle Caps, by the stat they set, and the Cobblemon vitamin of that stat. */
    public static final List<String[]> SILVER_CAPS = List.of(
            new String[]{"hp", "hpsilvercap", "cobblemon:hp_up"}, new String[]{"atk", "atksilvercap", "cobblemon:protein"},
            new String[]{"def", "defsilvercap", "cobblemon:iron"}, new String[]{"spatk", "spatksilvercap", "cobblemon:calcium"},
            new String[]{"spdef", "spdefsilvercap", "cobblemon:zinc"}, new String[]{"speed", "speedsilvercap", "cobblemon:carbos"});
    public static final String BOTTLE_CAPS = "brendons_bottlecaps";
    /**
     * Final balance: the leaf of each silver cap in the recipe of Bottle Caps (the six mint colours; HP has no colour, its recipe takes the
     * Revival Herb) and the blank it starts from: the three physical caps from an iron blank, the three special ones from a sturdy blank.
     */
    public static final List<String[]> SILVER_CAP_PARTS = List.of(
            new String[]{"hp", "cobblemon:revival_herb", "iron"}, new String[]{"atk", "cobblemon:red_mint_leaf", "iron"},
            new String[]{"def", "cobblemon:blue_mint_leaf", "iron"}, new String[]{"spatk", "cobblemon:cyan_mint_leaf", "sturdy"},
            new String[]{"spdef", "cobblemon:pink_mint_leaf", "sturdy"}, new String[]{"speed", "cobblemon:green_mint_leaf", "sturdy"});
    public static final int SILVER_CAP_FE = 75_000;
    public static final int SILVER_CAP_ENAMEL = 100;
    /** The eighteen types that have a Tera Shard and a gem. */
    public static final List<String> TERA_TYPES = List.of("normal", "fire", "water", "grass", "electric", "ice", "fighting", "poison",
            "ground", "flying", "psychic", "bug", "rock", "ghost", "dragon", "dark", "steel", "fairy");
    /** Golden Cap chain: three assembly cycles, each 250 mB of gilded enamel, a precision mechanism and 1 000 000 FE, then a Press (3 000 000 FE in all). */
    public static final int GOLDEN_CAP_LOOPS = 3;
    public static final int GOLDEN_CAP_FE = 1_000_000;
    public static final int GOLDEN_CAP_ENAMEL = 250;
    public static final String SOLDERED_GOLDEN_BLANK = NS + ":soldered_golden_blank";
    public static final String SATURATED_GOLDEN_BLANK = NS + ":saturated_golden_blank";
    public static final String DORMANT_GOLDEN_CAP = NS + ":dormant_golden_cap";
    /** Stage 2 in the vat: tier VI (electric, New Age is required by the whole chain). The vat takes water only, so the 1000 mB of gilded enamel come as a bucket (the empty bucket is a second result). */
    public static final VatRecipe VAT_SATURATED_GOLDEN = new VatRecipe("saturated_golden_blank", SATURATED_GOLDEN_BLANK, 1,
            List.of("minecraft:echo_shard", "minecraft:shulker_shell", "minecraft:echo_shard",
                    NS + ":elite_alloy", SOLDERED_GOLDEN_BLANK, NS + ":elite_alloy",
                    "minecraft:echo_shard", NS + ":gilded_enamel_bucket", "minecraft:echo_shard"), 100, 4800, 6);

    /** A stage of the Golden Cap chain: lone by id (no New Age twin: without New Age the crafting table recipe stays), so no pair suffix. */
    private void golden(String path, List<Cond> conds, JsonObject body) {
        add(new Entry(NS, path, body, List.copyOf(conds)));
    }

    private void softCompat() {
        // Golden Cap, four stages (only with New Age: the Energiser; without it the crafting table recipe of Bottle Caps stays, RecipeRemovals):
        // 1. Mechanical Crafter: the six silver caps, a nether star in the middle and two netherite ingots
        List<Cond> chain = List.of(Cond.BOTTLE_CAPS, Cond.NEW_AGE);
        String[] caps = SILVER_CAPS.stream().map(c -> BOTTLE_CAPS + ":" + c[1]).toArray(String[]::new);
        golden("mechanical_crafting/bottle_caps/soldered_golden_blank", chain, mechanical(SOLDERED_GOLDEN_BLANK,
                new String[]{"HIP", "ANQ", "DIS"}, "H", caps[0], "A", caps[1], "D", caps[2], "P", caps[3], "Q", caps[4], "S", caps[5],
                "N", "minecraft:nether_star", "I", "minecraft:netherite_ingot"));
        // 2. The vat at tier VI; in cooking mode POT (no vat) the same stage is a superheated Mixer recipe
        golden("apothecary_brewing/saturated_golden_blank", List.of(Cond.CREATE_COOKING, Cond.BOTTLE_CAPS, Cond.NEW_AGE),
                withBucketBack(vatBody(VAT_SATURATED_GOLDEN)));
        golden("mixing/bottle_caps/saturated_golden_blank", List.of(Cond.NO_CREATE_COOKING, Cond.BOTTLE_CAPS, Cond.NEW_AGE),
                superheated(processing("create:mixing", array(item(SOLDERED_GOLDEN_BLANK), item("minecraft:echo_shard"),
                        item("minecraft:echo_shard"), item("minecraft:echo_shard"), item("minecraft:echo_shard"),
                        item("minecraft:shulker_shell"), item(NS + ":elite_alloy"), item(NS + ":elite_alloy"),
                        fluid(fm("gilded_enamel"), 1000)), array(result(SATURATED_GOLDEN_BLANK)))));
        // 3. Sequenced assembly, three loops: enamel, a precision mechanism, 1 000 000 FE, Press
        golden("sequenced_assembly/bottle_caps/dormant_golden_cap", chain, assembly(SATURATED_GOLDEN_BLANK, BATTLE_TRANSITIONAL,
                DORMANT_GOLDEN_CAP, GOLDEN_CAP_LOOPS, List.of(Step.spout(fm("gilded_enamel"), GOLDEN_CAP_ENAMEL),
                        Step.deploy("create:precision_mechanism"), Step.energise(GOLDEN_CAP_FE), Step.press())));
        // 4. The awakening: Bulk Ending with Dragons Plus, a superheated Mixer without it
        golden("ending/bottle_caps/golden_cap", List.of(Cond.BOTTLE_CAPS, Cond.NEW_AGE, Cond.DRAGONS_PLUS_ENDING),
                processing("create_dragons_plus:ending", array(item(DORMANT_GOLDEN_CAP)), array(result(BOTTLE_CAPS + ":goldencap"))));
        golden("mixing/bottle_caps/golden_cap", List.of(Cond.BOTTLE_CAPS, Cond.NEW_AGE, Cond.NO_DRAGONS_PLUS_ENDING),
                superheated(processing("create:mixing", array(item(DORMANT_GOLDEN_CAP), item("minecraft:echo_shard"),
                        item("minecraft:shulker_shell"), item("minecraft:end_crystal")), array(result(BOTTLE_CAPS + ":goldencap")))));
        // Silver caps (final balance, flag bottleCapsSilver): a stamped blank, the vitamin of the stat, two leaves and two diamonds (the
        // crafting table took four iron ingots, two leaves and two diamonds), gilded enamel, then 75 000 FE in the Energiser or, without
        // New Age, a precision mechanism and an electron tube, and a Press. The crafting table recipes go (RecipeRemovals).
        for (String[] cap : SILVER_CAPS) {
            String[] parts = SILVER_CAP_PARTS.stream().filter(p -> p[0].equals(cap[0])).findFirst().orElseThrow();
            for (Cond age : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
                List<Step> steps = new ArrayList<>();
                steps.add(Step.deploy(cap[2]));
                steps.add(Step.deploy(parts[1]));
                steps.add(Step.deploy(parts[1]));
                steps.add(Step.deploy("minecraft:diamond"));
                steps.add(Step.deploy("minecraft:diamond"));
                steps.add(Step.spout(fm("gilded_enamel"), SILVER_CAP_ENAMEL));
                if (age == Cond.NEW_AGE) {
                    steps.add(Step.energise(SILVER_CAP_FE));
                } else {
                    steps.add(Step.deploy("create:precision_mechanism"));
                    steps.add(Step.deploy("create:electron_tube"));
                }
                steps.add(Step.press());
                put("sequenced_assembly/bottle_caps/silver_" + cap[0], List.of(Cond.BOTTLE_CAPS_SILVER, age),
                        assembly(fm("stamped_" + parts[2] + "_blank"), BATTLE_TRANSITIONAL, BOTTLE_CAPS + ":" + cap[1], steps));
            }
        }
        // Remint 3:1 in a Basin (the Stamp Press is 1 to 1): three silver caps of any stat and the vitamin of the stat wanted
        for (String[] cap : SILVER_CAPS) {
            String tagRef = NS + ":compat/silver_caps";
            put("compacting/bottle_caps/" + cap[0], List.of(Cond.BOTTLE_CAPS_REMINT), processing("create:compacting",
                    array(tag(tagRef), tag(tagRef), tag(tagRef), item(cap[2])),
                    array(result(BOTTLE_CAPS + ":" + cap[1]))));
        }
        // Slice & Dice: its Slicer cuts what the Saw cuts (1.0.2: one result only, its recipe type refuses a second one, so no crumb here)
        put("slicing/blank_ball_lid", List.of(Cond.SLICE_AND_DICE, Cond.RAW_APRICORN_CUTTING), slicing(
                array(tag("cobblemon:apricorns")), array(result(fm("blank_ball_lid"), 2))));
        put("slicing/blank_ball_lid_from_washed_apricorn", List.of(Cond.SLICE_AND_DICE), slicing(
                array(tag(NS + ":washed_apricorns")), array(result(fm("blank_ball_lid"), 2))));
        put("slicing/apricorn_ball_lid", List.of(Cond.SLICE_AND_DICE), slicing(
                array(item("cobblemon:stripped_apricorn_log")), array(result(fm("apricorn_ball_lid"), 4))));
        // Tera Shards: the gem makes 2 in the stonecutter of Mega Showdown; here a gem and 4 shards of any type make 6 of the gem's
        // type, so nothing appears from nowhere
        for (String type : TERA_TYPES) {
            put("compacting/tera/" + type + "_tera_shard", List.of(Cond.TERA_RECYCLING), processing("create:compacting",
                    array(tag(NS + ":compat/tera_shards"), tag(NS + ":compat/tera_shards"), tag(NS + ":compat/tera_shards"),
                            tag(NS + ":compat/tera_shards"), item("cobblemon:" + type + "_gem")),
                    array(result("mega_showdown:" + type + "_tera_shard", 6))));
        }
    }

    // Cobblemon Raid Dens (1.3.0, PLAN_130 2): what a raid needs, from a line. Raidite ore is already crushed by a recipe of Raid Dens.

    public static final String RAID_DENS = "cobblemonraiddens";
    public static final String CHARGED_RAIDITE = NS + ":charged_raidite";
    /** FE of one charged raidite; a Wishing Piece takes four, one of five to seven stars six. */
    public static final int RAIDITE_FE = 150_000;
    public static final int RAIDITE_ENAMEL = 250;
    /** Cheer, the two battle items it is made of, the potion; only level II potions, so glowstone too. */
    public static final List<String[]> CHEERS = List.of(
            new String[]{"cheer_attack", "cobblemon:x_attack", "cobblemon:x_special_attack", "minecraft:strong_strength"},
            new String[]{"cheer_defense", "cobblemon:x_defence", "cobblemon:x_special_defence", "minecraft:strong_turtle_master"},
            new String[]{"cheer_heal", "cobblemon:max_potion", "cobblemon:max_potion", "minecraft:strong_healing"});
    public static final int CHEER_POTION = 250;
    public static final int CHEER_FE = 50_000;
    public static final int CHEER_ENAMEL = 100;

    private void raidDens() {
        for (Cond age : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
            boolean na = age == Cond.NEW_AGE;
            List<Cond> conds = List.of(Cond.RAID_DENS, age);
            JsonObject charge;
            if (na) {
                charge = processing("create_new_age:energising", array(item(RAID_DENS + ":raidite")), array(result(CHARGED_RAIDITE)));
                charge.addProperty("energy_needed", RAIDITE_FE);
            } else {
                charge = superheated(processing("create:mixing", array(item(RAID_DENS + ":raidite"), item(TUBE),
                        fluid(fm("gilded_enamel"), RAIDITE_ENAMEL)), array(result(CHARGED_RAIDITE))));
            }
            put("raid_dens/charged_raidite", conds, charge);
            for (String[] cheer : CHEERS) {
                put("raid_dens/" + cheer[0], conds, assembly(CHARGED_RAIDITE, BATTLE_TRANSITIONAL, RAID_DENS + ":" + cheer[0],
                        List.of(Step.deploy(cheer[1]), Step.deploy(cheer[2]), Step.spout("potion:" + cheer[3], CHEER_POTION),
                                na ? Step.energise(CHEER_FE) : Step.spout(fm("gilded_enamel"), CHEER_ENAMEL), Step.press())));
            }
            // The grid of Raid Dens with charged raidite, a dearer gem and a precision mechanism under it
            JsonObject piece = mechanical(RAID_DENS + ":wishing_piece", new String[]{"SRS", "RDR", "SRS", " M "},
                    "S", "#minecraft:stone_crafting_materials", "R", CHARGED_RAIDITE,
                    "D", na ? OVERCHARGED_DIAMOND : "minecraft:diamond_block", "M", MECHANISM);
            J.withComponents(piece.getAsJsonObject("result"), wishTiers("THREE"));
            put("raid_dens/wishing_piece_3_7", conds, piece);
        }
        put("raid_dens/wishing_piece_5_7", List.of(Cond.RAID_DENS), superheated(processing("create:mixing",
                array(J.withComponents(RAID_DENS + ":wishing_piece", wishTiers("THREE")), item("minecraft:nether_star"),
                        item(fm("elite_alloy")), item(CHARGED_RAIDITE), item(CHARGED_RAIDITE)),
                array(J.withComponents(result(RAID_DENS + ":wishing_piece"), wishTiers("FIVE"))))));
    }

    /** The components of a Wishing Piece from {@code min} to seven stars. */
    private static JsonObject wishTiers(String min) {
        JsonObject o = new JsonObject();
        o.addProperty(RAID_DENS + ":max_tier", "TIER_SEVEN");
        o.addProperty(RAID_DENS + ":min_tier", "TIER_" + min);
        return o;
    }

    /** A recipe of Create: Slice & Dice's Slicer: any allowed tool (the knives and axes of its tag) cuts it. */
    private static JsonObject slicing(JsonArray ingredients, JsonArray results) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "sliceanddice:cutting");
        o.add("ingredients", ingredients);
        o.add("tool", tag("sliceanddice:allowed_tools"));
        o.add("results", results);
        return o;
    }

    private static JsonObject throatSpray() {
        return processing("create:mixing",
                array(item("cobblemon:potion"), item("cobblemon:petaya_berry"), fluid("#c:honey", 100)),
                array(result(cob("throat_spray"))));
    }

    private static JsonObject withBucketBack(JsonObject vat) {
        vat.getAsJsonArray("results").add(result("minecraft:bucket"));
        return vat;
    }

    private static JsonObject vatBody(VatRecipe r) {
        JsonObject o = new JsonObject();
        o.addProperty("type", VAT_TYPE);
        JsonArray in = new JsonArray();
        r.inputs().forEach(x -> in.add(ingredient(x)));
        o.add("ingredients", in);
        o.addProperty("water", r.water());
        o.addProperty("processing_time", r.ticks());
        o.addProperty("min_tier", r.minTier());
        if (r.seasoning() != null) {
            if (r.seasoning().equals(Seasoning.BAIT)) {
                o.addProperty("bait_seasoning", true);
            } else {
                JsonObject sea = new JsonObject();
                JsonArray names = new JsonArray();
                r.seasoning().processors().forEach(names::add);
                sea.add("processors", names);
                sea.addProperty("result", r.seasoning().copyBase() ? "copy_base" : "fixed");
                o.add("seasoning", sea);
            }
        }
        o.add("results", array(result(r.result(), r.count())));
        return o;
    }

    // Held items on Create's lines (0.5.0, DESIGN.md 18): only in held item mode CREATE, when HeldItemRecipes removes the
    // crafting table, smithing and brewing stand recipes of the 97 tagged items. Every recipe here has HELD_CREATE;
    // Mega Showdown's items and the four terrain seeds (only Mega Showdown makes them) also MEGA_SHOWDOWN.

    public static final String HELD_TRANSITIONAL = NS + ":unfinished_held_item";
    public static final String BATTLE_TRANSITIONAL = NS + ":unfinished_battle_item";
    public static final String POWER_CORE = NS + ":power_core";
    /** Gilded enamel on every battle item (tier 2), and the Energiser step with New Age. */
    public static final int BATTLE_ENAMEL = 100;
    public static final int BATTLE_FE = 30_000;
    public static final int ELECTIRIZER_FE = 10_000;

    /** Tier 0, type boosters (DESIGN.md 18.3): item, carrier the line starts from, type of the gem. */
    public static final List<String[]> TYPE_BOOSTERS = List.of(
            new String[]{"black_belt", "minecraft:dried_kelp_block", "fighting"},
            new String[]{"charcoal_stick", "minecraft:charcoal", "fire"},
            new String[]{"dragon_fang", "cobblemon:razor_fang", "dragon"},
            new String[]{"hard_stone", "minecraft:stone", "rock"},
            new String[]{"magnet", "#c:plates/iron", "electric"},
            new String[]{"miracle_seed", "#c:seeds", "grass"},
            new String[]{"mystic_water", "#c:strings", "water"},
            new String[]{"never_melt_ice", "minecraft:packed_ice", "ice"},
            new String[]{"poison_barb", "#c:nuggets/iron", "poison"},
            new String[]{"sharp_beak", "#c:bones", "flying"},
            new String[]{"silk_scarf", "minecraft:white_wool", "normal"},
            new String[]{"silver_powder", "minecraft:paper", "bug"},
            new String[]{"soft_sand", "minecraft:sand", "ground"},
            new String[]{"spell_tag", "minecraft:paper", "ghost"},
            new String[]{"twisted_spoon", "#c:ingots/iron", "psychic"});
    /** Tier 0, EV items: item and the colour of its mint (two leaves on a power core). */
    public static final List<String[]> POWER_ITEMS = List.of(
            new String[]{"power_anklet", "green"}, new String[]{"power_band", "pink"}, new String[]{"power_belt", "blue"},
            new String[]{"power_bracer", "red"}, new String[]{"power_lens", "cyan"}, new String[]{"power_weight", "white"});
    /** Weather rocks: rock, its treated blank, the stones or gems the Deployer puts on it (any one). */
    public static final List<String[]> WEATHER_ROCKS = List.of(
            new String[]{"damp_rock", "damp_weather_rock_blank", "cobblemon:water_stone|cobblemon:water_gem"},
            new String[]{"heat_rock", "heated_weather_rock_blank", "cobblemon:fire_stone|cobblemon:fire_gem"},
            new String[]{"icy_rock", "frozen_weather_rock_blank", "cobblemon:ice_stone|cobblemon:ice_gem"},
            new String[]{"smooth_rock", "polished_weather_rock_blank",
                    "cobblemon:soft_sand|cobblemon:rock_gem|cobblemon:ground_gem"});
    /** Terrain seeds (only with Mega Showdown, which alone makes them): seed and type of its gem. */
    public static final List<String[]> TERRAIN_SEEDS = List.of(
            new String[]{"electric_seed", "electric"}, new String[]{"grassy_seed", "grass"},
            new String[]{"misty_seed", "fairy"}, new String[]{"psychic_seed", "psychic"});

    private void heldItems() {
        String ironSheet = "#c:plates/iron", copperSheet = "#c:plates/copper", goldSheet = "#c:plates/gold";
        String wool = "#minecraft:wool", strings = "#c:strings", amethyst = "#c:gems/amethyst", diamond = "#c:gems/diamond";
        String leather = "#c:leathers", redstone = "#c:dusts/redstone", pearl = "minecraft:ender_pearl";
        Step press = Step.press();

        // Tier 0, type boosters: carrier -> the type's gem -> Press
        for (String[] b : TYPE_BOOSTERS) {
            held(cob(b[0]), b[1], Step.deploy(cob(b[2] + "_gem")), press);
        }

        // Tier 0, weather rocks: Hard Stone + 2 dripstone blocks in a Compactor -> one of four treatments -> the Deployer
        // puts the stone or gem of the rock on it.
        List<Cond> h = List.of(Cond.HELD_CREATE);
        String blank = fm("weather_rock_blank");
        put("compacting/weather_rock_blank", h, processing("create:compacting",
                array(item("cobblemon:hard_stone"), item("minecraft:dripstone_block"), item("minecraft:dripstone_block")),
                array(result(blank))));
        put("splashing/damp_weather_rock_blank", h, processing("create:splashing", array(item(blank)),
                array(result(fm("damp_weather_rock_blank")))));
        put("campfire_cooking/heated_weather_rock_blank", h, cooking("minecraft:campfire_cooking", item(blank),
                fm("heated_weather_rock_blank"), LID_FIRING_TIME));
        put("deploying/frozen_weather_rock_blank", h, deploying(blank, "minecraft:blue_ice", fm("frozen_weather_rock_blank")));
        put("freezing/frozen_weather_rock_blank", List.of(Cond.HELD_CREATE, Cond.DRAGONS_PLUS), processing(
                "create_dragons_plus:freezing", array(item(blank)), array(result(fm("frozen_weather_rock_blank")))));
        put("sandpaper_polishing/polished_weather_rock_blank", h, processing("create:sandpaper_polishing",
                array(item(blank)), array(result(fm("polished_weather_rock_blank")))));
        for (String[] r : WEATHER_ROCKS) {
            put("deploying/held_item/" + r[0], h, deploying(fm(r[1]), r[2], cob(r[0])));
        }

        // Tier 0, EV items: an iron sheet with two concrete and a diamond makes the power core; two leaves of the mint
        // and a diamond make each item (two diamonds, two mints, two concrete in all; Cobblemon's table: 2, 2, 4).
        held(POWER_CORE, ironSheet, Step.deploy("#c:concretes"), Step.deploy("#c:concretes"), Step.deploy(diamond), press);
        for (String[] p : POWER_ITEMS) {
            String mint = cob(p[1] + "_mint_leaf");
            held(cob(p[0]), POWER_CORE, Step.deploy(mint), Step.deploy(mint), Step.deploy(diamond), press);
        }

        // Tier 0, evolution and everyday items
        held(cob("link_cable"), copperSheet, Step.deploy("#c:gems/quartz"), Step.deploy(pearl), press);
        heldNewAge(cob("electirizer"), HELD_TRANSITIONAL, ironSheet, ELECTIRIZER_FE,
                Step.deploy(goldSheet), Step.deploy("minecraft:redstone_block"));
        held(cob("magmarizer"), ironSheet, Step.deploy(copperSheet), Step.deploy("minecraft:magma_block"), press);
        held(cob("protector"), "minecraft:bricks", Step.deploy("minecraft:armadillo_scute"),
                Step.deploy("minecraft:armadillo_scute"), Step.deploy(copperSheet), press);
        held(cob("reaper_cloth"), "minecraft:phantom_membrane", Step.deploy("minecraft:ghast_tear"), Step.deploy(wool),
                Step.deploy("minecraft:phantom_membrane"), press);
        held(cob("upgrade"), "cobblemon:blank_tm", Step.deploy("minecraft:redstone_lamp"), Step.deploy(copperSheet), press);
        held(cob("metal_coat"), ironSheet, Step.deploy("cobblemon:steel_gem"), Step.deploy("minecraft:honeycomb"), press);
        held(cob("kings_rock"), "minecraft:chiseled_sandstone", Step.deploy("#c:raw_materials/gold"),
                Step.deploy("#c:raw_materials/gold"), press);
        held(cob("metal_alloy"), ironSheet, Step.deploy("cobblemon:thunder_stone"), press);
        String nuts = "cobblemon:galarica_nuts";
        held(cob("galarica_cuff"), "minecraft:stick", Step.deploy(nuts), Step.deploy(nuts), Step.deploy(nuts),
                Step.deploy(nuts), press);
        JsonArray eight = new JsonArray();
        for (int i = 0; i < 8; i++) {
            eight.add(item(nuts));
        }
        put("compacting/held_item/galarica_wreath", h, processing("create:compacting", eight,
                array(result(cob("galarica_wreath")))));
        held(cob("sachet"), "minecraft:rabbit_hide", Step.deploy("minecraft:pink_petals"), Step.deploy(amethyst), press);
        held(cob("exp_share"), "minecraft:iron_helmet", Step.deploy(amethyst), Step.deploy("#c:gems/lapis"),
                Step.deploy(goldSheet), press);
        held(cob("soothe_bell"), ironSheet, Step.deploy(wool), Step.deploy("#c:nuggets/iron"), press);
        held(cob("light_clay"), "minecraft:clay", Step.deploy("minecraft:glow_ink_sac"), Step.deploy("minecraft:glow_ink_sac"),
                Step.deploy(pearl), press);
        held(cob("terrain_extender"), "minecraft:iron_trapdoor", Step.deploy(strings), Step.deploy("#c:fertilizers"),
                Step.deploy("minecraft:rabbit_hide"), Step.deploy("#c:buckets/empty"), press);

        // Tier 0, the other battle items: short lines of their crafting table ingredients
        held(cob("ability_shield"), "#c:tools/shield", Step.deploy(diamond), Step.deploy(diamond), Step.deploy(amethyst), press);
        held(cob("air_balloon"), "minecraft:phantom_membrane", Step.deploy(strings), Step.deploy("minecraft:red_wool"), press);
        held(cob("binding_band"), "#c:slime_balls", Step.deploy(strings), Step.deploy(strings), press);
        held(cob("blunder_policy"), "minecraft:paper", Step.deploy("minecraft:rabbit_foot"), Step.deploy("minecraft:ink_sac"),
                Step.deploy("#c:dusts/glowstone"), press);
        held(cob("cell_battery"), copperSheet, Step.deploy(redstone + "|cobblemon:electric_gem"), Step.deploy(ironSheet), press);
        held(cob("cleanse_tag"), "minecraft:paper", Step.deploy("minecraft:bone_meal"),
                Step.deploy("minecraft:fermented_spider_eye"), press);
        held(cob("clear_amulet"), amethyst, Step.deploy(goldSheet), Step.deploy(diamond), Step.deploy(strings), press);
        held(cob("covert_cloak"), "minecraft:gray_wool", Step.deploy("minecraft:phantom_membrane"), Step.deploy("minecraft:golden_carrot"), press);
        held(cob("destiny_knot"), strings, Step.deploy("minecraft:ghast_tear"), Step.deploy("minecraft:red_wool"), press);
        held(cob("eject_pack"), "cobblemon:eject_button", Step.deploy(leather), Step.deploy(redstone), press);
        held(cob("flame_orb"), "minecraft:tinted_glass", Step.deploy("cobblemon:fire_stone|cobblemon:fire_gem"),
                Step.deploy("minecraft:blaze_powder"), Step.deploy(pearl), press);
        held(cob("toxic_orb"), "minecraft:tinted_glass", Step.deploy("cobblemon:black_sludge"),
                Step.deploy("minecraft:fermented_spider_eye"), Step.deploy(pearl), press);
        held(cob("focus_band"), leather, Step.deploy(RED_DYE), Step.deploy("minecraft:blaze_powder"), Step.deploy(copperSheet), press);
        held(cob("muscle_band"), leather, Step.deploy(goldSheet), Step.deploy(redstone), press);
        put("mixing/held_item/luminous_moss", h, processing("create:mixing",
                array(item("minecraft:moss_block"), item("minecraft:glow_berries")), array(result(cob("luminous_moss")))));
        held(cob("protective_pads"), "minecraft:rabbit_hide", Step.deploy(wool), Step.deploy(ironSheet), press);
        held(cob("punching_glove"), "minecraft:rabbit_hide", Step.deploy(goldSheet), Step.deploy("minecraft:red_wool"), press);
        put("deploying/held_item/red_card", h, deploying("minecraft:paper", "#c:dyes/red", cob("red_card")));
        // 0.9.0 (PLAN_090 4.2): with Dragons Plus the paper is also dyed red in bulk by a fan behind liquid red dye ("Bulk Coloring")
        JsonObject coloring = new JsonObject();
        coloring.addProperty("type", "create_dragons_plus:coloring");
        coloring.addProperty("color", "minecraft:red");
        coloring.addProperty("dye_fluid_amount", 32);
        coloring.add("ingredients", array(item("minecraft:paper")));
        coloring.add("results", array(result(cob("red_card"))));
        put("coloring/held_item/red_card", List.of(Cond.HELD_CREATE, Cond.DRAGONS_PLUS_COLORING), coloring);
        put("deploying/held_item/ring_target", h, deploying("minecraft:target", "#minecraft:wooden_slabs", cob("ring_target")));
        held(cob("room_service"), "minecraft:minecart", Step.deploy(wool), Step.deploy(ironSheet), press);
        held(cob("safety_goggles"), "minecraft:turtle_scute", Step.deploy(amethyst), Step.deploy("minecraft:turtle_scute"), press);
        held(cob("scope_lens"), goldSheet, Step.deploy(amethyst), Step.deploy(ironSheet), press);
        held(cob("wide_lens"), ironSheet, Step.deploy(amethyst), Step.deploy(copperSheet), press);
        held(cob("zoom_lens"), copperSheet, Step.deploy(amethyst), Step.deploy(goldSheet), press);
        held(cob("shell_bell"), "minecraft:nautilus_shell", Step.deploy("#c:gems/prismarine"), Step.deploy(ironSheet), press);
        held(cob("metronome"), "minecraft:note_block", Step.deploy(ironSheet), Step.deploy("#c:nuggets/iron"), press);
        held(cob("utility_umbrella"), "minecraft:flint", Step.deploy(wool), Step.deploy(ironSheet), press);
        // 1.0.0 (PLAN_100 A.3): the Throat Spray lives on the Mixer in cooking mode CREATE whatever the mode of held items (the vat's recipe of 0.7.1
        // is gone: one recipe, one JEI page). In cooking mode POT the stand still brews it, unless held item mode CREATE has taken the stand's
        // recipe away: that one combination keeps the Mixer recipe of 0.9.0 under its old id.
        put("mixing/throat_spray", Cond.CREATE_COOKING, throatSpray());
        put("mixing/held_item/throat_spray", List.of(Cond.HELD_CREATE, Cond.NO_CREATE_COOKING), throatSpray());
        for (String[] s : TERRAIN_SEEDS) {
            put("sequenced_assembly/held_item/" + s[0], List.of(Cond.HELD_CREATE, Cond.MEGA_SHOWDOWN),
                    assembly(cob(s[1] + "_gem"), HELD_TRANSITIONAL, cob(s[0]),
                            List.of(Step.deploy("#minecraft:chicken_food"), Step.deploy("cobblemon:terrain_extender"), press)));
        }

        // Tier 2, battle items: start -> Precision Mechanism -> the item's own parts -> gilded enamel -> Energiser
        // (with New Age) -> Press
        battle(cob("choice_band"), "cobblemon:muscle_band", "#c:gems/quartz", "#c:gems/lapis");
        battle(cob("choice_scarf"), "cobblemon:silk_scarf", diamond, "minecraft:light_blue_wool");
        battle(cob("choice_specs"), "cobblemon:wise_glasses", "#c:rods/blaze", goldSheet);
        battle(cob("life_orb"), "minecraft:tinted_glass", "minecraft:ghast_tear", "minecraft:ghast_tear", "minecraft:golden_apple");
        battleRed(cob("assault_vest"), "minecraft:leather_chestplate", true, "cobblemon:protector", "cobblemon:protector",
                "minecraft:armadillo_scute");
        battle(cob("eviolite"), "cobblemon:everstone", amethyst, amethyst);
        battleRed(cob("focus_sash"), leather, false, "minecraft:ghast_tear", "minecraft:blaze_powder");
        battle(cob("weakness_policy"), "minecraft:paper", "minecraft:fermented_spider_eye", "minecraft:glow_ink_sac",
                "#c:gunpowders");
        battle("mega_showdown:booster_energy", "minecraft:echo_shard", copperSheet, ironSheet);
        battle(cob("expert_belt"), "cobblemon:black_belt", "minecraft:blaze_powder", "minecraft:blaze_powder");
        battle(cob("rocky_helmet"), "minecraft:golden_helmet", "cobblemon:hard_stone", "minecraft:turtle_scute");
        battle(cob("heavy_duty_boots"), "minecraft:leather_boots", "minecraft:obsidian", ironSheet);
        battle(cob("loaded_dice"), "cobblemon:iron_ball", "minecraft:rabbit_foot", "minecraft:obsidian");

        // Tier 3, one-off legendary items (Mega Showdown): its own crafting grid unchanged, plus a row of Create parts
        String[] orbGrid = {"GTD", "TPT", "GTD", "QMQ"};
        legendary("adamant_orb", orbGrid, "G", "cobblemon:steel_gem", "D", "cobblemon:dragon_gem", "T", "minecraft:tinted_glass",
                "P", pearl, "Q", "create:polished_rose_quartz", "M", "create:precision_mechanism");
        legendary("griseous_orb", orbGrid, "G", "cobblemon:ghost_gem", "D", "cobblemon:dragon_gem", "T", "minecraft:tinted_glass",
                "P", pearl, "Q", "create:polished_rose_quartz", "M", "create:precision_mechanism");
        legendary("lustrous_orb", orbGrid, "G", "cobblemon:water_gem", "D", "cobblemon:dragon_gem", "T", "minecraft:tinted_glass",
                "P", pearl, "Q", "create:polished_rose_quartz", "M", "create:precision_mechanism");
        legendary("soul_dew", orbGrid, "G", "cobblemon:psychic_gem", "D", "cobblemon:dragon_gem", "T", "minecraft:tinted_glass",
                "P", pearl, "Q", "create:polished_rose_quartz", "M", "create:precision_mechanism");
        String[] driveGrid = {"IGI", "RNR", "IRI", " M "};
        for (String[] d : List.of(new String[]{"burn_drive", "fire"}, new String[]{"chill_drive", "ice"},
                new String[]{"douse_drive", "water"}, new String[]{"shock_drive", "electric"})) {
            legendary(d[0], driveGrid, "I", "minecraft:iron_ingot", "G", cob(d[1] + "_gem"), "R", "minecraft:redstone",
                    "N", "minecraft:netherite_scrap", "M", "create:precision_mechanism");
        }
        legendary("adrenaline_orb", new String[]{" S ", "DED", " D ", " T "}, "S", "minecraft:string", "D", "minecraft:cyan_dye",
                "E", "minecraft:ender_eye", "T", "create:electron_tube");
        // 0.6.0: two diamonds in place of the side green apricorns, overcharged with New Age; the mechanism always
        for (Cond na : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
            put("mechanical_crafting/held_item/zygarde_cube", List.of(Cond.HELD_CREATE, Cond.MEGA_SHOWDOWN, na),
                    mechanical("mega_showdown:zygarde_cube", new String[]{"BGB", "DND", "BGB", " M "},
                            "B", "cobblemon:black_apricorn", "G", "cobblemon:green_apricorn",
                            "D", na == Cond.NEW_AGE ? "create_new_age:overcharged_diamond" : "minecraft:diamond",
                            "N", "minecraft:netherite_ingot", "M", "create:precision_mechanism"));
        }
    }

    /** A tier 0 line on {@code unfinished_held_item}; a Mega Showdown result also needs Mega Showdown. */
    private void held(String result, String start, Step... steps) {
        put("sequenced_assembly/held_item/" + path(result), heldConds(result),
                assembly(start, HELD_TRANSITIONAL, result, List.of(steps)));
    }

    /** A line with an Energiser step before its final Press, in a New Age pair (without New Age: no Energiser). */
    private void heldNewAge(String result, String transitional, String start, int fe, Step... steps) {
        List<Step> with = new ArrayList<>(List.of(steps));
        List<Step> without = new ArrayList<>(List.of(steps));
        with.add(Step.energise(fe));
        with.add(Step.press());
        without.add(Step.press());
        for (Cond na : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
            List<Cond> conds = new ArrayList<>(heldConds(result));
            conds.add(na);
            put("sequenced_assembly/held_item/" + path(result), conds,
                    assembly(start, transitional, result, na == Cond.NEW_AGE ? with : without));
        }
    }

    /** Red dye on the leather of the red items (0.9.0, PLAN_090 4.2): what Dragons Plus' liquid red dye also makes in bulk. */
    public static final String RED_DYE = "#c:dyes/red";

    /**
     * A tier 2 battle item of red leather (0.9.0): the red dye goes on first. For the Focus Sash it follows the Precision Mechanism
     * instead ({@code dyeFirst} false): the Focus Band also starts from leather with the dye, and two assemblies with the same start
     * and first step would hide each other (see {@link Step#collisionKey}).
     */
    private void battleRed(String result, String start, boolean dyeFirst, String... parts) {
        List<Step> steps = new ArrayList<>();
        if (dyeFirst) {
            steps.add(Step.deploy(RED_DYE));
        }
        steps.add(Step.deploy("create:precision_mechanism"));
        if (!dyeFirst) {
            steps.add(Step.deploy(RED_DYE));
        }
        for (String part : parts) {
            steps.add(Step.deploy(part));
        }
        steps.add(Step.spout(fm("gilded_enamel"), BATTLE_ENAMEL));
        heldNewAge(result, BATTLE_TRANSITIONAL, start, BATTLE_FE, steps.toArray(Step[]::new));
    }

    /** A tier 2 battle item on {@code unfinished_battle_item}. */
    private void battle(String result, String start, String... parts) {
        List<Step> steps = new ArrayList<>();
        steps.add(Step.deploy("create:precision_mechanism"));
        for (String part : parts) {
            steps.add(Step.deploy(part));
        }
        steps.add(Step.spout(fm("gilded_enamel"), BATTLE_ENAMEL));
        heldNewAge(result, BATTLE_TRANSITIONAL, start, BATTLE_FE, steps.toArray(Step[]::new));
    }

    /** A tier 3 Mega Showdown item on Mechanical Crafters. */
    private void legendary(String name, String[] pattern, String... keys) {
        put("mechanical_crafting/held_item/" + name, List.of(Cond.HELD_CREATE, Cond.MEGA_SHOWDOWN),
                mechanical("mega_showdown:" + name, pattern, keys));
    }

    // Mega items on Create's machines (0.5.0 part 2, PLAN_0_5_0_MEGA.md, rebalanced in 0.5.0): the 110 mega stones,
    // accessories and zamega items of the tag factoriomon:create_mode/mega_items. Every recipe has HELD_CREATE and
    // MEGA_SHOWDOWN (zamega's also ZAMEGA). The 82 common stones are Mechanical Crafter grids of three tiers; the 10
    // legendary stones are assemblies; the 18 accessories are an energised core (assembly) and a Mechanical Crafter grid.
    // Stones and the core come in a New Age pair: with New Age a wire, magnetite or an Energiser charge, without it Create's
    // electron tube or the gilded enamel (both need quartz, so the Nether, as the charge does), a precision mechanism too.

    public static final String MEGA_STONE_TRANSITIONAL = NS + ":unfinished_mega_stone";
    public static final String MEGA_ACCESSORY_TRANSITIONAL = NS + ":unfinished_mega_accessory";
    /** Energiser charges (FE) of the mega lines; provisional until measured (PLAN_0_5_0_MEGA.md 5). */
    public static final int MEGA_STONE_FE = 50_000;
    public static final int MEGA_LEGEND_FE = 100_000;
    public static final int MEGA_ACCESSORY_FE = 60_000;
    public static final int ZYGARDITE_FE = 100_000;
    public static final int OMNI_FE = 125_000;
    /** Gilded enamel (mB) in place of the Energiser without New Age. */
    public static final int MEGA_ENAMEL = 200;
    public static final int MEGA_ENAMEL_HIGH = 300;

    private static final String GOLD_WIRE = "create_new_age:overcharged_golden_wire";
    private static final String DIAMOND_WIRE = "create_new_age:overcharged_diamond_wire";
    private static final String MAGNETITE = "create_new_age:fluxuated_magnetite";
    private static final String COPPER_CIRCUIT = "create_new_age:copper_circuit";
    private static final String TUBE = "create:electron_tube";
    private static final String MECHANISM = "create:precision_mechanism";
    private static final String STONE_RAW = "mega_showdown:mega_stone";

    private static final String GOLD_SHEET = "#c:plates/gold";
    private static final String BRASS_SHEET = "#c:plates/brass";
    private static final String OVERCHARGED_DIAMOND = "create_new_age:overcharged_diamond";
    private static final String KEYSTONE = "mega_showdown:keystone";
    /** The energised base of the 18 accessories (0.5.0 rebalance): an assembly, then each accessory on the Mechanical Crafter. */
    public static final String MEGA_CORE = NS + ":energized_mega_core";

    private void megaItems() {
        // The 81 classic and Z-A stones and Tatsugirinite (0.5.0 rebalance): Mechanical Crafter grids of three tiers
        // (MegaItemIds.tier). The New Age pair differs in the charge cells: the overcharged gold wire (and the overcharged
        // diamond of tier III) with New Age, the electron tube (and a precision mechanism) without it.
        for (MegaItemIds.Stone s : MegaItemIds.CLASSIC) {
            megaStone(s.full(), MegaItemIds.tier(s.id()), s);
        }
        MegaItemIds.Stone tatsu = MegaItemIds.TATSUGIRINITE_STONE;
        megaStone(MegaItemIds.ZAMEGA + ":" + tatsu.id(), 2, tatsu);

        // The 5 legendary stones stay assemblies: the rare enhancer, diamond wire and magnetite, a charge twice as big
        for (MegaItemIds.Stone s : MegaItemIds.LEGENDARY) {
            mega(s.full(), MEGA_STONE_TRANSITIONAL, s.carrier(),
                    steps(Step.deploy(s.gem1()), Step.deploy(s.gem2()), Step.deploy(STONE_RAW), Step.deploy(s.enhancer())),
                    steps(Step.deploy(DIAMOND_WIRE), Step.deploy(MAGNETITE), Step.energise(MEGA_LEGEND_FE), Step.press()),
                    steps(Step.deploy(MECHANISM), Step.deploy("minecraft:lodestone"),
                            Step.spout(fm("gilded_enamel"), MEGA_ENAMEL_HIGH), Step.press()));
        }
        // zamega: four legendary stones with a start item and netherite, and Zygardite
        for (String[] z : MegaItemIds.ZAMEGA_STONES) {
            mega(MegaItemIds.ZAMEGA + ":" + z[0], MEGA_STONE_TRANSITIONAL, z[1],
                    steps(Step.deploy("minecraft:netherite_ingot"), Step.deploy(STONE_RAW), Step.deploy("minecraft:diamond")),
                    steps(Step.deploy(DIAMOND_WIRE), Step.deploy(MAGNETITE), Step.energise(MEGA_LEGEND_FE), Step.press()),
                    steps(Step.deploy(MECHANISM), Step.deploy("minecraft:lodestone"),
                            Step.spout(fm("gilded_enamel"), MEGA_ENAMEL_HIGH), Step.press()));
        }
        // Zygardite: two charges, one after the raw stone and one at the end
        mega(MegaItemIds.ZAMEGA + ":" + MegaItemIds.ZYGARDITE, MEGA_STONE_TRANSITIONAL, J.EMPTY_ZYGARDE_CUBE,
                steps(Step.deploy("minecraft:netherite_ingot"), Step.deploy(STONE_RAW)),
                steps(Step.energise(ZYGARDITE_FE), Step.deploy("minecraft:diamond"), Step.deploy(DIAMOND_WIRE),
                        Step.deploy(MAGNETITE), Step.deploy(COPPER_CIRCUIT), Step.energise(ZYGARDITE_FE), Step.press()),
                steps(Step.deploy("minecraft:diamond"), Step.deploy(MECHANISM), Step.deploy("minecraft:lodestone"),
                        Step.spout(fm("gilded_enamel"), MEGA_ENAMEL_HIGH), Step.press()));

        // Accessories, stage 1: the energised mega core, an assembly on the shared transitional item of the accessories
        String diamond = "minecraft:diamond";
        mega(MEGA_CORE, MEGA_ACCESSORY_TRANSITIONAL, MECHANISM,
                steps(Step.deploy(KEYSTONE), Step.deploy(diamond)),
                steps(Step.deploy(COPPER_CIRCUIT), Step.deploy(GOLD_WIRE), Step.energise(MEGA_ACCESSORY_FE), Step.press()),
                steps(Step.deploy(TUBE), Step.spout(fm("gilded_enamel"), MEGA_ENAMEL), Step.press()));

        // Accessories, stage 2: the core in the middle of a 5x5 rhombus, the accessory's own parts (Mega Showdown's recipe
        // without the Keystone, which is in the core) around it, golden sheets at the tips. No New Age pair: the core has it.
        String ironSheet = "#c:plates/iron", ironIngot = "#c:ingots/iron", goldIngot = "#c:ingots/gold";
        String chain = "minecraft:chain";
        for (String colour : List.of("white", "black", "blue", "green", "pink", "red", "yellow")) {
            String apricorn = "cobblemon:" + colour + "_apricorn";
            accessory("mega_showdown:" + (colour.equals("white") ? "mega_bracelet" : "mega_bracelet_" + colour),
                    ironSheet, apricorn, apricorn, diamond);
        }
        accessory("mega_showdown:mega_ring", ironIngot, "cobblemon:black_apricorn", "cobblemon:black_apricorn",
                "cobblemon:black_apricorn", diamond);
        accessory("mega_showdown:archie_anchor", chain, goldIngot, goldIngot, diamond);
        accessory("mega_showdown:brendan_mega_cuff", goldIngot, "cobblemon:red_apricorn", "cobblemon:red_apricorn", diamond,
                "minecraft:netherite_ingot");
        accessory("mega_showdown:diantha_mega_charm", goldIngot, "#c:strings", "#c:nuggets/gold", "#c:nuggets/gold");
        accessory("mega_showdown:korrina_glove", ironIngot, "cobblemon:red_apricorn", "cobblemon:red_apricorn",
                "cobblemon:red_apricorn", diamond);
        accessory("mega_showdown:lisia_mega_tiara", "#c:gems/lapis", ironIngot, ironIngot, ironIngot, "#c:gems/lapis");
        accessory("mega_showdown:lysandre_ring", ironIngot, diamond, ironIngot, ironIngot);
        accessory("mega_showdown:maxie_glasses", ironIngot, "cobblemon:wise_glasses", diamond, diamond);
        accessory("mega_showdown:may_bracelet", "minecraft:nautilus_shell", "cobblemon:pink_apricorn", "cobblemon:yellow_apricorn",
                "cobblemon:yellow_apricorn");
        accessory("mega_showdown:zinnia_mega_anklet", chain, "cobblemon:sky_tumblestone", "cobblemon:sky_tumblestone");

        // The Omni Ring: two cores, a mega bracelet, a Z-Ring, the Dynamax Band, the Tera Orb and the rest of the line of 0.5.0
        put("mechanical_crafting/mega/omni_ring", List.of(Cond.HELD_CREATE, Cond.MEGA_SHOWDOWN), mechanical("mega_showdown:omni_ring",
                new String[]{" GSG ", "GLKRG", "DZBTD", "GPKNG", " GYG "},
                "G", GOLD_SHEET, "S", "mega_showdown:wishing_star", "L", "mega_showdown:sparkling_stone_light", "K", MEGA_CORE,
                "R", "mega_showdown:sparkling_stone_dark", "D", diamond, "Z", "#mega_showdown:z_ring",
                "B", "#mega_showdown:mega_bracelet", "T", "mega_showdown:tera_orb", "P", MECHANISM,
                "N", "minecraft:netherite_ingot", "Y", "mega_showdown:dynamax_band"));

        gimmickItems();
    }

    // 0.6.2: the gimmick items of Mega Showdown that had only a crafting table recipe (Z-Rings, Z-Crystals, the Tera Orb, the
    // Dynamax Band), as Mechanical Crafter grids of the tier of a small mega stone, each in a New Age pair: the overcharged
    // gold wire (or diamond) with New Age, Create's electron tube (or a precision mechanism) without it.

    private static final String IRON_SHEET = "#c:plates/iron";

    private void gimmickItems() {
        // Z-Rings: iron sheets around the sparkling stone, two apricorns, a precision mechanism and the charge (a wire or a tube);
        // a named ring has one more part in the corner, so that no two grids are equal
        for (MegaItemIds.ZRing r : MegaItemIds.Z_RINGS) {
            for (Cond na : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
                put("mechanical_crafting/mega/" + path(r.full()), megaConditions(r.full(), na),
                        mechanical(r.full(), new String[]{"ISI", "AMB", "IWX"},
                                "I", IRON_SHEET, "S", r.stone(), "A", r.apricorn1(), "B", r.apricorn2(), "M", MECHANISM,
                                "W", na == Cond.NEW_AGE ? GOLD_WIRE : TUBE, "X", r.extra() == null ? IRON_SHEET : r.extra()));
            }
        }
        // Z-Crystals: Mega Showdown's own cross (the corners were free) plus two gold sheets, a diamond and the charge
        for (MegaItemIds.ZCrystal c : MegaItemIds.Z_CRYSTALS) {
            for (Cond na : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
                String[] p = c.pattern();
                String[] grid = {"G" + p[0].charAt(1) + "D", p[1], "W" + p[2].charAt(1) + "G"};
                put("mechanical_crafting/mega/" + path(c.full()), megaConditions(c.full(), na),
                        mechanical(c.full(), grid, concat(c.keys(), "G", GOLD_SHEET, "D", "minecraft:diamond",
                                "W", na == Cond.NEW_AGE ? GOLD_WIRE : TUBE)));
            }
        }
        // Tera Orb: Mega Showdown's grid, the diamond in the middle top is the charge (overcharged diamond or a mechanism)
        for (Cond na : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
            put("mechanical_crafting/mega/tera_orb", megaConditions(MegaItemIds.TERA_ORB, na),
                    mechanical(MegaItemIds.TERA_ORB, new String[]{"BEB", "BGB", "BDB"},
                            "B", "mega_showdown:stellar_tera_shard", "E", na == Cond.NEW_AGE ? OVERCHARGED_DIAMOND : MECHANISM,
                            "G", "minecraft:calibrated_sculk_sensor", "D", "cobblemon:upgrade"));
        }
        // Dynamax Band: Mega Showdown's grid with iron sheets, and a row below it with the charge
        for (Cond na : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
            put("mechanical_crafting/mega/dynamax_band", megaConditions(MegaItemIds.DYNAMAX_BAND, na),
                    mechanical(MegaItemIds.DYNAMAX_BAND, new String[]{"PPP", "IWI", "BBB", " X "},
                            "P", "cobblemon:pink_apricorn", "I", IRON_SHEET, "W", "mega_showdown:wishing_star",
                            "B", "cobblemon:blue_apricorn", "X", na == Cond.NEW_AGE ? GOLD_WIRE : TUBE));
        }
    }

    // Form items of Mega Showdown (1.3.0): the line for the 47 it has no recipe for (condition FORM_LINE, any held item mode),
    // and mode CREATE's recipes for those it makes at the crafting table.

    public static final int PLATE_FE = 100_000;
    public static final int MEMORY_FE = 50_000;
    public static final int FORM_FE = 100_000;
    public static final int ORIGIN_FE = 150_000;
    public static final int PLATE_ENAMEL = 250;
    /** Patina Solution that rusts a sword or a shield, mB. */
    public static final int RUST = 1000;
    private static final String SCRAP = "minecraft:netherite_scrap";

    private void formItems() {
        String elite = fm("elite_alloy");
        for (Cond age : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
            boolean na = age == Cond.NEW_AGE;
            String diamond = na ? OVERCHARGED_DIAMOND : "minecraft:diamond_block";
            for (String[] p : FormItemIds.PLATES) {
                form(p[0] + "_plate", age, fm("stamped_sturdy_blank"), PLATE_FE, Step.deploy(gemBlock(p[1])), Step.deploy(cob(p[2])),
                        Step.deploy(SCRAP), Step.spout(fm("gilded_enamel"), PLATE_ENAMEL));
                form(p[1] + "_memory", age, na ? COPPER_CIRCUIT : TUBE, MEMORY_FE, Step.deploy(cob(p[1] + "_gem")),
                        Step.deploy(MECHANISM), Step.deploy(na ? GOLD_WIRE : GOLD_SHEET));
            }
            // All 17 plates around the middle, elite alloy in the corners
            List<String> keys = new ArrayList<>(List.of("E", elite, "D", diamond));
            for (int i = 0; i < FormItemIds.PLATES.size(); i++) {
                keys.add(String.valueOf((char) ('a' + i)));
                keys.add("mega_showdown:" + FormItemIds.PLATES.get(i)[0] + "_plate");
            }
            put("forms/legend_plate", List.of(Cond.FORM_LINE, age), mechanical("mega_showdown:legend_plate",
                    new String[]{"EabcE", "dDeDf", "ghijk", "lDmDn", "EopqE"}, keys.toArray(String[]::new)));
            for (String[] c : List.of(new String[]{"adamant_crystal", "adamant_orb"}, new String[]{"lustrous_globe", "lustrous_orb"},
                    new String[]{"griseous_core", "griseous_orb"})) {
                form(c[0], age, "mega_showdown:" + c[1], ORIGIN_FE, Step.deploy(elite), Step.deploy(diamond));
            }
            form("red_orb", age, "minecraft:magma_block", ORIGIN_FE, Step.deploy(gemBlock("ground")), Step.deploy(gemBlock("ground")), Step.deploy(elite));
            form("blue_orb", age, "minecraft:blue_ice", ORIGIN_FE, Step.deploy(gemBlock("water")), Step.deploy(gemBlock("water")), Step.deploy(elite));
            for (String[] m : List.of(new String[]{"hearthflame_mask", "fire", "fire_stone"}, new String[]{"wellspring_mask", "water", "water_stone"},
                    new String[]{"cornerstone_mask", "rock", "hard_stone"})) {
                form(m[0], age, cob("apricorn_planks"), FORM_FE, Step.deploy(gemBlock(m[1])), Step.saw(), Step.deploy(cob(m[2])), Step.deploy(SCRAP));
            }
            form("reveal_glass", age, "minecraft:tinted_glass", FORM_FE, Step.deploy(gemBlock("flying")), Step.deploy(GOLD_SHEET), Step.deploy(elite));
            form("prison_bottle", age, "minecraft:glass_bottle", FORM_FE, Step.deploy(gemBlock("ghost")), Step.deploy(gemBlock("psychic")), Step.deploy(elite));
        }
        // Rust instead of a charge, so no New Age pair
        for (String[] r : List.of(new String[]{"rusted_sword", "minecraft:netherite_sword", "fairy"}, new String[]{"rusted_shield", "minecraft:shield", "steel"})) {
            put("forms/" + r[0], List.of(Cond.FORM_LINE), assembly(r[1], HELD_TRANSITIONAL, "mega_showdown:" + r[0],
                    List.of(Step.deploy(gemBlock(r[2])), Step.deploy(elite), Step.spout(fm("patina_solution"), RUST), Step.press())));
        }

        // Mode CREATE: Mega Showdown's own grids with a precision mechanism
        String iron = "#c:ingots/iron", redstone = "#c:dusts/redstone", copper = "minecraft:copper_ingot", block = "minecraft:copper_block";
        legendary("dna_splicer", new String[]{" BN", "BIB", "IBM"}, "B", "minecraft:blaze_rod", "N", "minecraft:netherite_ingot", "I", iron, "M", MECHANISM);
        legendary("n_lunarizer", new String[]{"IWI", "ISI", "IRI", " M "}, "I", iron, "W", "minecraft:light_blue_wool", "S", cob("moon_stone"), "R", redstone, "M", MECHANISM);
        legendary("n_solarizer", new String[]{"IWI", "ISI", "IRI", " M "}, "I", iron, "W", "minecraft:orange_wool", "S", cob("sun_stone"), "R", redstone, "M", MECHANISM);
        legendary("reins_of_unity", new String[]{"SGS", "LML", "SIS"}, "S", "minecraft:string", "G", cob("ghost_gem"), "I", cob("ice_gem"), "L", "minecraft:lapis_lazuli", "M", MECHANISM);
        legendary("rotom_fan", new String[]{" C ", "CWC", " B ", " M "}, "C", copper, "W", "minecraft:wind_charge", "B", block, "M", MECHANISM);
        legendary("rotom_fridge", new String[]{"BBB", "DID", "BRB", " M "}, "B", block, "D", "minecraft:iron_door", "I", "minecraft:ice", "R", redstone, "M", MECHANISM);
        legendary("rotom_mow", new String[]{" C ", "BVB", "RRR", " M "}, "C", copper, "B", block, "V", "minecraft:minecart", "R", redstone, "M", MECHANISM);
        legendary("rotom_oven", new String[]{"BBB", "DTD", "BRB", " M "}, "B", block, "D", "minecraft:blaze_powder", "T", "minecraft:iron_trapdoor", "R", redstone, "M", MECHANISM);
        legendary("rotom_washing_machine", new String[]{"BBB", "BCB", "BRB", " M "}, "B", block, "C", "minecraft:cauldron", "R", redstone, "M", MECHANISM);
        legendary("rotom_catalogue", new String[]{"ABC", "DEF"}, "A", "minecraft:book", "B", "mega_showdown:rotom_fan", "C", "mega_showdown:rotom_fridge",
                "D", "mega_showdown:rotom_mow", "E", "mega_showdown:rotom_oven", "F", "mega_showdown:rotom_washing_machine");
        legendary("dynamax_candy", new String[]{" E ", "EXE", " E "}, "E", cob("exp_candy_s"), "X", "mega_showdown:max_mushroom");
        legendary("power_spot", new String[]{"RXR", "RWR", "SSS", " M "}, "R", redstone, "X", "mega_showdown:max_mushroom", "W", "mega_showdown:wishing_star", "S", "minecraft:stone", "M", MECHANISM);
        legendary("reassembly_unit", new String[]{"RRR", "RTR", "III", " M "}, "R", redstone, "T", cob("restoration_tank"), "I", "minecraft:iron_block", "M", MECHANISM);
        for (String[] n : List.of(new String[]{"pink", "peony"}, new String[]{"purple", "lilac"}, new String[]{"red", "rose_bush"}, new String[]{"yellow", "sunflower"})) {
            put("mixing/held_item/" + n[0] + "_nectar", List.of(Cond.HELD_CREATE, Cond.MEGA_SHOWDOWN), processing("create:mixing",
                    array(item("minecraft:" + n[1]), fluid("#c:honey", 250)), array(result("mega_showdown:" + n[0] + "_nectar"))));
        }
    }

    private static String gemBlock(String type) {
        return cob(type + "_gem_block");
    }

    /** One half of a form item's line: {@code steps}, the charge (without New Age a precision mechanism and enamel), the Press. */
    private void form(String name, Cond age, String start, int fe, Step... steps) {
        List<Step> all = new ArrayList<>(List.of(steps));
        if (age == Cond.NEW_AGE) {
            all.add(Step.energise(fe));
        } else {
            all.add(Step.deploy(MECHANISM));
            all.add(Step.spout(fm("gilded_enamel"), MEGA_ENAMEL_HIGH));
        }
        all.add(Step.press());
        put("forms/" + name, List.of(Cond.FORM_LINE, age), assembly(start, HELD_TRANSITIONAL, "mega_showdown:" + name, all));
    }

    private static List<Step> steps(Step... steps) {
        return List.of(steps);
    }

    /** A Mechanical Crafter stone of tier 1 (3x3), 2 (4x4) or 3 (5x5), in a New Age pair. */
    private void megaStone(String result, int tier, MegaItemIds.Stone s) {
        for (Cond na : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
            boolean newAge = na == Cond.NEW_AGE;
            String wire = newAge ? GOLD_WIRE : TUBE;
            String charge = newAge ? OVERCHARGED_DIAMOND : MECHANISM;
            String[] common = {"1", s.gem1(), "2", s.gem2(), "C", s.carrier(), "M", STONE_RAW, "D", "minecraft:diamond",
                    "G", GOLD_SHEET, "W", wire};
            JsonObject body = switch (tier) {
                case 1 -> mechanical(result, new String[]{"G1G", "CMD", "G2W"}, common);
                case 2 -> mechanical(result, new String[]{"G11G", "BCMB", "WDPW", "G22G"},
                        concat(common, "B", BRASS_SHEET, "P", MECHANISM));
                default -> mechanical(result, new String[]{" G1G ", "GBWBG", "1CMD2", "GBXBG", " G2G "},
                        concat(common, "B", BRASS_SHEET, "X", charge));
            };
            put("mechanical_crafting/mega/" + path(result), megaConditions(result, na), body);
        }
    }

    private static String[] concat(String[] a, String... b) {
        String[] r = java.util.Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    /** An accessory (stage 2): up to 8 parts around the core, padded with brass sheets, golden sheets at the tips. */
    private void accessory(String result, String... parts) {
        if (parts.length > 8) {
            throw new IllegalArgumentException(result + ": more than 8 parts");
        }
        String[] keys = new String[(8 + 2) * 2];
        int k = 0;
        for (int i = 0; i < 8; i++) {
            keys[k++] = String.valueOf((char) ('a' + i));
            keys[k++] = i < parts.length ? parts[i] : BRASS_SHEET;
        }
        keys[k++] = "T";
        keys[k++] = GOLD_SHEET;
        keys[k++] = "K";
        keys[k] = MEGA_CORE;
        put("mechanical_crafting/mega/" + path(result), List.of(Cond.HELD_CREATE, Cond.MEGA_SHOWDOWN),
                mechanical(result, new String[]{"  T  ", " abc ", "TdKeT", " fgh ", "  T  "}, keys));
    }

    private static List<Cond> megaConditions(String result, Cond na) {
        List<Cond> conds = new ArrayList<>(List.of(Cond.HELD_CREATE, Cond.MEGA_SHOWDOWN));
        if (result.startsWith(MegaItemIds.ZAMEGA + ":")) {
            conds.add(Cond.ZAMEGA);
        }
        conds.add(na);
        return conds;
    }

    /** One mega line in a New Age pair: {@code body}, then the tail with New Age or without it. */
    private void mega(String result, String transitional, String start, List<Step> body, List<Step> with, List<Step> without) {
        for (Cond na : List.of(Cond.NEW_AGE, Cond.NO_NEW_AGE)) {
            List<Step> all = new ArrayList<>(body);
            all.addAll(na == Cond.NEW_AGE ? with : without);
            put("sequenced_assembly/mega/" + path(result), megaConditions(result, na), assembly(start, transitional, result, all));
        }
    }

    private static List<Cond> heldConds(String result) {
        return result.startsWith("mega_showdown:") ? List.of(Cond.HELD_CREATE, Cond.MEGA_SHOWDOWN) : List.of(Cond.HELD_CREATE);
    }

    private static JsonObject deploying(String on, String held, String result) {
        return processing("create:deploying", array(ingredient(on), ingredient(held)), array(result(result)));
    }

    private static String cob(String path) {
        return "cobblemon:" + path;
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    // Cobblemon's crafting table recipes of balls (DESIGN.md 6): exact copies that load only when the flag is off

    private void cobblemonCopies(Resources resources) {
        for (Ball ball : Ball.values()) {
            Optional<JsonObject> original = resources.read("data/cobblemon/recipe/" + ball.cobblemonId + ".json");
            if (original.isEmpty()) {
                continue;
            }
            JsonObject body = original.get().deepCopy();
            body.remove("neoforge:conditions");
            Entry e = new Entry("cobblemon", ball.cobblemonId, body, List.of(Cond.COBBLEMON_CRAFTING));
            add(e);
            cobblemonCopies.add(e.id());
        }
    }

    // Helpers

    private static String fm(String path) {
        return NS + ":" + path;
    }

    private void put(String path, JsonObject body) {
        add(new Entry(NS, path, body, List.of()));
    }

    /** A half of a conditional pair gets the id {@code <path>/<suffix>}; a lone conditional recipe keeps its path. */
    private void put(String path, Cond cond, JsonObject body) {
        if (cond == null) {
            put(path, body);
            return;
        }
        String full = cond.opposite() != null ? path + "/" + cond.suffix() : path;
        add(new Entry(NS, full, body, List.of(cond)));
    }

    /** Several conditions; the half of a New Age pair among them gives the id suffix, as in {@link #put(String, Cond, JsonObject)}. */
    private void put(String path, List<Cond> conds, JsonObject body) {
        String full = path;
        for (Cond c : conds) {
            if (c.opposite() != null) {
                full = path + "/" + c.suffix();
            }
        }
        add(new Entry(NS, full, body, List.copyOf(conds)));
    }

    private void add(Entry e) {
        if (e.path().endsWith("_manual_only")) {
            throw new IllegalStateException("Create skips recipes ending in _manual_only in automation: " + e.id());
        }
        if (entries.putIfAbsent(e.id(), e) != null) {
            throw new IllegalStateException("Two recipes with id " + e.id());
        }
    }

    private static JsonObject time(JsonObject o, int ticks) {
        o.addProperty("processing_time", ticks);
        return o;
    }

    private static JsonObject heated(JsonObject o) {
        return heat(o, "heated");
    }

    private static JsonObject superheated(JsonObject o) {
        return heat(o, "superheated");
    }

    /** Create writes {@code heat_requirement} right after {@code type}. */
    private static JsonObject heat(JsonObject o, String heat) {
        JsonObject r = new JsonObject();
        r.add("type", o.get("type"));
        r.addProperty("heat_requirement", heat);
        o.entrySet().stream().filter(e -> !e.getKey().equals("type")).forEach(e -> r.add(e.getKey(), e.getValue()));
        return r;
    }

    private static JsonObject cooking(String type, JsonObject ingredient, String result, int ticks) {
        return cooking(type, ingredient, result, 1, ticks);
    }

    private static JsonObject cooking(String type, JsonObject ingredient, String result, int count, int ticks) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        o.addProperty("category", "misc");
        o.add("ingredient", ingredient);
        o.add("result", J.stack(result, count));
        o.addProperty("experience", 0.1f);
        o.addProperty("cookingtime", ticks);
        return o;
    }

    /** Pattern, then pairs of key character and item/tag reference. */
    private static JsonObject shaped(String result, int count, String[] pattern, String... keys) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "minecraft:crafting_shaped");
        o.addProperty("category", "misc");
        o.add("key", keys(keys));
        o.add("pattern", lines(pattern));
        o.add("result", J.stack(result, count));
        return o;
    }

    private static JsonObject mechanical(String result, String[] pattern, String... keys) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "create:mechanical_crafting");
        o.addProperty("accept_mirrored", false);
        o.addProperty("category", "misc");
        o.add("key", keys(keys));
        o.add("pattern", lines(pattern));
        o.add("result", J.stack(result, 1));
        o.addProperty("show_notification", false);
        return o;
    }

    private static JsonObject keys(String... keys) {
        JsonObject k = new JsonObject();
        for (int i = 0; i < keys.length; i += 2) {
            k.add(keys[i], ingredient(keys[i + 1]));
        }
        return k;
    }

    private static JsonArray lines(String[] pattern) {
        JsonArray a = new JsonArray();
        for (String line : pattern) {
            a.add(line);
        }
        return a;
    }

    /** Recipe counts by {@code type}, sorted by type. */
    public Map<String, Integer> countByType(Cond.Scenario scenario) {
        Map<String, Integer> counts = new java.util.TreeMap<>();
        for (Entry e : entries.values()) {
            if (scenario == null || e.activeIn(scenario)) {
                counts.merge(e.type(), 1, Integer::sum);
            }
        }
        return counts;
    }

    /**
     * Every reference of a recipe file: items as {@code ns:path}, item tags as {@code #ns:path}, fluids as
     * {@code fluid:ns:path} and fluid tags as {@code fluid#ns:path}. A JSON object with an {@code amount} is a fluid
     * (sized fluid ingredient or fluid result). Conditions and data components are skipped.
     */
    public static List<String> references(JsonElement element) {
        List<String> refs = new ArrayList<>();
        collect(element, refs);
        return refs;
    }

    private static void collect(JsonElement e, List<String> refs) {
        if (e.isJsonArray()) {
            e.getAsJsonArray().forEach(x -> collect(x, refs));
            return;
        }
        if (!e.isJsonObject()) {
            return;
        }
        JsonObject o = e.getAsJsonObject();
        boolean fluid = o.has("amount");
        for (var entry : o.entrySet()) {
            String k = entry.getKey();
            JsonElement v = entry.getValue();
            if (k.equals("neoforge:conditions") || k.equals("components")) {
                continue;
            }
            if (!v.isJsonPrimitive()) {
                collect(v, refs);
                continue;
            }
            String s = v.getAsString();
            switch (k) {
                case "item", "items" -> refs.add(s);
                case "id" -> refs.add(fluid ? "fluid:" + s : s);
                case "fluid" -> refs.add("fluid:" + s);
                case "tag" -> refs.add((fluid ? "fluid#" : "#") + s);
                default -> {
                }
            }
        }
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "FmRecipeMatrix[%d recipes]", entries.size());
    }
}
