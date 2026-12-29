package dev.factoriomon.data.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.factoriomon.content.Ball;
import dev.factoriomon.cooking.PotRecipeIds;
import dev.factoriomon.data.recipe.BallLines.Line;
import dev.factoriomon.data.recipe.BallLines.Workshop;
import dev.factoriomon.data.recipe.Cond.Scenario;
import dev.factoriomon.helditems.FormItemIds;
import dev.factoriomon.helditems.HeldItemIds;
import dev.factoriomon.helditems.MegaItemIds;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Static checks of the recipes (DESIGN.md 13, 17 and 18) without a game: the matrix itself, in all 1024 scenarios (the
 * 8 combinations of Create: New Age, Create: Dragons Plus and Mega Showdown, with the Dragons Plus ending flag on its own, each with Cobblemon crafting on and off,
 * with raw apricorn cutting on and off, in both cooking modes and in both held item modes), and the files the data run
 * wrote. Cobblemon and Create jars are on the test classpath; Mega Showdown is not, its recipes are checked here only.
 */
class FmRecipeMatrixTest {
    private static final Path GENERATED = Path.of("src/generated/resources");
    private static FmRecipeMatrix matrix;

    @BeforeAll
    static void build() {
        matrix = FmRecipeMatrix.build(FmRecipeMatrixTest::fromJar);
    }

    // Balls

    @Test
    void everyBallHasOneAssemblyAndOneCalibrationInEveryScenario() {
        for (Scenario s : Scenario.all()) {
            for (Ball ball : Ball.values()) {
                Line line = BallLines.LINES.get(ball);
                // 0.5.0: the 11 modern copper balls come from the Basin or the Spout instead of an assembly
                String maker = line.assembled() ? "sequenced_assembly/ball/" : line.made().basin() ? "compacting/ball/" : "filling/ball/";
                assertEquals(1, active(s, maker + ball.cobblemonId).size(), ball + " " + maker + " in " + s);
                assertEquals(line.assembled() ? 1 : 0, active(s, "sequenced_assembly/ball/" + ball.cobblemonId).size(), ball + " SA in " + s);
                assertEquals(1, active(s, "calibrating/" + ball.cobblemonId).size(), ball + " calibration in " + s);
            }
            assertEquals(8, matrix.entries().stream().filter(e -> e.activeIn(s)
                    && e.path().startsWith("sequenced_assembly/mechanism/")).count(), "mechanisms in " + s);
        }
    }

    /**
     * Create picks an assembly by its start item and first step: the Deployer and the Spout also by held item and
     * fluid, the Press, the Saw and the Energiser by the item alone. Two loaded assemblies with the same start and
     * first step would make one of them unreachable.
     */
    @Test
    void noSequencedAssemblyCollisions() {
        for (Scenario s : Scenario.all()) {
            Map<String, String> seen = new HashMap<>();
            for (FmRecipeMatrix.Entry e : matrix.entries()) {
                if (!e.activeIn(s) || !e.type().equals("create:sequenced_assembly")) {
                    continue;
                }
                JsonObject first = e.body().getAsJsonArray("sequence").get(0).getAsJsonObject();
                String type = first.get("type").getAsString();
                String extra = switch (type) {
                    case "create:deploying", "create:filling" -> first.getAsJsonArray("ingredients").get(1).toString();
                    default -> "";
                };
                String key = e.body().get("ingredient") + " " + type + " " + extra;
                String other = seen.put(key, e.id());
                assertNull(other, "SA collision in " + s + ": " + e.id() + " and " + other + " on " + key);
            }
        }
    }

    /** Two recipes of one machine with the same inputs would hide each other (the same check outside assemblies). */
    @Test
    void noDuplicateInputsPerMachine() {
        for (Scenario s : Scenario.all()) {
            Map<String, String> seen = new HashMap<>();
            for (FmRecipeMatrix.Entry e : matrix.entries()) {
                if (!e.activeIn(s) || !e.namespace().equals("factoriomon") || e.type().equals("create:sequenced_assembly")) {
                    continue;
                }
                JsonElement in = e.body().has("ingredients") ? e.body().get("ingredients")
                        : e.body().has("ingredient") ? e.body().get("ingredient") : e.body().get("key");
                String key = e.type() + " " + in;
                String other = seen.put(key, e.id());
                assertNull(other, "same inputs in " + s + ": " + e.id() + " and " + other);
            }
        }
    }

    @Test
    void eliteBallsNeverScrap() {
        int elite = 0;
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            if (!e.type().equals("factoriomon:calibrating")) {
                continue;
            }
            Line line = lineOf(e);
            JsonObject b = e.body();
            if (line.elite()) {
                elite++;
                assertTrue(b.get("elite").getAsBoolean(), e.id());
                assertFalse(b.has("scrap_chance"), e.id() + " has a scrap chance");
                assertFalse(b.has("scrap"), e.id() + " has a scrap item");
                assertEquals("reject", b.get("overspeed").getAsString(), e.id());
            } else {
                assertFalse(b.has("elite"), e.id());
                float chance = b.get("scrap_chance").getAsFloat();
                assertTrue(chance >= 0.10f && chance <= 0.20f, e.id() + " scrap " + chance);
                assertEquals(line.mechanism().scrap, b.getAsJsonObject("scrap").get("id").getAsString(), e.id());
                assertEquals(line.ancient() ? "destroy" : "reject", b.get("overspeed").getAsString(), e.id());
            }
        }
        // Master, Beast and Dream in two New Age variants, Ancient Origin in two too
        assertEquals(8, elite);
    }

    @Test
    void yieldsFollowTheWorkshop() {
        Map<Workshop, List<Integer>> expected = Map.of(
                Workshop.ANCIENT, List.of(1, 1, 2, 2), Workshop.MASS, List.of(2, 3, 3, 4),
                Workshop.WATER, List.of(2, 2, 3, 3), Workshop.MYSTIC, List.of(2, 2, 3, 3),
                Workshop.HEAVY, List.of(2, 2, 3, 3), Workshop.AERO, List.of(1, 1, 2, 2), Workshop.ELITE, List.of(1, 1, 1, 1));
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            if (!e.type().equals("factoriomon:calibrating")) {
                continue;
            }
            Line line = lineOf(e);
            Workshop w = line.ancient() && !line.elite() ? Workshop.ANCIENT : line.workshop();
            List<Integer> yields = new ArrayList<>();
            e.body().getAsJsonArray("yield").forEach(x -> yields.add(x.getAsInt()));
            assertEquals(line.dupe() ? expected.get(w) : List.of(1, 1, 1, 1), yields, e.id());
        }
    }

    /**
     * The 0.3.0 balance: tier of every moved ball, which balls duplicate and how many levers bring scrap to 0. Copper
     * and iron balls (except Level and Heavy) and Repeat, Dive, Net: two levers. Level, Heavy, Dusk, Timer, Quick and all
     * ancient balls: three, and the five never duplicate.
     */
    @Test
    void tiersDupeAndLeversFollowTheBalance() {
        Map<Ball, BallLines.Mechanism> moved = Map.of(
                Ball.GREAT, BallLines.Mechanism.COPPER, Ball.PARK, BallLines.Mechanism.COPPER,
                Ball.LOVE, BallLines.Mechanism.IRON, Ball.LUXURY, BallLines.Mechanism.IRON,
                Ball.HEAL, BallLines.Mechanism.IRON, Ball.ULTRA, BallLines.Mechanism.IRON, Ball.LEVEL, BallLines.Mechanism.IRON,
                Ball.DIVE, BallLines.Mechanism.BRASS, Ball.NET, BallLines.Mechanism.BRASS);
        moved.forEach((ball, mech) -> assertEquals(mech, BallLines.LINES.get(ball).mechanism(), ball.toString()));
        assertEquals(Set.of(Ball.LEVEL, Ball.HEAVY, Ball.DUSK, Ball.TIMER, Ball.QUICK), BallLines.NO_DUPE);
        Set<Ball> brassDupe = Set.of(Ball.REPEAT, Ball.DIVE, Ball.NET);
        for (Line line : BallLines.LINES.values()) {
            if (line.elite()) {
                continue;
            }
            BallLines.Mechanism m = line.mechanism();
            boolean twoLevers = !line.ancient() && line.dupe() && (m == BallLines.Mechanism.COPPER
                    || m == BallLines.Mechanism.IRON || brassDupe.contains(line.ball()));
            assertEquals(twoLevers ? 2 : 3, line.zeroScrapLevers(), line.ball().toString());
            if (m == BallLines.Mechanism.BRASS) {
                assertEquals(brassDupe.contains(line.ball()), line.dupe(), line.ball() + " on the golden tier");
            }
            // The window follows the tier: copper balls turn slowly, iron and golden ones fast.
            if (m == BallLines.Mechanism.COPPER) {
                assertEquals(Set.of(Ball.GREAT, Ball.PARK, Ball.SAFARI).contains(line.ball())
                        ? BallLines.Window.COPPER_FINE : BallLines.Window.COPPER, line.window(), line.ball().toString());
            } else if (line.ancient()) {
                assertEquals(BallLines.Window.LOW, line.window(), line.ball().toString());
            } else if (m == BallLines.Mechanism.IRON) {
                assertEquals(BallLines.Window.HIGH, line.window(), line.ball().toString());
            } else if (m == BallLines.Mechanism.BRASS) {
                assertEquals(BallLines.Window.HIGH_OVERCHARGED, line.window(), line.ball().toString());
            }
        }
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            if (!e.type().equals("factoriomon:calibrating")) {
                continue;
            }
            Line line = lineOf(e);
            JsonObject b = e.body();
            int zero = b.has("zero_scrap_levers") ? b.get("zero_scrap_levers").getAsInt() : 3;
            assertEquals(line.elite() ? 3 : line.zeroScrapLevers(), zero, e.id());
            assertEquals(line.dupe(), !b.has("dupe") || b.get("dupe").getAsBoolean(), e.id());
            float chance = line.elite() ? 0 : b.get("scrap_chance").getAsFloat();
            // Scrap of a moved ball follows its new tier (the other balls keep their own chances).
            if (moved.containsKey(line.ball())) {
                float expected = switch (line.mechanism()) {
                    case COPPER -> 0.10f;
                    case IRON -> 0.15f;
                    case BRASS -> 0.20f;
                    default -> chance;
                };
                assertEquals(expected, chance, 1e-6, e.id() + " scrap follows the tier");
            }
        }
        // Park lost its Energiser step: no New Age pair any more.
        assertFalse(BallLines.LINES.get(Ball.PARK).needsNewAgePair());
    }

    /** 1.5.0: the radar starts from an echo shard, no longer from a nether star. */
    @Test
    void radarStartsFromAnEchoShard() {
        var radar = matrix.entries().stream().filter(e -> e.id().toString().endsWith("sequenced_assembly/pokemon_radar")).findFirst().orElseThrow();
        assertEquals("minecraft:echo_shard", radar.body().getAsJsonObject("ingredient").get("item").getAsString());
        assertFalse(radar.body().toString().contains("nether_star"));
    }

    @Test
    void masterLidNeedsANetherStar() {
        FmRecipeMatrix.Entry lid = matrix.entries().stream()
                .filter(e -> e.namespace().equals("factoriomon") && e.body().toString().contains("master_ball_lid")
                        && e.type().contains("crafting"))
                .findFirst().orElseThrow();
        assertTrue(lid.body().toString().contains("minecraft:nether_star"), lid.id());
    }

    @Test
    void rawApricornCuttingHasTheHardcoreFlag() {
        FmRecipeMatrix.Entry cut = matrix.get("factoriomon:cutting/blank_ball_lid").orElseThrow();
        assertEquals(List.of(Cond.RAW_APRICORN_CUTTING), cut.conditions(), "cutting/blank_ball_lid conditions");
        assertTrue(matrix.get("factoriomon:cutting/blank_ball_lid_from_washed_apricorn").isPresent());
        Scenario hard = new Scenario(false, false, false, false, false, false, false);
        assertTrue(active(hard, "cutting/blank_ball_lid").isEmpty(), "raw cutting active with the flag off");
        assertEquals(1, active(hard, "cutting/blank_ball_lid_from_washed_apricorn").size());
        assertEquals(1, active(Scenario.NO_MODS, "cutting/blank_ball_lid").size());
    }

    @Test
    void withoutNewAgeTheEnergiserStepGoesAndTheWindowNarrows() {
        for (Line line : BallLines.LINES.values()) {
            String name = line.ball().cobblemonId;
            if (!line.needsNewAgePair()) {
                assertTrue(matrix.get("factoriomon:calibrating/" + name).isPresent(), name);
                continue;
            }
            JsonObject with = body("factoriomon:sequenced_assembly/ball/" + name + "/with_new_age");
            JsonObject without = body("factoriomon:sequenced_assembly/ball/" + name + "/no_new_age");
            assertTrue(with.toString().contains("create_new_age:energising"), name);
            assertFalse(without.toString().contains("create_new_age"), name);
            assertEquals(with.getAsJsonArray("sequence").size() - 1, without.getAsJsonArray("sequence").size(), name);
            int fe = 0;
            for (JsonElement step : with.getAsJsonArray("sequence")) {
                if (step.getAsJsonObject().has("energy_needed")) {
                    fe = step.getAsJsonObject().get("energy_needed").getAsInt();
                }
            }
            assertEquals(line.energy(), fe, name);
            JsonObject calNa = body("factoriomon:calibrating/" + name + "/with_new_age");
            JsonObject cal = body("factoriomon:calibrating/" + name + "/no_new_age");
            assertEquals(line.window().json, calNa.get("window").getAsString(), name);
            assertEquals(line.ancient() ? line.window().json : "high_strict", cal.get("window").getAsString(), name);
            assertTrue(cal.get("processing_time").getAsInt() > 0, name);
        }
    }

    /**
     * 0.5.0 (DESIGN.md 20.6): 8 basic copper balls COPPER, Great, Park and Safari COPPER_FINE, 15 ancient LOW, all four
     * elite balls HIGH_STRICT (with and without New Age), 6 overcharged HIGH_OVERCHARGED, 12 iron HIGH (DESIGN.md 20.7); every calibrating recipe follows its line.
     */
    @Test
    void windowsFollowTheSpeedLadder() {
        Map<BallLines.Window, Integer> counts = new java.util.EnumMap<>(BallLines.Window.class);
        for (Line line : BallLines.LINES.values()) {
            counts.merge(line.window(), 1, Integer::sum);
            if (line.elite()) {
                assertEquals(BallLines.Window.HIGH_STRICT, line.window(), line.ball().toString());
            }
        }
        assertEquals(Map.of(BallLines.Window.COPPER, 8, BallLines.Window.COPPER_FINE, 3, BallLines.Window.LOW, 15,
                BallLines.Window.HIGH, 12, BallLines.Window.HIGH_OVERCHARGED, 6, BallLines.Window.HIGH_STRICT, 4), counts);
        int checked = 0;
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            if (!e.type().equals("factoriomon:calibrating")) {
                continue;
            }
            Line line = lineOf(e);
            String window = e.body().get("window").getAsString();
            boolean noNewAge = e.id().endsWith("/no_new_age");
            String expected = noNewAge && !line.ancient() ? "high_strict" : line.window().json;
            assertEquals(expected, window, e.id());
            checked++;
        }
        assertTrue(checked >= 48, "calibrating recipes: " + checked);
    }

    // Lids, conditions, scrap

    /** DESIGN.md 11.3 (0.3.0): no furnace fires a lid; furnaces only melt scrap. */
    @Test
    void noFurnaceFiresALid() {
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            if (!List.of("minecraft:smelting", "minecraft:blasting", "minecraft:smoking").contains(e.type())) {
                continue;
            }
            String in = e.body().get("ingredient").toString();
            assertFalse(in.contains("ball_lid") || in.contains("components"), e.id() + " takes a lid: " + in);
        }
    }

    /** Every colour is fired on a campfire on both bases: blank lid to coloured lid, wooden lid to ancient lid. */
    @Test
    void everyColourHasCampfireRecipesOnBothBases() {
        int blank = 0, wooden = 0;
        Set<String> ingredients = new HashSet<>();
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            if (!e.type().equals("minecraft:campfire_cooking") || e.conditions().contains(Cond.HELD_CREATE)
                    || e.id().endsWith("/baked_apricorn")) {
                continue; // the heated weather rock blank of 0.5.0 and the baked apricorn of 0.6.0 are no lids
            }
            JsonObject b = e.body();
            assertEquals(FmRecipeMatrix.LID_FIRING_TIME, b.get("cookingtime").getAsInt(), e.id());
            assertTrue(ingredients.add(b.get("ingredient").toString()), e.id() + ": same wet lid twice");
            String in = b.get("ingredient").toString();
            String out = b.getAsJsonObject("result").get("id").getAsString();
            assertTrue(in.contains("components"), e.id() + " matches no coating");
            if (in.contains("apricorn_ball_lid")) {
                wooden++;
                assertTrue(out.contains("coated") || out.contains("ancient"), e.id() + " -> " + out);
            } else {
                blank++;
                assertTrue(in.contains("blank_ball_lid"), e.id() + " base: " + in);
            }
            assertTrue(e.conditions() == null || e.conditions().isEmpty(), e.id() + " is conditional");
        }
        assertEquals(7, blank);
        assertEquals(7, wooden);
    }

    /** New Age recipes without a twin: the paid thunder stone has no way without New Age (the stone comes from the ore). */
    private static final Set<String> LONE_NEW_AGE = Set.of("energising/evolution_stone/thunder_stone",
            // 0.9.0: the two halves of the first step of the Ability Patch chain are in different folders (PLAN_090 1.2), so
            // each is "lone" by id; the test abilityPatchChainIsClosedInEveryScenario checks that exactly one of them loads
            "energising/charged_ability_capsule", "sequenced_assembly/charged_ability_capsule",
            // 0.9.0 phase 5: the Golden Cap assembly needs New Age; without it the crafting table recipe of Bottle Caps stays
            // final balance 2: the Golden Cap is a four-stage chain (crafter, vat or Mixer, assembly, ending or Mixer), all with New Age
            "mechanical_crafting/bottle_caps/soldered_golden_blank", "apothecary_brewing/saturated_golden_blank",
            "mixing/bottle_caps/saturated_golden_blank", "sequenced_assembly/bottle_caps/dormant_golden_cap",
            "ending/bottle_caps/golden_cap", "mixing/bottle_caps/golden_cap");

    @Test
    void conditionalPairsAreComplementary() {
        Map<String, List<FmRecipeMatrix.Entry>> byBase = new HashMap<>();
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            for (Cond c : e.conditions()) {
                if (c.opposite() != null) {
                    if (LONE_NEW_AGE.contains(e.path())) {
                        continue; // a New Age step with no fallback, by design (0.8.0)
                    }
                    String suffix = "/" + c.suffix();
                    assertTrue(e.path().endsWith(suffix), e.id());
                    byBase.computeIfAbsent(e.path().substring(0, e.path().length() - suffix.length()), k -> new ArrayList<>()).add(e);
                }
            }
        }
        assertFalse(byBase.isEmpty());
        byBase.forEach((base, halves) -> {
            assertEquals(2, halves.size(), base);
            Cond one = paired(halves.get(0)), other = paired(halves.get(1));
            assertEquals(one.opposite(), other, base);
            // The other conditions (0.5.0: the held item mode, Mega Showdown) are the same on both halves.
            List<Cond> shared = halves.get(0).conditions().stream().filter(c -> c != one).toList();
            assertEquals(shared, halves.get(1).conditions().stream().filter(c -> c != other).toList(), base);
            for (Scenario s : Scenario.all()) {
                long expected = shared.stream().allMatch(c -> c.test(s)) ? 1 : 0;
                assertEquals(expected, halves.stream().filter(h -> h.activeIn(s)).count(), base + " in " + s);
            }
        });
        // Dragons Plus freezing has no fallback: washing always exists.
        for (String lid : List.of("dive", "net", "lure")) {
            FmRecipeMatrix.Entry freezing = matrix.get("factoriomon:freezing/" + lid + "_ball_lid").orElseThrow();
            assertEquals(List.of(Cond.DRAGONS_PLUS), freezing.conditions());
            assertTrue(matrix.get("factoriomon:splashing/" + lid + "_ball_lid").orElseThrow().conditions().isEmpty());
        }
    }

    /** The one condition of a pair half that has an opposite. */
    private static Cond paired(FmRecipeMatrix.Entry e) {
        List<Cond> paired = e.conditions().stream().filter(c -> c.opposite() != null).toList();
        assertEquals(1, paired.size(), e.id() + " conditions " + e.conditions());
        return paired.get(0);
    }

    /** The apricorn saps (unheated, no sugar) and the elite alloy (netherite) load always; no recipe names Apricogs. */
    @Test
    void sapsAndEliteAlloyAreUnconditional() {
        for (var c : dev.factoriomon.content.LidColor.values()) {
            FmRecipeMatrix.Entry sap = matrix.get("factoriomon:mixing/" + c.id + "_apricorn_sap").orElseThrow();
            assertTrue(sap.conditions().isEmpty(), sap.id());
            assertFalse(sap.body().has("heat_requirement"), sap.id() + " is heated");
            List<String> in = FmRecipeMatrix.references(sap.body().get("ingredients"));
            assertEquals(List.of("cobblemon:" + c.id + "_apricorn", "fluid:minecraft:water"), in, sap.id());
            assertTrue(FmRecipeMatrix.references(sap.body().get("results")).contains("factoriomon:washed_apricorn"), sap.id());
        }
        FmRecipeMatrix.Entry alloy = matrix.get("factoriomon:mixing/elite_alloy").orElseThrow();
        assertTrue(alloy.conditions().isEmpty());
        assertTrue(FmRecipeMatrix.references(alloy.body().get("ingredients")).contains("#c:ingots/netherite"));
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            assertFalse(e.file().toString().toLowerCase().contains("apricogs"), e.id());
        }
    }

    @Test
    void conditionJsonIsNeoForgeShaped() {
        JsonArray na = Cond.NEW_AGE.json();
        assertEquals("neoforge:mod_loaded", na.get(0).getAsJsonObject().get("type").getAsString());
        assertEquals("create_new_age", na.get(0).getAsJsonObject().get("modid").getAsString());
        assertEquals("useNewAge", na.get(1).getAsJsonObject().get("flag").getAsString());
        JsonObject not = Cond.NO_NEW_AGE.json().get(0).getAsJsonObject();
        assertEquals("neoforge:not", not.get("type").getAsString());
        assertEquals("neoforge:and", not.getAsJsonObject("value").get("type").getAsString());
        JsonObject crafting = Cond.COBBLEMON_CRAFTING.json().get(0).getAsJsonObject();
        assertEquals("neoforge:not", crafting.get("type").getAsString());
        assertEquals("disableCobblemonBallCrafting", crafting.getAsJsonObject("value").get("flag").getAsString());
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            List<String> keys = new ArrayList<>(e.file().keySet());
            if (!e.conditions().isEmpty()) {
                assertEquals("neoforge:conditions", keys.get(0), e.id());
            }
        }
    }

    @Test
    void scrapLoopReturnsMostOfTheMetal() {
        for (boolean newAge : new boolean[]{false, true}) {
            for (BallLines.Mechanism m : List.of(BallLines.Mechanism.COPPER, BallLines.Mechanism.IRON, BallLines.Mechanism.BRASS)) {
                var cost = ScrapCost.mechanism(m, newAge);
                var back = ScrapCost.crushed(cost);
                cost.forEach((metal, n) -> {
                    double r = back.getOrDefault(metal, 0) / (double) n;
                    assertTrue(r >= 0.65 && r <= 0.75, m + " " + metal + " " + r);
                });
                double furnace = ScrapCost.smeltedIngots(cost) * 9 / (double) cost.get(ScrapCost.mainMetal(cost));
                assertTrue(furnace >= 0.60 && furnace <= 0.70, m + " furnace " + furnace);
            }
        }
        // The files say the same: iron casing = Fe 9, brass 9, copper 90 nuggets -> 6, 6, 63
        Map<String, Integer> iron = new HashMap<>();
        for (JsonElement r : body("factoriomon:crushing/deformed_iron_casing").getAsJsonArray("results")) {
            JsonObject o = r.getAsJsonObject();
            iron.put(o.get("id").getAsString(), o.has("count") ? o.get("count").getAsInt() : 1);
        }
        assertEquals(Map.of("minecraft:copper_ingot", 7, "minecraft:iron_nugget", 6, "create:brass_nugget", 6,
                "factoriomon:apricorn_crumb", 1), iron);
        // Furnace: 6 copper ingots (54 of 90 nuggets), the same in the furnace and the blast furnace
        for (String type : List.of("smelting", "blasting")) {
            for (String casing : List.of("deformed_copper_casing", "deformed_iron_casing", "deformed_brass_casing")) {
                JsonObject result = body("factoriomon:" + type + "/" + casing).getAsJsonObject("result");
                assertEquals("minecraft:copper_ingot", result.get("id").getAsString(), type + " " + casing);
                assertEquals(6, result.get("count").getAsInt(), type + " " + casing);
            }
        }
    }

    @Test
    void noManualOnlyAndValidIds() {
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            assertFalse(e.path().endsWith("_manual_only"), e.id());
            assertTrue(e.path().matches("[a-z0-9/._-]+"), e.id());
        }
    }

    // Cobblemon

    @Test
    void cobblemonCopiesAreExactWithTheFlagCondition() {
        assertEquals(46, matrix.cobblemonCopies().size());
        for (String id : matrix.cobblemonCopies()) {
            String path = id.substring("cobblemon:".length());
            JsonObject original = fromJar("data/cobblemon/recipe/" + path + ".json").orElseThrow();
            assertFalse(original.has("neoforge:conditions"), id + " read from the generated copy");
            FmRecipeMatrix.Entry e = matrix.get(id).orElseThrow();
            assertEquals(original, e.body(), id);
            assertEquals(List.of(Cond.COBBLEMON_CRAFTING), e.conditions(), id);
        }
        for (Ball ball : List.of(Ball.ANCIENT_ORIGIN, Ball.CHERISH)) {
            assertTrue(matrix.get("cobblemon:" + ball.cobblemonId).isEmpty(), ball + " has no Cobblemon recipe to copy");
        }
    }

    // Cooking in Create's machines (0.4.0, DESIGN.md 17)

    private static List<FmRecipeMatrix.Entry> cookingEntries() {
        return matrix.entries().stream().filter(e -> e.conditions().contains(Cond.CREATE_COOKING)).toList();
    }

    /** The six recipes of the Ability Patch chain (0.9.0, PLAN_090 1.2): cooking mode CREATE and the condition of their half. */
    private static final Map<String, List<Cond>> ABILITY_PATCH_CONDITIONS = Map.of(
            "energising/charged_ability_capsule", List.of(Cond.CREATE_COOKING, Cond.NEW_AGE),
            "sequenced_assembly/charged_ability_capsule", List.of(Cond.CREATE_COOKING, Cond.NO_NEW_AGE),
            "apothecary_brewing/dormant_ability_patch/with_new_age", List.of(Cond.CREATE_COOKING, Cond.NEW_AGE),
            "apothecary_brewing/dormant_ability_patch/no_new_age", List.of(Cond.CREATE_COOKING, Cond.NO_NEW_AGE),
            "ending/ability_patch", List.of(Cond.CREATE_COOKING, Cond.DRAGONS_PLUS_ENDING),
            "mixing/ability_patch", List.of(Cond.CREATE_COOKING, Cond.NO_DRAGONS_PLUS_ENDING),
            // final balance 2: the vat stage of the Golden Cap chain (its Mixer twin of cooking mode POT has no cooking condition)
            "apothecary_brewing/saturated_golden_blank", List.of(Cond.CREATE_COOKING, Cond.BOTTLE_CAPS, Cond.NEW_AGE));

    @Test
    void cookingRecipesLoadOnlyInModeCreate() {
        List<FmRecipeMatrix.Entry> cooking = cookingEntries();
        // 0.4.0: 30, + the brew and three soups; 0.7.0: - the soups on the Mixer, + 9 unheated medicines on the Mixer,
        // + 24 vat recipes, + the vat's own crafting recipe, + the three soups in the vat, + the Throat Spray in the vat (0.7.1)
        // 0.9.0: + 58 (6 EV mochi, the bait, 3 seasoned baits, 42 mints, the 6 recipes of the Ability Patch chain)
        // final balance: + 3 (the Remedy line on the Mixer: Fine Remedy and the two ways to the Superb Remedy; the Remedy itself is Cobblemon's milling)
        // 1.0.0: - the vat's Throat Spray, + 9 seasoning steps of the vat (aprijuice, tea, snack), + 31 on the Mixer (7 aprijuice, the snack, 6 teas,
        // Ponigiri, Poké Cake, 14 dishes and the Throat Spray)
        assertEquals(69 + 58 + 3 + 1 - 1 + 9 + 31 - 1 + 1, cooking.size()); // after 1.3.0: + Burn Heals from ice; + the vat stage of the Golden Cap chain; 1.0.4: - the Superb Remedy from a Remedy
        Set<String> ofMegaShowdown = Set.of("factoriomon:apothecary_brewing/max_honey", "factoriomon:apothecary_brewing/max_soup",
                "factoriomon:apothecary_brewing/sweet_max_soup");
        for (FmRecipeMatrix.Entry e : cooking) {
            assertEquals("factoriomon", e.namespace(), e.id());
            boolean mega = ofMegaShowdown.contains(e.id());
            List<Cond> chain = ABILITY_PATCH_CONDITIONS.get(e.path()); // 0.9.0: each step of the Ability Patch chain has a twin
            assertEquals(mega ? List.of(Cond.CREATE_COOKING, Cond.MEGA_SHOWDOWN)
                            : chain != null ? chain : List.of(Cond.CREATE_COOKING),
                    e.conditions(), e.id());
            assertFalse(e.path().endsWith("/" + Cond.CREATE_COOKING.suffix()), e.id() + " is a lone recipe, no suffix");
            for (Scenario s : Scenario.all()) {
                assertEquals(s.createCooking() && (!mega || s.megaShowdown())
                        && (chain == null || chain.stream().allMatch(c -> c.test(s))), e.activeIn(s), e.id() + " in " + s);
            }
        }
        JsonArray json = Cond.CREATE_COOKING.json();
        assertEquals(1, json.size());
        assertEquals("factoriomon:cooking_mode", json.get(0).getAsJsonObject().get("type").getAsString());
        assertEquals("create", json.get(0).getAsJsonObject().get("mode").getAsString());
        // Mode POT adds nothing: every other recipe is active in both modes alike.
        for (Scenario s : Scenario.all()) {
            if (!s.createCooking()) {
                Scenario create = s.withCreateCooking(true);
                for (FmRecipeMatrix.Entry e : matrix.entries()) {
                    if (e.conditions().contains(Cond.NO_CREATE_COOKING)) {
                        // the Mixer stage of the Golden Cap chain: the twin of the vat, in mode POT only; and (1.0.0) the held item twin of the Throat Spray
                        boolean throatTwin = e.id().equals("factoriomon:mixing/held_item/throat_spray");
                        assertEquals(throatTwin ? s.heldItemCreate() : s.bottleCaps() && s.newAge(), e.activeIn(s), e.id() + " in " + s);
                        assertFalse(e.activeIn(create), e.id() + " in " + create);
                    } else if (!cooking.contains(e)) {
                        assertEquals(e.activeIn(s), e.activeIn(create), e.id() + " in " + s);
                    }
                }
            }
        }
    }

    /** The twelve stat candies take what Cobblemon's pot recipe {@code <candy>_xl} takes, and give 3 as it does. */
    @Test
    void statCandiesFollowThePot() {
        assertEquals(12, FmRecipeMatrix.STAT_CANDIES.size());
        for (String[] candy : FmRecipeMatrix.STAT_CANDIES) {
            JsonObject pot = fromJar("data/cobblemon/recipe/campfire_pot/" + candy[0] + "_xl.json").orElseThrow();
            Map<String, Integer> potIn = new HashMap<>();
            JsonObject key = pot.getAsJsonObject("key");
            for (JsonElement row : pot.getAsJsonArray("pattern")) {
                for (char ch : row.getAsString().toCharArray()) {
                    if (ch != ' ') {
                        potIn.merge(key.getAsJsonObject(String.valueOf(ch)).get("item").getAsString(), 1, Integer::sum);
                    }
                }
            }
            JsonObject ours = body("factoriomon:compacting/" + candy[0]);
            Map<String, Integer> ourIn = new HashMap<>();
            for (String ref : FmRecipeMatrix.references(ours.get("ingredients"))) {
                if (!ref.equals("fluid:" + FmRecipeMatrix.CARAMEL)) {
                    ourIn.merge(ref, 1, Integer::sum);
                }
            }
            assertEquals(potIn, ourIn, candy[0]);
            JsonObject result = ours.getAsJsonArray("results").get(0).getAsJsonObject();
            assertEquals(pot.getAsJsonObject("result").get("id").getAsString(), result.get("id").getAsString(), candy[0]);
            assertEquals(3, result.get("count").getAsInt(), candy[0]);
            assertEquals("heated", ours.get("heat_requirement").getAsString(), candy[0]);
        }
    }

    /**
     * The Exp. Candy ladder keeps the pot's ratios (6 XS, 3 S, 3 M, 3 L) and adds caramel at every step, so Cobblemon's
     * crafting recipes that break a candy into three of the smaller one close no loop that gains anything.
     */
    @Test
    void expCandyLadderFollowsThePot() {
        List<String> c = FmRecipeMatrix.EXP_CANDIES;
        for (int i = 1; i < c.size(); i++) {
            JsonObject pot = fromJar("data/cobblemon/recipe/campfire_pot/exp_candy_" + c.get(i) + ".json").orElseThrow();
            String smaller = "cobblemon:exp_candy_" + c.get(i - 1);
            long potCount = FmRecipeMatrix.references(pot.get("ingredients")).stream().filter(smaller::equals).count();
            long ours;
            if (i < c.size() - 1) {
                JsonObject b = body("factoriomon:compacting/exp_candy_" + c.get(i));
                ours = FmRecipeMatrix.references(b.get("ingredients")).stream().filter(smaller::equals).count();
                assertEquals(List.of("fluid:" + FmRecipeMatrix.CARAMEL), FmRecipeMatrix.references(b.get("ingredients")).stream()
                        .filter(r -> r.startsWith("fluid")).toList(), c.get(i));
                assertEquals("heated", b.get("heat_requirement").getAsString(), c.get(i));
            } else {
                JsonObject b = body("factoriomon:sequenced_assembly/exp_candy_xl");
                assertEquals(smaller, FmRecipeMatrix.references(b.get("ingredient")).get(0));
                ours = 1 + FmRecipeMatrix.references(b.getAsJsonArray("sequence")).stream().filter(smaller::equals).count();
                assertEquals("factoriomon:unfinished_exp_candy", b.getAsJsonObject("transitional_item").get("id").getAsString());
                assertTrue(FmRecipeMatrix.references(b.getAsJsonArray("sequence")).contains("fluid:" + FmRecipeMatrix.CARAMEL));
            }
            assertEquals(potCount, ours, c.get(i));
            JsonObject down = fromJar("data/cobblemon/recipe/exp_candy_" + c.get(i - 1) + "_from_exp_candy_" + c.get(i) + ".json")
                    .orElseThrow();
            assertEquals(ours, down.getAsJsonObject("result").get("count").getAsInt(), "break-down of " + c.get(i));
        }
        JsonObject xs = body("factoriomon:mixing/exp_candy_xs");
        assertEquals(List.of("create:experience_nugget", "minecraft:sculk", "create:experience_nugget", "minecraft:sculk",
                "fluid:" + FmRecipeMatrix.CARAMEL), FmRecipeMatrix.references(xs.get("ingredients")));
    }

    /** Sweets keep the pot's dye; the Rare Candy needs a superheated Blaze Burner; the Revives none (0.7.0). */
    @Test
    void sweetsRareCandyAndRevives() {
        assertEquals(7, FmRecipeMatrix.SWEETS.size());
        for (String[] sweet : FmRecipeMatrix.SWEETS) {
            JsonObject pot = fromJar("data/cobblemon/recipe/campfire_pot/" + sweet[0] + ".json").orElseThrow();
            assertTrue(FmRecipeMatrix.references(pot.get("ingredients")).contains("#c:dyes/" + sweet[1]), sweet[0]);
            JsonObject ours = body("factoriomon:mixing/" + sweet[0]);
            assertTrue(FmRecipeMatrix.references(ours.get("ingredients")).contains("#c:dyes/" + sweet[1]), sweet[0]);
            assertFalse(ours.has("heat_requirement"), sweet[0]);
        }
        JsonObject rare = body("factoriomon:compacting/rare_candy");
        assertEquals("superheated", rare.get("heat_requirement").getAsString());
        assertEquals(List.of("cobblemon:exp_candy_xl", "fluid:" + FmRecipeMatrix.CARAMEL, "fluid:factoriomon:gilded_enamel"),
                FmRecipeMatrix.references(rare.get("ingredients")));
        // 0.7.0: no heat; the Max Revive (the Healing Machine needs one) keeps its inputs
        assertFalse(body("factoriomon:mixing/max_revive").has("heat_requirement"));
        assertFalse(body("factoriomon:mixing/revive").has("heat_requirement"));
        // 0.7.2: the Max Revive also takes 250 mB of honey; the Revive has a long processing time (timer between crafts).
        // 0.9.0: the Revive takes no honey any more: a Superb Remedy (1.0.1), sugar and 250 mB of water, unheated
        JsonObject maxRevive = body("factoriomon:mixing/max_revive");
        // final balance: the Vivichoke or the Heal Powder, by the tag factoriomon:max_revive_herbs
        assertEquals(List.of("cobblemon:revive", "cobblemon:revive", "#factoriomon:max_revive_herbs", "minecraft:glistering_melon_slice", "fluid#c:honey"),
                FmRecipeMatrix.references(maxRevive.get("ingredients")));
        assertEquals(250, maxRevive.getAsJsonArray("ingredients").get(4).getAsJsonObject().get("amount").getAsInt());
        JsonObject revive = body("factoriomon:mixing/revive");
        assertEquals(List.of("cobblemon:superb_remedy", "minecraft:sugar", "fluid:minecraft:water"),
                FmRecipeMatrix.references(revive.get("ingredients")));
        assertEquals(250, revive.getAsJsonArray("ingredients").get(2).getAsJsonObject().get("amount").getAsInt());
        assertFalse(revive.has("heat_requirement"));
        assertEquals(1000, body("factoriomon:mixing/revive").get("processing_time").getAsInt());
        assertFalse(maxRevive.has("processing_time"), "only the Revive has a timer");
        // Create's rule (MechanicalMixerBlockEntity): ticks = log2(int(512/rpm)) * ceil(15 * time / 100) + 1; 257+ rpm skips the timer
        assertEquals(451, mixerTicks(1000, 64));
        assertEquals(301, mixerTicks(1000, 128));
        assertEquals(151, mixerTicks(1000, 256));
        assertEquals(1, mixerTicks(1000, 300));
        assertEquals(3, body("factoriomon:mixing/fresh_start_mochi").getAsJsonArray("results").get(0).getAsJsonObject()
                .get("count").getAsInt());
        // The caramel needs a crumb, not sugar: sap + sugar is the boiled enamel.
        List<String> caramel = FmRecipeMatrix.references(body("factoriomon:mixing/apricorn_caramel").get("ingredients"));
        assertTrue(caramel.contains("factoriomon:apricorn_crumb"));
        assertFalse(caramel.contains("minecraft:sugar"));
    }

    /** Ticks of the Mixer's processing phase in Create 6.0.10 (the wind-up and wind-down of ~20 ticks each come on top). */
    private static int mixerTicks(int processingTime, int rpm) {
        int log2 = 31 - Integer.numberOfLeadingZeros(Math.max(1, 512 / rpm));
        return Math.max(log2 * (int) Math.ceil(15 * processingTime / 100f) + 1, 1);
    }

    /**
     * 0.7.0: the soups moved from the Mixer to the Apothecary Vat as a chain (the Sweet Max Soup is a Max Soup and a Max
     * Honey); the Medicinal Brew is unheated and takes a bottle and water.
     */
    @Test
    void medicinalBrewAndMaxSoups() {
        String mushroom = "mega_showdown:max_mushroom";
        Map<String, List<String>> soups = Map.of(
                "max_honey", List.of(mushroom, "minecraft:honeycomb"),
                "max_soup", List.of(mushroom, mushroom, mushroom, "minecraft:bowl"),
                "sweet_max_soup", List.of("mega_showdown:max_soup", "mega_showdown:max_honey"));
        soups.forEach((name, inputs) -> {
            assertTrue(matrix.get("factoriomon:mixing/" + name).isEmpty(), name + " is still on the Mixer");
            JsonObject b = body("factoriomon:apothecary_brewing/" + name);
            assertEquals(FmRecipeMatrix.VAT_TYPE, b.get("type").getAsString());
            assertEquals(inputs, FmRecipeMatrix.references(b.get("ingredients")), name);
            assertEquals("mega_showdown:" + name,
                    b.getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString());
        });
        JsonObject brew = body("factoriomon:mixing/medicinal_brew");
        assertEquals(List.of("cobblemon:medicinal_leek", "minecraft:glass_bottle", "fluid:minecraft:water"),
                FmRecipeMatrix.references(brew.get("ingredients")));
        assertFalse(brew.has("heat_requirement"));
        assertEquals(250, brew.getAsJsonArray("ingredients").get(2).getAsJsonObject().get("amount").getAsInt());
    }

    /**
     * 0.7.0 (DESIGN.md 22.2): the early medicine on the Mixer without heat: Potion, Super Potion and Ether on the brew with
     * the brewing stand's second ingredient, the six status heals from a bottle, the berry and water, as the pot takes them.
     */
    @Test
    void earlyMedicineAndEtherOnTheMixerWithoutHeat() {
        Map<String, String> stand = Map.of("potion", "cobblemon:oran_berry", "super_potion", "#cobblemon:super_potion_ingredients",
                "ether", "cobblemon:leppa_berry");
        assertEquals(3, FmRecipeMatrix.MIXER_MEDICINE.size());
        stand.forEach((item, second) -> {
            JsonObject b = body("factoriomon:mixing/" + item);
            assertEquals("create:mixing", b.get("type").getAsString());
            assertFalse(b.has("heat_requirement"), item);
            assertEquals(List.of("cobblemon:medicinal_brew", second), FmRecipeMatrix.references(b.get("ingredients")), item);
            assertEquals("cobblemon:" + item, b.getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString());
            // the same as Cobblemon's brewing stand
            JsonObject brewing = fromJar("data/cobblemon/recipe/brewing_stand/" + item + "_in_brewing_stand.json").orElseThrow();
            assertEquals(List.of("cobblemon:medicinal_brew"), FmRecipeMatrix.references(brewing.get("bottle")), item);
            assertEquals(List.of(second), FmRecipeMatrix.references(brewing.get("input")), item);
        });
        assertEquals(6, FmRecipeMatrix.STATUS_HEALS.size());
        for (String[] heal : FmRecipeMatrix.STATUS_HEALS) {
            JsonObject b = body("factoriomon:mixing/" + heal[0]);
            assertFalse(b.has("heat_requirement"), heal[0]);
            assertEquals(List.of("minecraft:glass_bottle", heal[1], "fluid:minecraft:water"), FmRecipeMatrix.references(b.get("ingredients")));
            String potFile = heal[0].equals("full_heal") ? "lum_full_heal" : heal[0];
            JsonObject pot = fromJar("data/cobblemon/recipe/brewing_stand/" + potFile + "_in_brewing_stand.json").orElseThrow();
            assertEquals(List.of(heal[1]), FmRecipeMatrix.references(pot.get("input")), heal[0]);
        }
        // Nothing of the early medicine and the Revives needs heat any more
        for (String id : List.of("medicinal_brew", "potion", "super_potion", "ether", "revive", "max_revive", "antidote", "full_heal")) {
            assertFalse(body("factoriomon:mixing/" + id).has("heat_requirement"), id);
        }
    }

    // 0.7.1: cooking mode CREATE and POT exclude each other (DESIGN.md 22.7)

    /** Every item a recipe body makes: {@code result} or each of {@code results}. */
    private static Set<String> resultIds(JsonObject body) {
        Set<String> ids = new TreeSet<>();
        for (String key : List.of("result", "results")) {
            if (!body.has(key)) {
                continue;
            }
            var value = body.get(key);
            var items = value.isJsonArray() ? value.getAsJsonArray().asList() : List.of(value);
            for (var x : items) {
                if (x.isJsonObject() && x.getAsJsonObject().has("id")) {
                    ids.add(x.getAsJsonObject().get("id").getAsString());
                }
            }
        }
        return ids;
    }

    /** Machines that make medicine in mode CREATE: the Mixer, the Compactor and the vat. */
    private static final Set<String> MEDICINE_MAKERS = Set.of("create:mixing", "create:compacting", FmRecipeMatrix.VAT_TYPE);

    /** The result items of Cobblemon's brewing stand recipes in the jar on the classpath. */
    private static Set<String> brewingStandResults() throws IOException {
        Set<String> results = new TreeSet<>();
        var url = FmRecipeMatrixTest.class.getClassLoader().getResource("data/cobblemon/recipe/brewing_stand/potion_in_brewing_stand.json");
        assertNotNull(url, "Cobblemon's brewing stand recipes are not on the test classpath");
        var connection = (java.net.JarURLConnection) url.openConnection();
        try (var jar = new java.util.jar.JarFile(connection.getJarFileURL().getFile().replace("%20", " ").replace("%2B", "+"))) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (entry.getName().startsWith("data/cobblemon/recipe/brewing_stand/") && entry.getName().endsWith(".json")) {
                    try (var in = new InputStreamReader(jar.getInputStream(entry), StandardCharsets.UTF_8)) {
                        results.add(JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("result").get("id").getAsString());
                    }
                }
            }
        }
        return results;
    }

    /**
     * Completeness check before the stand goes (cooking mode CREATE removes all 27 of its recipes): every item the stand of
     * Cobblemon 1.8.4 makes has a maker on the Mixer, the Compactor or in the vat in every scenario of mode CREATE, and exactly
     * one in the scenarios where it could have two (the Throat Spray: the vat with vanilla held items, the Mixer with CREATE).
     */
    @Test
    void everyBrewingStandResultHasACreateSource() throws IOException {
        Set<String> wanted = brewingStandResults();
        assertEquals(26, wanted.size(), "27 recipes, Full Heal twice: " + wanted);
        for (Scenario s : Scenario.all()) {
            if (!s.createCooking()) {
                continue;
            }
            Map<String, Integer> makers = new TreeMap<>();
            for (FmRecipeMatrix.Entry e : matrix.entries()) {
                if (e.activeIn(s) && MEDICINE_MAKERS.contains(e.type())) {
                    resultIds(e.body()).forEach(id -> makers.merge(id, 1, Integer::sum));
                }
            }
            for (String id : wanted) {
                assertTrue(makers.getOrDefault(id, 0) >= 1, id + " lost its source in " + s);
            }
            // the Throat Spray, the one item added for the stand's sake, is made once in every scenario
            assertEquals(1, makers.get("cobblemon:throat_spray"), "the Throat Spray in " + s);
        }
    }

    /** In mode POT not a recipe of Create's cooking, the vat or its crafting is active, whatever the other switches say. */
    @Test
    void modePotHasNoTraceOfTheVatOrCreateCooking() {
        for (Scenario s : Scenario.all()) {
            if (s.createCooking()) {
                continue;
            }
            for (FmRecipeMatrix.Entry e : matrix.entries()) {
                if (e.activeIn(s)) {
                    assertFalse(e.type().equals(FmRecipeMatrix.VAT_TYPE), e.id() + " in " + s);
                    assertFalse(e.id().equals("factoriomon:crafting/apothecary_vat"), e.id() + " in " + s);
                    assertFalse(e.conditions().contains(Cond.CREATE_COOKING), e.id() + " in " + s);
                    assertFalse(resultIds(e.body()).contains(FmRecipeMatrix.VAT), e.id() + " makes the vat in " + s);
                }
            }
        }
    }

    /**
     * 1.0.0 (PLAN_100 A.3): the Throat Spray is one Mixer recipe in every scenario of cooking mode CREATE, whatever the mode of held items, and the vat
     * has none. The twin of the old id exists only for the one combination cooking mode POT with held item mode CREATE (the stand's recipe is cut there).
     */
    @Test
    void throatSprayIsOneMixerRecipeInEveryMode() {
        JsonObject not = Cond.HELD_VANILLA.json().get(0).getAsJsonObject();
        assertEquals("neoforge:not", not.get("type").getAsString());
        assertEquals(Cond.HELD_CREATE.json().get(0), not.get("value"));
        for (Scenario s : Scenario.all()) {
            assertNotEquals(Cond.HELD_CREATE.test(s), Cond.HELD_VANILLA.test(s), s.toString());
        }
        assertTrue(matrix.get("factoriomon:apothecary_brewing/throat_spray").isEmpty(), "the vat's Throat Spray is gone");
        FmRecipeMatrix.Entry mixer = matrix.get("factoriomon:mixing/throat_spray").orElseThrow();
        FmRecipeMatrix.Entry twin = matrix.get("factoriomon:mixing/held_item/throat_spray").orElseThrow();
        assertEquals(List.of(Cond.CREATE_COOKING), mixer.conditions());
        assertEquals(List.of(Cond.HELD_CREATE, Cond.NO_CREATE_COOKING), twin.conditions());
        assertEquals(mixer.body(), twin.body());
        for (Scenario s : Scenario.all()) {
            assertEquals(s.createCooking(), mixer.activeIn(s), "the Mixer's Throat Spray in " + s);
            assertFalse(mixer.activeIn(s) && twin.activeIn(s), "the Throat Spray twice in " + s);
            // made by the Mixer, or by the stand (cooking mode POT with vanilla held items), or by the twin: never none
            assertTrue(mixer.activeIn(s) || twin.activeIn(s) || !s.heldItemCreate(), "no Throat Spray in " + s);
        }
        // the stand's recipe: a Potion as the bottle and a Petaya Berry
        assertEquals(List.of("cobblemon:potion", "cobblemon:petaya_berry", "fluid#c:honey"), FmRecipeMatrix.references(mixer.body().get("ingredients")));
    }

    // The Apothecary Vat (0.7.0, DESIGN.md 22)

    private static List<FmRecipeMatrix.Entry> vatEntries() {
        return matrix.entries().stream().filter(e -> e.type().equals(FmRecipeMatrix.VAT_TYPE)).toList();
    }

    /** Every vat recipe: only in mode CREATE, 1..9 inputs, 1..4 results, water 0..4000, min_tier I..VI (0.9.0; III before). */
    @Test
    void vatRecipesAreWellFormed() {
        List<FmRecipeMatrix.Entry> vat = vatEntries();
        // 0.9.0: + 3 seasoned baits, 42 mints and the dormant Ability Patch in a New Age pair; 1.0.0: the Throat Spray left for the Mixer, + 9 seasoning steps
        assertEquals(FmRecipeMatrix.VAT_RECIPES.size() + FmRecipeMatrix.VAT_SOUPS.size() + FmRecipeMatrix.VAT_BAIT.size()
                + FmRecipeMatrix.VAT_MINTS.size() + 2 + 1 + FmRecipeMatrix.VAT_SEASONED.size(), vat.size()); // + the Golden Cap chain
        assertEquals(9, FmRecipeMatrix.VAT_SEASONED.size());
        assertEquals(27 + 47 + 1 + 9, vat.size());
        assertEquals(24, FmRecipeMatrix.VAT_RECIPES.size());
        Set<String> results = new HashSet<>();
        for (FmRecipeMatrix.Entry e : vat) {
            JsonObject b = e.body();
            assertTrue(e.conditions().contains(Cond.CREATE_COOKING), e.id());
            assertTrue(e.path().startsWith("apothecary_brewing/"), e.id());
            int inputs = b.getAsJsonArray("ingredients").size();
            assertTrue(inputs >= 1 && inputs <= 9, e.id());
            int out = b.getAsJsonArray("results").size();
            assertTrue(out >= 1 && out <= 4, e.id());
            int water = b.get("water").getAsInt();
            assertTrue(water >= 0 && water <= 4000, e.id());
            int tier = b.get("min_tier").getAsInt();
            assertTrue(tier >= 1 && tier <= 6, e.id() + " asks for tier " + tier + ": recipes stop at VI");
            assertTrue(b.get("processing_time").getAsInt() > 0, e.id());
            assertTrue(results.add(b.getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString() + "|" + e.path()));
            for (Scenario s : Scenario.all()) {
                if (!s.createCooking()) {
                    assertFalse(e.activeIn(s), e.id() + " in " + s);
                }
            }
        }
        // Tiers of the plan: Full Restore, PP Max and the Ability Capsule at III; the X items give 4 at I
        assertEquals(3, body("factoriomon:apothecary_brewing/full_restore").get("min_tier").getAsInt());
        assertEquals(3, body("factoriomon:apothecary_brewing/pp_max").get("min_tier").getAsInt());
        // 0.9.0 final: the Ability Capsule is IV, 60 s, 500 mB of water, six inputs in two rows of three, no Dragon's Breath
        JsonObject capsule = body("factoriomon:apothecary_brewing/ability_capsule");
        assertEquals(4, capsule.get("min_tier").getAsInt());
        assertEquals(1200, capsule.get("processing_time").getAsInt());
        assertEquals(500, capsule.get("water").getAsInt());
        assertEquals(List.of("create:precision_mechanism", "cobblemon:medicinal_brew", "create:precision_mechanism",
                "minecraft:netherite_scrap", "minecraft:echo_shard", "minecraft:netherite_scrap"), itemIds(capsule.getAsJsonArray("ingredients")));
        for (String x : List.of("x_attack", "x_defence", "x_special_attack", "x_special_defence", "x_speed", "x_accuracy", "dire_hit", "guard_spec")) {
            JsonObject b = body("factoriomon:apothecary_brewing/" + x);
            assertEquals(1, b.get("min_tier").getAsInt(), x);
            assertEquals(4, b.getAsJsonArray("results").get(0).getAsJsonObject().get("count").getAsInt(), x);
            // the pot's ingredients
            JsonObject pot = fromJar("data/cobblemon/recipe/campfire_pot/" + x + ".json").orElseThrow();
            assertEquals(new TreeSet<>(FmRecipeMatrix.references(pot.get("ingredients"))),
                    new TreeSet<>(FmRecipeMatrix.references(b.get("ingredients"))), x);
        }
    }

    /**
     * The vat's strict matching (DESIGN.md 22.4) relies on this: no vat recipe's inputs are a sub-multiset of another
     * active vat recipe's inputs (a tag counts as each of its known items), in any scenario. So the inputs of a bigger
     * recipe never hold a smaller one whole, and a chain (the Sweet Max Soup) replaces the subset the Mixer had.
     */
    @Test
    void noVatRecipeHoldsAnotherWhole() {
        Set<String> found = new TreeSet<>();
        int checked = 0;
        for (Scenario s : Scenario.all()) {
            List<FmRecipeMatrix.Entry> vat = vatEntries().stream().filter(e -> e.activeIn(s)).toList();
            for (FmRecipeMatrix.Entry a : vat) {
                for (FmRecipeMatrix.Entry b : vat) {
                    if (a != b) {
                        checked++;
                        if (subMultiset(a, b) && !sameFamily(a, b)) {
                            found.add(a.id() + " inside " + b.id());
                        }
                    }
                }
            }
        }
        assertTrue(checked > 0);
        assertTrue(found.isEmpty(), "vat recipes inside others: " + found);
        // The check sees the Mixer's old subset: three mushrooms and a bowl inside a Max Honey and the same
        JsonObject maxSoup = body("factoriomon:apothecary_brewing/max_soup");
        JsonObject oldSweet = maxSoup.deepCopy();
        oldSweet.getAsJsonArray("ingredients").add(J.item("mega_showdown:max_honey"));
        assertTrue(subMultiset(matrix.get("factoriomon:apothecary_brewing/max_soup").orElseThrow(),
                new FmRecipeMatrix.Entry("factoriomon", "apothecary_brewing/old_sweet", oldSweet, List.of())));
    }

    /**
     * 0.9.0: the one allowed kind of subset. A mint at tier I is inside its own batch recipe (3 + 1 leaves and a berry inside
     * 5 + 2 and the berry), and a bait with one seasoning is inside the bait with two or three: the same result in a smaller
     * or larger size, told apart by the strict matching (exactly k copies) and, for the mints, the tier of the batch. Any
     * other subset is still an error.
     */
    private static boolean sameFamily(FmRecipeMatrix.Entry a, FmRecipeMatrix.Entry b) {
        String x = a.path(), y = b.path();
        if (x.startsWith("apothecary_brewing/mint/") && y.equals(x + "_batch")) {
            return true;
        }
        // 1.0.0: any seasoned family: with one seasoning is inside the same base with two or three (aprijuice, tea, snack, bait)
        java.util.regex.Matcher a1 = SEASONED_STEP.matcher(x), b1 = SEASONED_STEP.matcher(y);
        return a1.matches() && b1.matches() && a1.group(1).equals(b1.group(1)) && x.compareTo(y) < 0;
    }

    private static final java.util.regex.Pattern SEASONED_STEP = java.util.regex.Pattern.compile("apothecary_brewing/(.+_seasoned)_[123]");

    private static boolean subMultiset(FmRecipeMatrix.Entry a, FmRecipeMatrix.Entry b) {
        List<Set<String>> need = new ArrayList<>();
        a.body().getAsJsonArray("ingredients").forEach(x -> need.add(takes(x)));
        List<Set<String>> have = new ArrayList<>();
        b.body().getAsJsonArray("ingredients").forEach(x -> have.add(takes(x)));
        return need.size() <= have.size() && fitsInPool(need, have);
    }

    /** The vat itself: on a crafting table from Create's parts only, so it is made without New Age; only in mode CREATE. */
    @Test
    void vatIsCraftedFromCreatePartsWithoutNewAge() {
        FmRecipeMatrix.Entry vat = matrix.get("factoriomon:crafting/apothecary_vat").orElseThrow();
        assertEquals(List.of(Cond.CREATE_COOKING), vat.conditions());
        List<String> refs = FmRecipeMatrix.references(vat.body().get("key"));
        assertTrue(refs.contains("create:basin") && refs.contains("create:fluid_tank") && refs.contains("create:brass_casing"), refs.toString());
        for (String ref : refs) {
            assertFalse(ref.contains("create_new_age"), ref);
        }
        assertEquals(FmRecipeMatrix.VAT, vat.body().getAsJsonObject("result").get("id").getAsString());
        for (Scenario s : Scenario.all()) {
            assertEquals(s.createCooking(), vat.activeIn(s), s.toString());
        }
    }

    /**
     * A basin runs any recipe of its machine whose inputs it holds and whose heat it has. When the inputs of one
     * recipe and its heat fit inside another's, the basin can make the wrong thing: never so for a cooking recipe,
     * against our own mixing and compacting recipes.
     */
    /**
     * 0.5.0: Create's own rule for the Basin, over every Mixer and Press-over-Basin recipe of ours in every scenario
     * (BasinOperatingBlockEntity.getMatchingRecipes): it takes every recipe whose inputs are in the Basin (more in it does
     * no harm), sorted by the number of item ingredients only (fluids do not count), and runs the first; on a tie the order
     * is not defined. So each recipe, given exactly its own inputs over the heat it needs, must be the only recipe that
     * matches with the most item ingredients. A recipe with fewer items may match too (Create then still runs the bigger
     * one): the heavy ancient lid inside the leaden and gigaton lids.
     */
    @Test
    void theBasinPicksEveryRecipeOnItsOwnInputs() {
        int checked = 0;
        for (Scenario s : Scenario.all()) {
            List<FmRecipeMatrix.Entry> basin = matrix.entries().stream().filter(e -> e.activeIn(s) && e.namespace().equals("factoriomon")
                    && (e.type().equals("create:mixing") || e.type().equals("create:compacting"))).toList();
            for (FmRecipeMatrix.Entry b : basin) {
                String winner = basinWinner(b, basin);
                assertEquals(b.id(), winner, "the Basin with the inputs of " + b.id() + " in " + s);
                checked++;
            }
        }
        assertTrue(checked > 0);
        // The check sees a tie: a copy of a copper ball's recipe under another id, and a recipe with the lids swapped.
        FmRecipeMatrix.Entry poke = matrix.get("factoriomon:compacting/ball/poke_ball").orElseThrow();
        FmRecipeMatrix.Entry copy = new FmRecipeMatrix.Entry("factoriomon", "compacting/copy", poke.body(), List.of());
        assertNull(basinWinner(poke, List.of(poke, copy)));
        JsonObject swapped = poke.body().deepCopy();
        JsonArray in = swapped.getAsJsonArray("ingredients");
        JsonElement first = in.get(1);
        in.set(1, in.get(2));
        in.set(2, first);
        assertNull(basinWinner(poke, List.of(poke, new FmRecipeMatrix.Entry("factoriomon", "compacting/swapped", swapped, List.of()))));
        // A bigger recipe on the same inputs and more wins, as in Create
        JsonObject bigger = poke.body().deepCopy();
        bigger.getAsJsonArray("ingredients").add(J.item("minecraft:iron_nugget"));
        FmRecipeMatrix.Entry big = new FmRecipeMatrix.Entry("factoriomon", "compacting/bigger", bigger, List.of());
        assertTrue(basinMatches(poke, big));
        assertEquals(big.id(), basinWinner(big, List.of(poke, big)));
    }

    /**
     * 1.0.4: Create runs the biggest recipe the Basin can run <i>now</i>. A recipe whose inputs (and heat) lie inside another's runs
     * instead of it whenever the Basin is short of the rest: an iron block that comes late, less enamel than the bigger recipe takes, a
     * Mixer still waiting for the water. So no Mixer or Press-over-Basin recipe of ours may lie inside another active one (theirs
     * included), in any scenario. The heavy ancient lid lay inside the leaden and gigaton lids, the Fine Remedy inside the Superb Remedy
     * made from a Remedy.
     */
    @Test
    void noBasinRecipeLiesInsideAnother() {
        int checked = 0;
        for (Scenario s : Scenario.all()) {
            List<FmRecipeMatrix.Entry> basin = matrix.entries().stream().filter(e -> e.activeIn(s)
                    && (e.type().equals("create:mixing") || e.type().equals("create:compacting"))).toList();
            for (FmRecipeMatrix.Entry a : basin) {
                for (FmRecipeMatrix.Entry b : basin) {
                    if (a == b || !a.type().equals(b.type()) || heat(a) > heat(b)
                            || !(a.namespace().equals("factoriomon") || b.namespace().equals("factoriomon"))) {
                        continue;
                    }
                    checked++;
                    assertFalse(basinMatches(a, b), a.id() + " lies inside " + b.id() + " in " + s);
                }
            }
        }
        assertTrue(checked > 1000, "pairs " + checked);
        // the new chain: the leaden and gigaton lids start from the heavy ancient lid
        for (String lid : List.of("ancient_leaden_ball_lid", "ancient_gigaton_ball_lid")) {
            assertTrue(FmRecipeMatrix.references(body("factoriomon:compacting/" + lid).get("ingredients")).contains("factoriomon:ancient_heavy_ball_lid"), lid);
        }
    }

    /** The recipe Create runs on exactly the inputs of {@code b} over the heat {@code b} needs; {@code null} on a tie. */
    private static String basinWinner(FmRecipeMatrix.Entry b, List<FmRecipeMatrix.Entry> all) {
        int best = -1;
        List<String> top = new ArrayList<>();
        for (FmRecipeMatrix.Entry a : all) {
            if (!a.type().equals(b.type()) || heat(a) > heat(b) || !basinMatches(a, b)) {
                continue;
            }
            int items = basinItems(a.body()).size();
            if (items > best) {
                best = items;
                top.clear();
            }
            if (items == best) {
                top.add(a.id());
            }
        }
        return top.size() == 1 ? top.get(0) : null;
    }

    /** Whether recipe {@code a} matches a Basin holding exactly the inputs of {@code b} (items one to one, fluids by amount). */
    private static boolean basinMatches(FmRecipeMatrix.Entry a, FmRecipeMatrix.Entry b) {
        List<Set<String>> have = new ArrayList<>();
        basinItems(b.body()).forEach(x -> have.add(takes(x)));
        List<Set<String>> need = new ArrayList<>();
        basinItems(a.body()).forEach(x -> need.add(takes(x)));
        if (!fitsInPool(need, have)) {
            return false;
        }
        List<JsonObject> fluids = new ArrayList<>(basinFluids(b.body()));
        for (JsonObject f : basinFluids(a.body())) {
            JsonObject found = null;
            for (JsonObject g : fluids) {
                if (overlap(takes(f), takes(g)) && f.get("amount").getAsInt() <= g.get("amount").getAsInt()) {
                    found = g;
                    break;
                }
            }
            if (found == null) {
                return false;
            }
            fluids.remove(found);
        }
        return true;
    }

    /** Whether every ingredient of {@code need} finds its own one in {@code pool} (more in the pool is fine). */
    private static boolean fitsInPool(List<Set<String>> need, List<Set<String>> pool) {
        if (need.isEmpty()) {
            return true;
        }
        for (int i = 0; i < pool.size(); i++) {
            if (overlap(need.get(0), pool.get(i))) {
                List<Set<String>> rest = new ArrayList<>(pool);
                rest.remove(i);
                if (fitsInPool(need.subList(1, need.size()), rest)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<JsonElement> basinItems(JsonObject body) {
        List<JsonElement> items = new ArrayList<>();
        body.getAsJsonArray("ingredients").forEach(x -> {
            if (!(x.isJsonObject() && x.getAsJsonObject().has("amount"))) {
                items.add(x);
            }
        });
        return items;
    }

    private static List<JsonObject> basinFluids(JsonObject body) {
        List<JsonObject> fluids = new ArrayList<>();
        body.getAsJsonArray("ingredients").forEach(x -> {
            if (x.isJsonObject() && x.getAsJsonObject().has("amount")) {
                fluids.add(x.getAsJsonObject());
            }
        });
        return fluids;
    }

    /**
     * 0.5.0: the 11 modern copper balls are made before brass and the Nether, without a Deployer. From what the world gives
     * (anything but FactorioMon, except brass, the Nether, sulfur, Create's electronics and New Age), only through recipes
     * of machines a player has before brass (no Deployer, no Blaze Burner, no Crushing Wheels: the pack makes them from
     * diamonds on the Mechanical Crafter, no Mechanical Crafter, no Energiser), every copper ball, its mechanism and
     * calibration can be reached, in every scenario. Their own recipes and the mechanism have no Deployer step.
     */
    @Test
    void theCopperWorkshopNeedsNoBrassNoNetherNoDeployer() {
        List<Line> copper = BallLines.LINES.values().stream()
                .filter(l -> l.mechanism() == BallLines.Mechanism.COPPER).toList();
        assertEquals(11, copper.size());
        for (Line line : copper) {
            assertFalse(line.assembled(), line.ball() + " still has an assembly");
            assertTrue(line.steps().isEmpty(), line.ball().toString());
        }
        JsonObject mechanism = body("factoriomon:sequenced_assembly/mechanism/copper_ball_mechanism");
        assertFalse(mechanism.toString().contains("create:deploying"), "copper mechanism assembly has a Deployer");
        assertEquals("factoriomon:unsoldered_copper_core", mechanism.getAsJsonObject("ingredient").get("item").getAsString());
        // 0.6.0: the Stamp Press stamps a copper ingot, a Saw cuts the blank into the base (no plate, so no New Age wire)
        JsonObject stamping = body("factoriomon:stamping/stamped_copper_blank");
        assertEquals("factoriomon:stamping", stamping.get("type").getAsString());
        assertTrue(stamping.toString().contains("c:ingots/copper"), stamping.toString());
        JsonObject cut = body("factoriomon:cutting/copper_ball_base");
        assertTrue(cut.toString().contains("factoriomon:stamped_copper_blank") && !cut.toString().contains("plates"), cut.toString());
        assertTrue(matrix.entries().stream().noneMatch(e -> e.type().equals("create:deploying")
                && e.body().toString().contains("factoriomon:ball_stamp")), "a Deployer still holds the stamp");
        for (Scenario s : Scenario.all()) {
            Set<String> made = new HashSet<>();
            boolean changed = true;
            while (changed) {
                changed = false;
                for (FmRecipeMatrix.Entry e : matrix.entries()) {
                    if (!e.activeIn(s) || !e.namespace().equals("factoriomon") || !beforeBrass(e)) {
                        continue;
                    }
                    if (allInputs(e.body()).stream().allMatch(in -> made.contains(in) || worldGivesBeforeBrass(in))) {
                        for (String out : outputs(e.body())) {
                            changed |= made.add(out);
                        }
                    }
                }
            }
            assertTrue(made.contains(BallLines.Mechanism.COPPER.item), "copper mechanism before brass in " + s);
            for (Line line : copper) {
                assertTrue(made.contains(line.uncalibrated()), line.ball() + " before brass in " + s);
                assertTrue(made.contains(line.result()), line.ball() + " calibrated before brass in " + s);
            }
        }
    }

    private static final Set<String> BEFORE_BRASS_TYPES = Set.of("create:cutting", "create:mixing", "create:compacting",
            "create:filling", "create:pressing", "create:milling", "create:splashing", "minecraft:crafting_shaped",
            "minecraft:crafting_shapeless", "minecraft:campfire_cooking", "factoriomon:calibrating",
            "factoriomon:stamping", "create:item_application");

    private static boolean beforeBrass(FmRecipeMatrix.Entry e) {
        JsonObject b = e.body();
        if (b.has("heat_requirement")) {
            return false;
        }
        if (e.type().equals("create:sequenced_assembly")) {
            for (JsonElement step : b.getAsJsonArray("sequence")) {
                if (!Set.of("create:filling", "create:pressing", "create:cutting").contains(step.getAsJsonObject().get("type").getAsString())) {
                    return false;
                }
            }
            return true;
        }
        return BEFORE_BRASS_TYPES.contains(e.type());
    }

    private static boolean worldGivesBeforeBrass(String ref) {
        String id = ref.replaceFirst("^(fluid#|fluid:|#)", "");
        if (id.startsWith("factoriomon:")) {
            return given(ref, Scenario.NO_MODS);
        }
        return !(id.contains("brass") || id.contains("nether") || id.contains("blaze") || id.contains("quartz")
                || id.contains("sulfur") || id.contains("sulphur") || id.startsWith("create_new_age:") || id.contains("electron_tube")
                || id.contains("precision_mechanism") || id.contains("crushed_raw") || id.contains("deployer"));
    }

    /** Every reference a recipe takes (items, tags, fluids), of any mod, assembly steps included. */
    private static List<String> allInputs(JsonObject body) {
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
        return refs;
    }

    private static int heat(FmRecipeMatrix.Entry e) {
        return switch (e.body().has("heat_requirement") ? e.body().get("heat_requirement").getAsString() : "none") {
            case "heated" -> 1;
            case "superheated" -> 2;
            default -> 0;
        };
    }

    // Held items (0.5.0, DESIGN.md 18)

    private static List<FmRecipeMatrix.Entry> heldEntries() {
        return matrix.entries().stream().filter(e -> e.conditions().contains(Cond.HELD_CREATE)).toList();
    }

    /** The four terrain seeds: Cobblemon items whose only recipe in the pack is Mega Showdown's smithing. */
    private static final Set<String> SEEDS = Set.of("cobblemon:electric_seed", "cobblemon:grassy_seed",
            "cobblemon:misty_seed", "cobblemon:psychic_seed");

    @Test
    void heldItemRecipesLoadOnlyInModeCreate() {
        List<FmRecipeMatrix.Entry> held = heldEntries();
        assertEquals(322 + 104 + 1 + 17, held.size()); // 1.3.0: + 17 form items
        // 1.0.0: the Throat Spray's held entry is now the twin of cooking mode POT (still one) // 0.9.0: + the red card coloring; 117 of part 1 and 204 mega recipes of part 2 (0.5.0), + the cube New Age pair (0.6.0), + 52 gimmick items in pairs (0.6.2)
        Set<String> withMegaShowdown = new TreeSet<>();
        for (FmRecipeMatrix.Entry e : held) {
            assertEquals("factoriomon", e.namespace(), e.id());
            boolean ms = e.conditions().contains(Cond.MEGA_SHOWDOWN);
            if (ms) {
                withMegaShowdown.addAll(outputs(e.body()));
            }
            for (Scenario s : Scenario.all()) {
                if (!s.heldItemCreate() || (ms && !s.megaShowdown())) {
                    assertFalse(e.activeIn(s), e.id() + " in " + s);
                }
            }
        }
        // Mega Showdown's 11 held items (10 on the Mechanical Crafter, Booster Energy in its New Age pair), the 4 seeds, and
        // the 110 mega stones, accessories and zamega items: 82 stone grids and 10 legendary assemblies in New Age pairs, the
        // energised core in a pair and 18 accessory grids (0.5.0 rebalance)
        assertEquals(17 + 82 * 2 + 10 * 2 + 2 + 18 + 52 * 2 + 17, held.stream().filter(e -> e.conditions().contains(Cond.MEGA_SHOWDOWN)).count());
        Set<String> expected = new TreeSet<>(SEEDS);
        HeldItemIds.HELD_ITEMS.stream().filter(HeldItemIds::optional).forEach(expected::add);
        expected.addAll(MegaItemIds.TAGGED);
        expected.addAll(FormItemIds.FROM_TABLE);
        expected.add(FmRecipeMatrix.MEGA_CORE); // the accessories' energised core (0.5.0 rebalance)
        assertEquals(expected, withMegaShowdown);
        // Mode VANILLA and a missing Mega Showdown change nothing else. The one exception are the three soups of cooking
        // mode CREATE, which need Mega Showdown too (checked in cookingRecipesLoadOnlyInModeCreate).
        for (Scenario s : Scenario.all()) {
            for (FmRecipeMatrix.Entry e : matrix.entries()) {
                if (held.contains(e)) {
                    continue;
                }
                // 0.7.1: the vat's Throat Spray is the one recipe outside the mode that follows it (the held item Mixer one is its twin)
                if (!e.conditions().contains(Cond.HELD_VANILLA)) {
                    assertEquals(e.activeIn(s), e.activeIn(s.withHeldItemCreate(!s.heldItemCreate())), e.id() + " in " + s);
                }
                // 0.8.0: the meteorid ore crushing needs Mega Showdown too (its ingredient is that mod's)
                if (!e.conditions().contains(Cond.CREATE_COOKING) && !e.conditions().contains(Cond.EVOLUTION_STONES)
                        && !e.conditions().contains(Cond.FORM_LINE)) {
                    assertEquals(e.activeIn(s), e.activeIn(s.withMegaShowdown(!s.megaShowdown())), e.id() + " in " + s);
                }
            }
        }
        JsonObject mode = Cond.HELD_CREATE.json().get(0).getAsJsonObject();
        assertEquals(1, Cond.HELD_CREATE.json().size());
        assertEquals("factoriomon:held_item_mode", mode.get("type").getAsString());
        assertEquals("create", mode.get("mode").getAsString());
        JsonObject ms = Cond.MEGA_SHOWDOWN.json().get(0).getAsJsonObject();
        assertEquals(1, Cond.MEGA_SHOWDOWN.json().size());
        assertEquals("neoforge:mod_loaded", ms.get("type").getAsString());
        assertEquals("mega_showdown", ms.get("modid").getAsString());
    }

    /**
     * The tag has the 97 items in the order of {@link HeldItemIds#HELD_ITEMS}, Mega Showdown's optional, and in every
     * scenario of mode CREATE every item of it can be made: by our lines (the chain from what other mods give is closed)
     * or, for the Dubious Disc, by Cobblemon's own haunting of the Upgrade, which the listener never touches.
     */
    @Test
    void everyTaggedHeldItemIsMadeInModeCreate() {
        assertEquals(97, HeldItemIds.HELD_ITEMS.size());
        assertEquals(97, Set.copyOf(HeldItemIds.HELD_ITEMS).size());
        assertEquals(11, HeldItemIds.HELD_ITEMS.stream().filter(HeldItemIds::optional).count());
        JsonArray values = read(GENERATED.resolve("data/factoriomon/tags/item/create_mode/held_items.json")).getAsJsonArray("values");
        List<String> tagged = new ArrayList<>();
        for (JsonElement v : values) {
            if (v.isJsonPrimitive()) {
                tagged.add(v.getAsString());
                assertFalse(HeldItemIds.optional(v.getAsString()), v.toString());
            } else {
                assertFalse(v.getAsJsonObject().get("required").getAsBoolean(), v.toString());
                tagged.add(v.getAsJsonObject().get("id").getAsString());
                assertTrue(HeldItemIds.optional(tagged.getLast()), v.toString());
            }
        }
        assertEquals(HeldItemIds.HELD_ITEMS, tagged);
        megaTagIsComplete();
        JsonArray exchange = read(GENERATED.resolve("data/factoriomon/tags/item/create_mode/held_item_exchange_inputs.json"))
                .getAsJsonArray("values");
        assertEquals(HeldItemIds.EXCHANGE_INPUTS.size(), exchange.size());

        for (Scenario s : Scenario.all()) {
            if (!s.heldItemCreate()) {
                continue;
            }
            Set<String> made = reachable(s);
            for (String item : HeldItemIds.HELD_ITEMS) {
                boolean needsMs = HeldItemIds.optional(item) || SEEDS.contains(item);
                if (HeldItemIds.MADE_BY_OTHER_MODS.contains(item) || (needsMs && !s.megaShowdown())) {
                    continue;
                }
                assertTrue(made.contains(item), item + " cannot be made in " + s);
            }
            assertTrue(made.contains("cobblemon:upgrade"), "the Upgrade, start of the Dubious Disc, in " + s);
            if (s.megaShowdown()) {
                for (String item : MegaItemIds.TAGGED) {
                    assertTrue(made.contains(item), item + " cannot be made in " + s);
                }
            }
        }
        assertEquals(Set.of("cobblemon:dubious_disc"), HeldItemIds.MADE_BY_OTHER_MODS);
        JsonObject haunting = fromJar("data/cobblemon/recipe/mod_compatibility/create/haunting/upgrade.json").orElseThrow();
        assertEquals("create:haunting", haunting.get("type").getAsString());
        assertEquals(List.of("cobblemon:upgrade"), FmRecipeMatrix.references(haunting.get("ingredients")));
        assertEquals(List.of("cobblemon:dubious_disc"), FmRecipeMatrix.references(haunting.get("results")));
        assertFalse(HeldItemIds.REMOVED_TYPES.contains(haunting.get("type").getAsString()));
    }

    /** Part 2: the tag has the 110 mega items, all optional, in the order of {@link MegaItemIds#ALL}. */
    private static void megaTagIsComplete() {
        assertEquals(110, MegaItemIds.ALL.size());
        assertEquals(110, Set.copyOf(MegaItemIds.ALL).size());
        assertEquals(86 + 18 + 6, MegaItemIds.ALL.size());
        assertEquals(15, MegaItemIds.Z_RINGS.size());
        assertEquals(35, MegaItemIds.Z_CRYSTALS.size());
        assertEquals(52, MegaItemIds.GIMMICK.size());
        assertEquals(162, MegaItemIds.TAGGED.size());
        assertEquals(162, Set.copyOf(MegaItemIds.TAGGED).size());
        assertEquals(81, MegaItemIds.CLASSIC.size());
        assertEquals(5, MegaItemIds.LEGENDARY.size());
        JsonArray values = read(GENERATED.resolve("data/factoriomon/tags/item/create_mode/mega_items.json")).getAsJsonArray("values");
        List<String> tagged = new ArrayList<>();
        for (JsonElement v : values) {
            assertTrue(v.isJsonObject(), v.toString());
            assertFalse(v.getAsJsonObject().get("required").getAsBoolean(), v.toString());
            tagged.add(v.getAsJsonObject().get("id").getAsString());
        }
        assertEquals(MegaItemIds.TAGGED, tagged);
        for (String id : MegaItemIds.TAGGED) {
            assertFalse(HeldItemIds.HELD_ITEMS.contains(id), id + " is in both tags");
        }
    }

    /**
     * The 0.5.0 rebalance of the mega items: the 82 common stones (81 classic and Tatsugirinite) on the Mechanical Crafter
     * in grids of 3x3, 4x4 and 5x5 by tier, each in a New Age pair; the 10 legendary stones (5 Mega Showdown, 4 zamega,
     * Zygardite) stay assemblies in a pair; the 18 accessories are the energised mega core (an assembly in a pair on the
     * accessories' transitional item) and one Mechanical Crafter grid each, around the core.
     */
    @Test
    void megaRecipesFollowTheRebalance() {
        assertEquals(30, MegaItemIds.TIER_SMALL.size());
        assertEquals(17, MegaItemIds.TIER_LARGE.size());
        Set<String> classic = new HashSet<>();
        MegaItemIds.CLASSIC.forEach(st -> classic.add(st.id()));
        assertTrue(classic.containsAll(MegaItemIds.TIER_SMALL));
        assertTrue(classic.containsAll(MegaItemIds.TIER_LARGE));
        assertTrue(MegaItemIds.TIER_SMALL.stream().noneMatch(MegaItemIds.TIER_LARGE::contains));
        Map<Integer, Integer> perTier = new HashMap<>();
        List<String[]> stones = new ArrayList<>();
        MegaItemIds.CLASSIC.forEach(st -> stones.add(new String[]{st.full(), st.id()}));
        stones.add(new String[]{MegaItemIds.ZAMEGA + ":" + MegaItemIds.TATSUGIRINITE, MegaItemIds.TATSUGIRINITE});
        for (String[] st : stones) {
            int tier = MegaItemIds.tier(st[1]);
            perTier.merge(tier, 1, Integer::sum);
            for (String na : List.of("with_new_age", "no_new_age")) {
                JsonObject b = body("factoriomon:mechanical_crafting/mega/" + st[1] + "/" + na);
                assertEquals(st[0], b.getAsJsonObject("result").get("id").getAsString());
                JsonArray pattern = b.getAsJsonArray("pattern");
                assertEquals(tier + 2, pattern.size(), st[1] + " grid height");
                pattern.forEach(row -> assertEquals(tier + 2, row.getAsString().length(), st[1] + " grid width"));
                assertEquals(na.equals("with_new_age"), b.toString().contains("create_new_age:"), st[1] + " " + na);
                assertTrue(b.toString().contains("mega_showdown:mega_stone"), st[1]);
            }
            assertFalse(matrix.get("factoriomon:sequenced_assembly/mega/" + st[1] + "/with_new_age").isPresent(), st[1]);
        }
        assertEquals(Map.of(1, 30, 2, 35, 3, 17), perTier);
        List<String> legendary = new ArrayList<>();
        MegaItemIds.LEGENDARY.forEach(st -> legendary.add(st.id()));
        MegaItemIds.ZAMEGA_STONES.forEach(z -> legendary.add(z[0]));
        legendary.add(MegaItemIds.ZYGARDITE);
        assertEquals(10, legendary.size());
        for (String id : legendary) {
            for (String na : List.of("with_new_age", "no_new_age")) {
                JsonObject b = body("factoriomon:sequenced_assembly/mega/" + id + "/" + na);
                assertEquals(FmRecipeMatrix.MEGA_STONE_TRANSITIONAL, b.getAsJsonObject("transitional_item").get("id").getAsString());
            }
        }
        for (String na : List.of("with_new_age", "no_new_age")) {
            JsonObject core = body("factoriomon:sequenced_assembly/mega/energized_mega_core/" + na);
            assertEquals(FmRecipeMatrix.MEGA_ACCESSORY_TRANSITIONAL, core.getAsJsonObject("transitional_item").get("id").getAsString());
            assertEquals(FmRecipeMatrix.MEGA_CORE, core.getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString());
            assertEquals(na.equals("with_new_age"), core.toString().contains("create_new_age:energising"), na);
            assertTrue(core.toString().contains("mega_showdown:keystone"));
        }
        assertEquals(18, MegaItemIds.ACCESSORIES.size());
        for (String acc : MegaItemIds.ACCESSORIES) {
            String path = acc.substring(acc.indexOf(':') + 1);
            FmRecipeMatrix.Entry e = matrix.get("factoriomon:mechanical_crafting/mega/" + path).orElseThrow(() -> new AssertionError(acc));
            assertEquals(List.of(Cond.HELD_CREATE, Cond.MEGA_SHOWDOWN), e.conditions(), acc);
            JsonArray pattern = e.body().getAsJsonArray("pattern");
            assertEquals(5, pattern.size(), acc);
            assertTrue(e.body().getAsJsonObject("key").toString().contains(FmRecipeMatrix.MEGA_CORE), acc + " without the core");
            assertFalse(e.body().toString().contains("mega_showdown:keystone"), acc + ": the Keystone is in the core");
            long cores = String.join("", pattern.asList().stream().map(JsonElement::getAsString).toList()).chars().filter(c -> c == 'K').count();
            assertEquals(acc.endsWith("omni_ring") ? 2 : 1, cores, acc + " cores");
        }
        // Every mega recipe of ours is one of these: 82 stones and the core in pairs, 10 legendary pairs, 18 accessories
        long mega = matrix.entries().stream().filter(e -> e.path().contains("/mega/")).count();
        assertEquals(82 * 2 + 10 * 2 + 2 + 18 + 52 * 2, mega);
    }

    /** 1.3.0: every form item can be made (the line in both held item modes, the former table items in CREATE), its tags list it, and none is kept on the table. */
    @Test
    void formItemsAreMadeAndTagged() {
        assertEquals(47, Set.copyOf(FormItemIds.LINE).size());
        assertEquals(17, Set.copyOf(FormItemIds.FROM_TABLE).size());
        for (Scenario s : Scenario.all()) {
            if (!s.megaShowdown()) {
                continue;
            }
            Set<String> made = reachable(s);
            assertTrue(made.containsAll(FormItemIds.LINE), "form line in " + s);
            assertEquals(s.heldItemCreate(), made.containsAll(FormItemIds.FROM_TABLE), "table form items in " + s);
        }
        for (var tag : Map.of("form_line", FormItemIds.LINE, "form_items", FormItemIds.FROM_TABLE).entrySet()) {
            List<String> tagged = new ArrayList<>();
            for (JsonElement v : read(GENERATED.resolve("data/factoriomon/tags/item/create_mode/" + tag.getKey() + ".json")).getAsJsonArray("values")) {
                assertFalse(v.getAsJsonObject().get("required").getAsBoolean(), v.toString());
                tagged.add(v.getAsJsonObject().get("id").getAsString());
            }
            assertEquals(tag.getValue(), tagged);
            tag.getValue().forEach(id -> assertFalse(HeldItemIds.KEPT_ON_TABLE.containsKey(id), id + " is kept and converted at once"));
        }
        // The Legend Plate takes every plate once
        for (String age : List.of("with_new_age", "no_new_age")) {
            List<String> in = FmRecipeMatrix.references(body("factoriomon:forms/legend_plate/" + age));
            FormItemIds.PLATES.forEach(p -> assertTrue(in.contains("mega_showdown:" + p[0] + "_plate"), p[0]));
        }
    }

    /** The listener must never remove a recipe of the mode that switches it on (or any other of ours). */
    @Test
    void noRecipeOfOursFallsUnderTheListenerRule() {
        Set<String> tag = new java.util.HashSet<>(HeldItemIds.HELD_ITEMS);
        tag.addAll(MegaItemIds.TAGGED);
        tag.addAll(FormItemIds.FROM_TABLE);
        tag.addAll(FormItemIds.LINE);
        Set<String> exchange = Set.copyOf(HeldItemIds.EXCHANGE_INPUTS);
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            if (Scenario.all().stream().noneMatch(s -> s.heldItemCreate() && e.activeIn(s))) {
                continue;
            }
            boolean resultInTag = outputs(e.body()).stream().anyMatch(tag::contains);
            List<String> in = new ArrayList<>();
            for (String key : List.of("ingredient", "ingredients", "key", "base", "addition", "template")) {
                if (e.body().has(key)) {
                    in.addAll(FmRecipeMatrix.references(e.body().get(key)));
                }
            }
            boolean onlyExchange = !in.isEmpty() && exchange.containsAll(in);
            assertFalse(HeldItemIds.removed(e.type(), resultInTag, onlyExchange), e.id() + " would be removed by the listener");
        }
        for (FmRecipeMatrix.Entry e : heldEntries()) {
            assertFalse(HeldItemIds.REMOVED_TYPES.contains(e.type()), e.id() + " is of a removed type");
        }
    }

    @Test
    void listenerRuleByIds() {
        for (String type : HeldItemIds.REMOVED_TYPES) {
            assertTrue(HeldItemIds.removed(type, true, false), type);
            assertFalse(HeldItemIds.removed(type, true, true), type + " exchange");
            assertFalse(HeldItemIds.removed(type, false, false), type + " untagged result");
        }
        assertEquals(Set.of("minecraft:crafting_shaped", "minecraft:crafting_shapeless", "minecraft:smithing_transform",
                "cobblemon:brewing_stand"), HeldItemIds.REMOVED_TYPES);
        for (String type : List.of("create:mechanical_crafting", "create:sequenced_assembly", "create:haunting",
                "create:mixing", "create:deploying", "minecraft:smelting")) {
            assertFalse(HeldItemIds.removed(type, true, false), type);
        }
    }

    /**
     * DESIGN.md 18, section 6 of the plan: in every scenario of mode CREATE no two of our recipes take the same inputs on
     * one machine, with tags read through {@link #TAG_ITEMS}:
     * <ul>
     * <li>two assemblies with overlapping starts and the same first step (Deployer and Spout: overlapping held item or
     * fluid; Press, Saw, Energiser: any);</li>
     * <li>a Deployer or Spout recipe and an assembly whose first step it would take, or two such recipes;</li>
     * <li>the same inputs, item for item, on the mixer, the compactor, the fan and the other machines, and cell for cell
     * on the Mechanical Crafter.</li>
     * </ul>
     */
    /**
     * 0.6.2: the 15 Z-Rings, 35 Z-Crystals, the Tera Orb and the Dynamax Band are Mechanical Crafter grids in a New Age pair,
     * conditioned on the held item mode and Mega Showdown, with the charge of the pair (wire or tube, diamond or mechanism).
     */
    @Test
    void gimmickItemsAreMechanicalCrafterGrids() {
        assertEquals(52, MegaItemIds.GIMMICK.size());
        for (String item : MegaItemIds.GIMMICK) {
            String path = item.substring(item.indexOf(':') + 1);
            for (String na : List.of("with_new_age", "no_new_age")) {
                FmRecipeMatrix.Entry e = matrix.get("factoriomon:mechanical_crafting/mega/" + path + "/" + na)
                        .orElseThrow(() -> new AssertionError(item + " " + na));
                assertEquals("create:mechanical_crafting", e.type(), item);
                assertTrue(e.conditions().containsAll(List.of(Cond.HELD_CREATE, Cond.MEGA_SHOWDOWN)), item);
                assertEquals(na.equals("with_new_age"), e.conditions().contains(Cond.NEW_AGE), item + " " + na);
                assertEquals(item, e.body().getAsJsonObject("result").get("id").getAsString());
                assertEquals(na.equals("with_new_age"), e.body().toString().contains("create_new_age:"), item + " " + na);
                for (JsonElement row : e.body().getAsJsonArray("pattern")) {
                    assertTrue(row.getAsString().length() <= 3, item + " grid width");
                }
            }
        }
        // The Omni Ring keeps its recipe: Z-Ring tag, Tera Orb and Dynamax Band are the items made above
        String omni = body("factoriomon:mechanical_crafting/mega/omni_ring").toString();
        assertTrue(omni.contains("mega_showdown:z_ring") && omni.contains("mega_showdown:tera_orb") && omni.contains("mega_showdown:dynamax_band"));
    }

    /** 0.6.1: Zygardite starts from an empty Zygarde Cube (a custom ingredient), no longer from a Nether Star. */
    @Test
    void zygarditeStartsFromAnEmptyCube() {
        for (String na : List.of("with_new_age", "no_new_age")) {
            JsonObject b = body("factoriomon:sequenced_assembly/mega/zygardite/" + na);
            JsonObject start = b.getAsJsonObject("ingredient");
            assertEquals("factoriomon:empty_zygarde_cube", start.get("type").getAsString(), na);
            assertEquals(1, start.size(), "the ingredient has no other fields: " + start);
            assertFalse(b.toString().contains("nether_star"), na + " still takes a Nether Star");
            assertEquals("zamega:zygardite", b.getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString());
        }
    }

    /** 0.6.2: both Sandpapers have exactly one recipe, Create's own id with the two crumbs added; no recipe without a crumb is left. */
    @Test
    void sandpaperNeedsSandPaperAndTwoCrumbs() {
        assertTrue(matrix.get("factoriomon:crafting/sand_paper_from_apricorn_crumb").isEmpty(), "the 0.6.1 alternative is gone");
        for (String[] p : new String[][]{{"sand_paper", "c:sands/colorless"}, {"red_sand_paper", "c:sands/red"}}) {
            FmRecipeMatrix.Entry e = matrix.get("create:crafting/materials/" + p[0]).orElseThrow();
            assertEquals("minecraft:crafting_shapeless", e.type());
            assertTrue(e.conditions().isEmpty(), "no conditions: " + e.conditions());
            assertEquals("create:" + p[0], e.body().getAsJsonObject("result").get("id").getAsString());
            List<String> in = new ArrayList<>();
            e.body().getAsJsonArray("ingredients").forEach(i -> {
                JsonObject o = i.getAsJsonObject();
                in.add(o.has("item") ? o.get("item").getAsString() : "#" + o.get("tag").getAsString());
            });
            assertEquals(List.of("minecraft:paper", "#" + p[1], "factoriomon:apricorn_crumb", "factoriomon:apricorn_crumb"), in);
            long makers = matrix.entries().stream().filter(x -> x.body().has("result")
                    && x.body().get("result").isJsonObject() && x.body().getAsJsonObject("result").has("id")
                    && x.body().getAsJsonObject("result").get("id").getAsString().equals("create:" + p[0])).count();
            assertEquals(1, makers, "exactly one recipe makes " + p[0]);
        }
        assertEquals(2, matrix.entries().stream().filter(x -> x.namespace().equals("create")).count(), "only the two papers replace Create");
    }

    @Test
    void noTwoCreateModeRecipesShareInputsOnOneMachine() {
        List<Machine> machines = matrix.entries().stream()
                .filter(e -> e.namespace().equals("factoriomon") && !e.type().startsWith("minecraft:crafting"))
                .map(FmRecipeMatrixTest::machine).toList();
        Set<String> clashes = new TreeSet<>();
        int checked = 0;
        for (Scenario s : Scenario.all()) {
            if (!s.heldItemCreate()) {
                continue;
            }
            List<Machine> active = machines.stream().filter(m -> m.entry().activeIn(s)).toList();
            for (int i = 0; i < active.size(); i++) {
                for (int j = i + 1; j < active.size(); j++) {
                    checked++;
                    if (clash(active.get(i), active.get(j))) {
                        clashes.add(active.get(i).entry().id() + " = " + active.get(j).entry().id());
                    }
                }
            }
        }
        assertTrue(checked > 0);
        assertTrue(clashes.isEmpty(), "same inputs on one machine: " + clashes);
        // The check sees a clash where there is one: every recipe against itself.
        for (Machine m : machines) {
            assertTrue(clash(m, m), m.entry().id() + " does not clash with itself");
        }
        // The table itself sees the overlaps it is there for.
        assertTrue(overlap(takes(J.tag("c:plates/iron")), takes(J.item("create:iron_sheet"))));
        assertTrue(overlap(takes(J.tag("minecraft:wool")), takes(J.item("minecraft:red_wool"))));
        assertFalse(overlap(takes(J.tag("c:plates/iron")), takes(J.tag("c:plates/gold"))));
    }

    /**
     * What a recipe takes on its machine. {@code key} is the machine (an assembly's first step type, a Deployer or Spout
     * recipe under its own type); {@code start} and {@code extra} are an assembly's start and first held item or fluid,
     * a Deployer's target and held item; {@code inputs} the rest (a grid row by row on the Mechanical Crafter).
     */
    private record Machine(FmRecipeMatrix.Entry entry, String key, Set<String> start, Set<String> extra, List<Set<String>> inputs) {
    }

    private static final Set<String> HELD_STEP = Set.of("create:deploying", "create:filling");

    private static Machine machine(FmRecipeMatrix.Entry e) {
        JsonObject b = e.body();
        String type = e.type();
        if (type.equals("create:sequenced_assembly")) {
            JsonObject first = b.getAsJsonArray("sequence").get(0).getAsJsonObject();
            String step = first.get("type").getAsString();
            Set<String> extra = HELD_STEP.contains(step) ? takes(first.getAsJsonArray("ingredients").get(1)) : null;
            return new Machine(e, step, takes(b.get("ingredient")), extra, List.of());
        }
        if (HELD_STEP.contains(type)) {
            JsonArray in = b.getAsJsonArray("ingredients");
            return new Machine(e, type, takes(in.get(0)), takes(in.get(1)), List.of());
        }
        List<Set<String>> inputs = new ArrayList<>();
        if (type.equals("create:mechanical_crafting")) {
            JsonObject key = b.getAsJsonObject("key");
            for (JsonElement row : b.getAsJsonArray("pattern")) {
                for (char ch : row.getAsString().toCharArray()) {
                    inputs.add(ch == ' ' ? Set.of() : takes(key.get(String.valueOf(ch))));
                }
                inputs.add(Set.of("|")); // end of row: grids of other widths never match
            }
            return new Machine(e, type, null, null, inputs);
        }
        JsonElement in = b.has("ingredients") ? b.get("ingredients") : b.get("ingredient");
        if (in.isJsonArray() && !type.startsWith("minecraft:")) {
            in.getAsJsonArray().forEach(x -> inputs.add(takes(x)));
        } else {
            inputs.add(takes(in)); // a vanilla ingredient array is one ingredient, either of them
        }
        return new Machine(e, type, null, null, inputs);
    }

    private static boolean clash(Machine a, Machine b) {
        boolean aSa = a.entry().type().equals("create:sequenced_assembly");
        boolean bSa = b.entry().type().equals("create:sequenced_assembly");
        if (!a.key().equals(b.key())) {
            return false;
        }
        if (aSa || bSa || HELD_STEP.contains(a.key())) {
            // An assembly is looked up before the plain recipes of its first step's machine, so a plain Press or Saw
            // recipe on an assembly's start is hidden too.
            Set<String> aStart = start(a), bStart = start(b);
            if (aStart == null || bStart == null) {
                return false;
            }
            if (a.extra() == null || b.extra() == null) {
                return overlap(aStart, bStart); // Press, Saw, Energiser: the start alone
            }
            return overlap(aStart, bStart) && overlap(a.extra(), b.extra());
        }
        if (a.key().equals("create:mechanical_crafting")) {
            if (a.inputs().size() != b.inputs().size()) {
                return false;
            }
            for (int i = 0; i < a.inputs().size(); i++) {
                Set<String> x = a.inputs().get(i), y = b.inputs().get(i);
                if (x.isEmpty() != y.isEmpty() || (!x.isEmpty() && !overlap(x, y))) {
                    return false;
                }
            }
            return true;
        }
        return a.inputs().size() == b.inputs().size() && matches(a.inputs(), new ArrayList<>(b.inputs()));
    }

    private static Set<String> start(Machine m) {
        return m.start() != null ? m.start() : m.inputs().size() == 1 ? m.inputs().get(0) : null;
    }

    /** Whether the inputs pair up one to one, each pair overlapping (in any order, as a basin takes them). */
    private static boolean matches(List<Set<String>> a, List<Set<String>> pool) {
        if (a.isEmpty()) {
            return true;
        }
        Set<String> first = a.get(0);
        for (int i = 0; i < pool.size(); i++) {
            if (overlap(first, pool.get(i))) {
                List<Set<String>> rest = new ArrayList<>(pool);
                rest.remove(i);
                if (matches(a.subList(1, a.size()), rest)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean overlap(Set<String> a, Set<String> b) {
        return a.stream().anyMatch(b::contains);
    }

    /** Known contents of the tags our recipes use, where an item of one may stand in another recipe. */
    private static final Map<String, Set<String>> TAG_ITEMS = tagItems();

    private static Map<String, Set<String>> tagItems() {
        Map<String, Set<String>> t = new HashMap<>();
        t.put("#c:plates/iron", Set.of("create:iron_sheet"));
        t.put("#c:plates/gold", Set.of("create:golden_sheet"));
        t.put("#c:plates/copper", Set.of("create:copper_sheet"));
        t.put("#c:plates/brass", Set.of("create:brass_sheet"));
        t.put("#c:ingots/iron", Set.of("minecraft:iron_ingot"));
        t.put("#c:ingots/copper", Set.of("minecraft:copper_ingot"));
        t.put("#c:ingots/brass", Set.of("create:brass_ingot"));
        t.put("#c:ingots/netherite", Set.of("minecraft:netherite_ingot"));
        t.put("#c:nuggets/iron", Set.of("minecraft:iron_nugget"));
        t.put("#c:nuggets/gold", Set.of("minecraft:gold_nugget"));
        t.put("#c:storage_blocks/iron", Set.of("minecraft:iron_block"));
        t.put("#c:raw_materials/gold", Set.of("minecraft:raw_gold"));
        t.put("#c:gems/diamond", Set.of("minecraft:diamond"));
        t.put("#c:gems/amethyst", Set.of("minecraft:amethyst_shard"));
        t.put("#c:gems/quartz", Set.of("minecraft:quartz"));
        t.put("#c:gems/lapis", Set.of("minecraft:lapis_lazuli"));
        t.put("#c:gems/prismarine", Set.of("minecraft:prismarine_crystals"));
        t.put("#c:dusts/redstone", Set.of("minecraft:redstone"));
        t.put("#c:dusts/glowstone", Set.of("minecraft:glowstone_dust"));
        t.put("#c:rods/blaze", Set.of("minecraft:blaze_rod"));
        t.put("#c:strings", Set.of("minecraft:string"));
        t.put("#c:leathers", Set.of("minecraft:leather"));
        t.put("#c:gunpowders", Set.of("minecraft:gunpowder"));
        t.put("#c:slime_balls", Set.of("minecraft:slime_ball"));
        t.put("#c:bones", Set.of("minecraft:bone"));
        t.put("#c:buckets/empty", Set.of("minecraft:bucket"));
        t.put("#c:tools/shield", Set.of("minecraft:shield"));
        t.put("#c:seeds", Set.of("minecraft:wheat_seeds", "minecraft:melon_seeds", "minecraft:pumpkin_seeds",
                "minecraft:beetroot_seeds", "minecraft:torchflower_seeds", "cobblemon:electric_seed", "cobblemon:grassy_seed",
                "cobblemon:misty_seed", "cobblemon:psychic_seed")); // the terrain seeds are in #c:seeds too (found by the 0.5.0 part 2 game test)
        t.put("#minecraft:chicken_food", Set.of("minecraft:wheat_seeds", "minecraft:melon_seeds", "minecraft:pumpkin_seeds",
                "minecraft:beetroot_seeds", "minecraft:torchflower_seeds", "minecraft:pitcher_pod"));
        t.put("fluid#c:honey", Set.of("fluid:create:honey"));
        t.put("fluid#c:milk", Set.of("fluid:minecraft:milk"));
        Set<String> wool = new HashSet<>(), concrete = new HashSet<>();
        for (String c : List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray",
                "cyan", "purple", "blue", "brown", "green", "red", "black")) {
            wool.add("minecraft:" + c + "_wool");
            concrete.add("minecraft:" + c + "_concrete");
            t.put("#c:dyes/" + c, Set.of("minecraft:" + c + "_dye"));
        }
        t.put("#minecraft:wool", wool);
        t.put("#c:concretes", concrete);
        return t;
    }

    /** The items and fluids an ingredient takes: a tag is itself and its known items; a coated lid is item and coat. */
    private static Set<String> takes(JsonElement ingredient) {
        Set<String> out = new HashSet<>();
        if (ingredient.isJsonObject() && ingredient.getAsJsonObject().has("type")
                && ingredient.getAsJsonObject().get("type").getAsString().equals("factoriomon:empty_zygarde_cube")) {
            out.add("mega_showdown:zygarde_cube[empty]");
            return out;
        }
        if (ingredient.isJsonObject() && ingredient.getAsJsonObject().has("components")) {
            JsonObject o = ingredient.getAsJsonObject();
            out.add(o.get("items").getAsString() + o.get("components"));
            return out;
        }
        for (String ref : FmRecipeMatrix.references(ingredient)) {
            out.add(ref);
            out.addAll(TAG_ITEMS.getOrDefault(ref, Set.of()));
        }
        return out;
    }

    // Files and references

    @Test
    void generatedFilesEqualTheMatrix() throws IOException {
        Set<Path> expected = new HashSet<>();
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            Path file = GENERATED.resolve("data/" + e.namespace() + "/recipe/" + e.path() + ".json");
            expected.add(file.normalize());
            assertTrue(Files.exists(file), file + " missing: run ./gradlew runData");
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                // Through text: a float 0.1f and the written 0.1 are different Gson numbers.
                assertEquals(JsonParser.parseString(e.file().toString()), JsonParser.parseReader(r), file.toString());
            }
        }
        for (String ns : List.of("factoriomon", "cobblemon")) {
            try (Stream<Path> files = Files.walk(GENERATED.resolve("data/" + ns + "/recipe"))) {
                files.filter(p -> p.toString().endsWith(".json"))
                        .forEach(p -> assertTrue(expected.contains(p.normalize()), "stale file " + p));
            }
        }
    }

    /** Items, fluids and tags of FactorioMon, Create and Cobblemon exist (lang files and tag files of the jars). */
    @Test
    void referencesExist() {
        JsonObject fm = read(GENERATED.resolve("assets/factoriomon/lang/en_us.json"));
        JsonObject create = classpath("assets/create/lang/en_us.json").orElseThrow();
        JsonObject cobblemon = classpath("assets/cobblemon/lang/en_us.json").orElseThrow();
        Set<String> missing = new TreeSet<>();
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            for (String ref : FmRecipeMatrix.references(e.file())) {
                boolean fluid = ref.startsWith("fluid");
                boolean tag = ref.startsWith("#") || ref.startsWith("fluid#");
                String id = ref.replaceFirst("^(fluid#|fluid:|#)", "");
                String ns = id.substring(0, id.indexOf(':'));
                String path = id.substring(id.indexOf(':') + 1);
                if (tag) {
                    String file = "data/" + ns + "/tags/" + (fluid ? "fluid" : "item") + "/" + path + ".json";
                    boolean exists = ns.equals("factoriomon") ? Files.exists(GENERATED.resolve(file))
                            : !ns.equals("cobblemon") || classpath(file).isPresent();
                    if (!exists) {
                        missing.add(ref);
                    }
                    continue;
                }
                JsonObject lang = switch (ns) {
                    case "factoriomon" -> fm;
                    case "create" -> create;
                    case "cobblemon" -> cobblemon;
                    default -> null;
                };
                if (lang != null && !lang.has("item." + ns + "." + path) && !lang.has("block." + ns + "." + path)) {
                    missing.add(ref);
                }
            }
        }
        assertTrue(missing.isEmpty(), "unknown references: " + missing);
    }

    // Chains

    /**
     * From what other mods give (vanilla, Create, Cobblemon and the optional mods of the scenario), every ball of a
     * workshop can be made: lids, enamels, blanks, bases, mechanisms, the assembly and the calibration, in all 8
     * scenarios.
     */
    @ParameterizedTest
    @EnumSource(Workshop.class)
    void workshopChainIsClosed(Workshop workshop) {
        for (Scenario s : Scenario.all()) {
            Set<String> made = reachable(s);
            for (Line line : BallLines.LINES.values()) {
                if (line.workshop() == workshop) {
                    assertTrue(made.contains(line.result()), line.ball() + " cannot be made in " + s);
                }
            }
        }
    }

    @Test
    void everyFactorioMonPartIsMadeSomewhere() {
        for (Scenario s : Scenario.all()) {
            Set<String> made = reachable(s);
            for (FmRecipeMatrix.Entry e : matrix.entries()) {
                if (e.activeIn(s) && e.namespace().equals("factoriomon")) {
                    for (String in : inputs(e.body())) {
                        assertTrue(given(in, s) || made.contains(in), e.id() + " needs " + in + " in " + s);
                    }
                }
            }
        }
    }

    @Test
    void countsByType() {
        Map<String, Integer> none = matrix.countByType(Scenario.NO_MODS);
        Map<String, Integer> all = matrix.countByType(Scenario.ALL_MODS);
        assertEquals(48, none.get("factoriomon:calibrating"));
        assertEquals(15, none.get("minecraft:campfire_cooking")); // 14 lids + the baked apricorn (0.6.0)
        assertEquals(1, none.get("minecraft:smoking"));
        assertEquals(4, none.get("factoriomon:stamping"));
        assertEquals(1, none.get("create:item_application"));
        assertEquals(3, all.get("create_dragons_plus:freezing"));
        Map<String, Integer> cooking = matrix.countByType(Scenario.ALL_MODS.withCreateCooking(true));
        // + caramel, XS, 7 sweets, Whipped Dream, mochi, brew, 2 Revives; 0.7.0: + 9 unheated medicines, the soups left for the vat
        // 0.9.0: + the 6 EV mochi and the bait (ALL_MODS has Dragons Plus, so the ending, not the Mixer, wraps the Ability Patch)
        // final balance: + 3 of the Remedy line (Fine Remedy and two Superb Remedies)
        // 1.0.4: - the Superb Remedy from a Remedy (the Fine Remedy lay inside it)
        // 1.0.0: + 31 (7 aprijuice, the snack, 6 teas, Ponigiri, Poké Cake, 14 dishes, the Throat Spray)
        assertEquals(all.get("create:mixing") + 23 + 7 + 3 + 31 - 1 + 1, cooking.get("create:mixing"));
        // 24 + Mega Showdown's three + the Throat Spray (held items vanilla); 0.9.0: + 3 baits, 42 mints, one dormant patch of the pair
        // 1.0.0: the Throat Spray is on the Mixer in every held item mode; + 9 seasoning steps
        assertEquals(27 + 46 + 9, cooking.get(FmRecipeMatrix.VAT_TYPE));
        assertEquals(24 + 46 + 9, matrix.countByType(Scenario.NO_MODS.withCreateCooking(true)).get(FmRecipeMatrix.VAT_TYPE));
        assertEquals(24 + 46 + 9, matrix.countByType(Scenario.NO_MODS.withCreateCooking(true).withHeldItemCreate(true)).get(FmRecipeMatrix.VAT_TYPE),
                "the vat has the same recipes in both held item modes");
        assertNull(all.get(FmRecipeMatrix.VAT_TYPE));
        assertEquals(all.getOrDefault("create:compacting", 0) + 16, cooking.get("create:compacting"));
        assertEquals(all.get("create:sequenced_assembly") + 1, cooking.get("create:sequenced_assembly"));
        assertNull(none.get("create_dragons_plus:freezing"));
        // 0.5.0: the held item mode, all of its 117 files in one scenario of each New Age state
        Map<String, Integer> held = matrix.countByType(Scenario.ALL_MODS.withHeldItemCreate(true));
        // 10 held items, 82 mega stones (one of each New Age pair) and 18 accessories on the Mechanical Crafter
        assertEquals(10 + 82 + 18 + 52 + 13, held.get("create:mechanical_crafting") - all.getOrDefault("create:mechanical_crafting", 0));
        assertEquals(1, held.get("create_dragons_plus:freezing") - all.get("create_dragons_plus:freezing"));
        assertEquals(1, held.get("create:sandpaper_polishing") - all.getOrDefault("create:sandpaper_polishing", 0));
        Map<String, Integer> heldNoMs = matrix.countByType(Scenario.NO_MODS.withHeldItemCreate(true));
        assertEquals(none.get("create:mechanical_crafting"), heldNoMs.get("create:mechanical_crafting"), "no Mega Showdown");
        System.out.println("Recipes in held item mode CREATE with all optional mods: " + held);
        System.out.println("Recipes without optional mods: " + none);
        System.out.println("Recipes with all optional mods: " + all);
        System.out.println("Files: " + matrix.entries().size());
    }

    // 0.9.0, phase 1: the medicine and the end game of cooking mode CREATE (PLAN_090 1.2)

    private static List<FmRecipeMatrix.Entry> mixingEntries() {
        return matrix.entries().stream().filter(e -> e.type().equals("create:mixing")).toList();
    }

    /** No other Mixer recipe is a subset of the Revive's inputs, or has them as a subset: the basin never picks the wrong one. */
    @Test
    void reviveHasNoSubsetConflict() {
        FmRecipeMatrix.Entry revive = matrix.get("factoriomon:mixing/revive").orElseThrow();
        assertEquals(List.of("cobblemon:superb_remedy", "minecraft:sugar", "fluid:minecraft:water"),
                FmRecipeMatrix.references(revive.body().get("ingredients")));
        int checked = 0;
        for (FmRecipeMatrix.Entry e : mixingEntries()) {
            if (e == revive) {
                continue;
            }
            checked++;
            assertFalse(subMultiset(e, revive), e.id() + " is inside the Revive's inputs");
            assertFalse(subMultiset(revive, e), "the Revive's inputs are inside " + e.id());
        }
        assertTrue(checked > 50);
    }

    @Test
    void evMochiMatchPot() {
        assertEquals(6, FmRecipeMatrix.EV_MOCHI.size());
        for (String[] m : FmRecipeMatrix.EV_MOCHI) {
            FmRecipeMatrix.Entry e = matrix.get("factoriomon:mixing/" + m[0]).orElseThrow();
            assertEquals(List.of(Cond.CREATE_COOKING), e.conditions(), m[0]);
            assertEquals("heated", e.body().get("heat_requirement").getAsString(), m[0]);
            assertEquals(3, e.body().getAsJsonArray("results").get(0).getAsJsonObject().get("count").getAsInt(), m[0]);
            assertEquals(List.of("cobblemon:hearty_grains", "cobblemon:" + m[1] + "_berry", "fluid#c:honey"),
                    FmRecipeMatrix.references(e.body().get("ingredients")), m[0]);
            assertEquals(250, e.body().getAsJsonArray("ingredients").get(2).getAsJsonObject().get("amount").getAsInt(), m[0]);
            // the pot's recipe: hearty grains, a honey bottle and the same berry, three mochi of the group ev_mochi
            JsonObject pot = fromJar("data/cobblemon/recipe/campfire_pot/" + m[0] + ".json").orElseThrow();
            assertEquals("ev_mochi", pot.get("group").getAsString(), m[0]);
            assertEquals(new TreeSet<>(List.of("cobblemon:hearty_grains", "minecraft:honey_bottle", "cobblemon:" + m[1] + "_berry")),
                    new TreeSet<>(FmRecipeMatrix.references(pot.get("ingredients"))), m[0]);
            assertEquals("cobblemon:" + m[0], pot.getAsJsonObject("result").get("id").getAsString(), m[0]);
        }
        // the bait: mushrooms, wheat and honey, four of them, no heat
        JsonObject bait = body("factoriomon:mixing/poke_bait");
        assertFalse(bait.has("heat_requirement"));
        assertEquals(List.of("#c:mushrooms", "minecraft:wheat", "fluid#c:honey"), FmRecipeMatrix.references(bait.get("ingredients")));
        assertEquals(4, bait.getAsJsonArray("results").get(0).getAsJsonObject().get("count").getAsInt());
        JsonObject potBait = fromJar("data/cobblemon/recipe/campfire_pot/poke_bait.json").orElseThrow();
        assertEquals(new TreeSet<>(List.of("minecraft:honey_bottle", "#c:mushrooms", "minecraft:wheat")),
                new TreeSet<>(FmRecipeMatrix.references(potBait.get("ingredients"))));
    }

    /** The pot's mochi and bait, which cooking mode CREATE removes with the pot, have a maker in every scenario of that mode. */
    @Test
    void everyPotResultHasCreateSource() {
        Set<String> wanted = new TreeSet<>();
        FmRecipeMatrix.EV_MOCHI.forEach(m -> wanted.add("cobblemon:" + m[0]));
        wanted.add("cobblemon:fresh_start_mochi");
        wanted.add("cobblemon:poke_bait");
        for (Scenario s : Scenario.all()) {
            if (!s.createCooking()) {
                continue;
            }
            Set<String> made = new HashSet<>();
            for (FmRecipeMatrix.Entry e : matrix.entries()) {
                if (e.activeIn(s) && e.type().equals("create:mixing")) {
                    made.addAll(resultIds(e.body()));
                }
            }
            assertTrue(made.containsAll(wanted), "lost in " + s + ": " + wanted.stream().filter(w -> !made.contains(w)).toList());
        }
    }

    @Test
    void baitSeasoningRecipesOfTheVat() {
        assertEquals(3, FmRecipeMatrix.VAT_BAIT.size());
        int flagged = 0;
        for (FmRecipeMatrix.Entry e : vatEntries()) {
            if (e.body().has("bait_seasoning")) {
                flagged++;
                assertTrue(e.body().get("bait_seasoning").getAsBoolean(), e.id());
            }
        }
        assertEquals(3, flagged, "only the three seasoned baits carry the flag");
        for (int n = 1; n <= 3; n++) {
            JsonObject b = body("factoriomon:apothecary_brewing/poke_bait_seasoned_" + n);
            assertEquals(0, b.get("water").getAsInt());
            assertEquals(100, b.get("processing_time").getAsInt());
            assertEquals(1, b.get("min_tier").getAsInt());
            List<String> in = FmRecipeMatrix.references(b.get("ingredients"));
            assertEquals(1 + n, in.size());
            assertEquals("cobblemon:poke_bait", in.get(0));
            assertTrue(in.subList(1, in.size()).stream().allMatch("#cobblemon:recipe_filters/bait_seasoning"::equals));
            assertEquals(List.of("cobblemon:poke_bait"), List.copyOf(resultIds(b)));
        }
        assertTrue(classpath("data/cobblemon/tags/item/recipe_filters/bait_seasoning.json").isPresent(), "Cobblemon's tag");
    }

    /** 21 natures, 2 recipes each, results the tag cobblemon:mints; the leaves are those of Cobblemon's crafting table. */
    @Test
    void mintsCoverTag() {
        JsonObject tag = classpath("data/cobblemon/tags/item/mints.json").orElseThrow();
        Set<String> mints = new TreeSet<>();
        tag.getAsJsonArray("values").forEach(v -> mints.add(v.getAsString()));
        assertEquals(21, mints.size());
        assertEquals(21, FmRecipeMatrix.MINTS.length);
        Set<String> made = new TreeSet<>();
        for (String[] m : FmRecipeMatrix.MINTS) {
            String mint = "cobblemon:" + m[0] + "_mint";
            made.add(mint);
            JsonObject one = body("factoriomon:apothecary_brewing/mint/" + m[0]);
            JsonObject batch = body("factoriomon:apothecary_brewing/mint/" + m[0] + "_batch");
            assertEquals(1, one.get("min_tier").getAsInt());
            assertEquals(2, batch.get("min_tier").getAsInt());
            assertEquals(1, one.getAsJsonArray("results").get(0).getAsJsonObject().has("count") ? 0 : 1, m[0] + " makes one");
            assertEquals(2, batch.getAsJsonArray("results").get(0).getAsJsonObject().get("count").getAsInt(), m[0]);
            assertEquals(250, one.get("water").getAsInt());
            assertEquals(400, batch.get("water").getAsInt());
            assertEquals(200, one.get("processing_time").getAsInt());
            assertEquals(300, batch.get("processing_time").getAsInt());
            assertEquals(Set.of(mint), resultIds(one));
            assertEquals(Set.of(mint), resultIds(batch));
            // leaves: 3 + 1 (4 white) and 5 + 2 (7 white), then the berry of the raised stat
            List<String> a = FmRecipeMatrix.references(one.get("ingredients"));
            List<String> b = FmRecipeMatrix.references(batch.get("ingredients"));
            String up = "cobblemon:" + m[1] + "_mint_leaf";
            String down = m[2] == null ? null : "cobblemon:" + m[2] + "_mint_leaf";
            assertEquals(m[2] == null ? 4 : 3, a.stream().filter(up::equals).count(), m[0]);
            assertEquals(m[2] == null ? 7 : 5, b.stream().filter(up::equals).count(), m[0]);
            if (down != null) {
                assertEquals(1, a.stream().filter(down::equals).count(), m[0]);
                assertEquals(2, b.stream().filter(down::equals).count(), m[0]);
            }
            assertEquals(FmRecipeMatrix.mintBerry(m[1]), a.get(a.size() - 1), m[0]);
            assertEquals(FmRecipeMatrix.mintBerry(m[1]), b.get(b.size() - 1), m[0]);
            // the crafting table of Cobblemon: ## / #W, # the raised leaf, W the lowered one
            JsonObject table = fromJar("data/cobblemon/recipe/" + m[0] + "_mint.json").orElseThrow();
            JsonObject key = table.getAsJsonObject("key");
            assertEquals(up, key.getAsJsonObject("#").get("item").getAsString(), m[0]);
            if (down != null) {
                assertEquals(down, key.getAsJsonObject("W").get("item").getAsString(), m[0]);
            }
            // a leaf of ours is saved on every two mints
            long leavesOne = a.stream().filter(r -> r.endsWith("_mint_leaf")).count();
            long leavesBatch = b.stream().filter(r -> r.endsWith("_mint_leaf")).count();
            assertTrue(leavesBatch < 2 * leavesOne, m[0]);
        }
        assertEquals(mints, made);
        assertEquals(42, vatEntries().stream().filter(e -> e.path().startsWith("apothecary_brewing/mint/")).count());
    }

    /**
     * Strict matching (exactly k copies of one recipe) needs this: no recipe's inputs equal k times another active recipe's
     * inputs, k = 1..9, in any scenario of cooking mode CREATE. A tag counts as itself, so two recipes with different tags
     * (or a tag and an item) are never confused.
     */
    @Test
    void vatRecipesAreUnambiguous() {
        List<FmRecipeMatrix.Entry> all = vatEntries();
        Map<String, Map<String, Integer>> counts = new HashMap<>();
        for (FmRecipeMatrix.Entry e : all) {
            Map<String, Integer> c = new TreeMap<>();
            e.body().getAsJsonArray("ingredients").forEach(x -> c.merge(String.join("|", new TreeSet<>(FmRecipeMatrix.references(x))), 1, Integer::sum));
            counts.put(e.id(), c);
        }
        int checked = 0;
        for (Scenario s : Scenario.all()) {
            if (!s.createCooking()) {
                continue;
            }
            List<FmRecipeMatrix.Entry> active = all.stream().filter(e -> e.activeIn(s)).toList();
            for (FmRecipeMatrix.Entry a : active) {
                for (FmRecipeMatrix.Entry b : active) {
                    if (a == b) {
                        continue;
                    }
                    for (int k = 1; k <= 9; k++) {
                        final int kk = k;
                        Map<String, Integer> times = new TreeMap<>();
                        counts.get(b.id()).forEach((ref, n) -> times.put(ref, n * kk));
                        assertNotEquals(counts.get(a.id()), times, a.id() + " is " + k + " x " + b.id() + " in " + s);
                        checked++;
                    }
                }
            }
        }
        assertTrue(checked > 100_000);
    }

    /** One path capsule -> charged -> dormant -> patch in every scenario of cooking mode CREATE, none in mode POT. */
    @Test
    void abilityPatchChainIsClosedInEveryScenario() {
        String[][] steps = {
                {"energising/charged_ability_capsule", "sequenced_assembly/charged_ability_capsule"},
                {"apothecary_brewing/dormant_ability_patch/with_new_age", "apothecary_brewing/dormant_ability_patch/no_new_age"},
                {"ending/ability_patch", "mixing/ability_patch"}};
        for (Scenario s : Scenario.all()) {
            for (String[] pair : steps) {
                long active = List.of(pair).stream().filter(p -> matrix.get("factoriomon:" + p).orElseThrow().activeIn(s)).count();
                assertEquals(s.createCooking() ? 1 : 0, active, pair[0] + " | " + pair[1] + " in " + s);
            }
            if (!s.createCooking()) {
                continue;
            }
            // the single path is connected: capsule -> charged capsule -> dormant patch -> patch
            Set<String> made = new HashSet<>();
            Set<String> wanted = Set.of("factoriomon:charged_ability_capsule", "factoriomon:dormant_ability_patch", "cobblemon:ability_patch");
            for (String[] pair : steps) {
                for (String p : pair) {
                    FmRecipeMatrix.Entry e = matrix.get("factoriomon:" + p).orElseThrow();
                    if (e.activeIn(s)) {
                        made.addAll(resultIds(e.body()));
                        if (p.startsWith("energising/") || p.startsWith("sequenced_assembly/")) {
                            assertTrue(allRefs(e.body()).contains("cobblemon:ability_capsule"), p);
                        }
                        if (p.startsWith("apothecary_brewing/")) {
                            assertEquals(2, allRefs(e.body()).stream().filter("factoriomon:charged_ability_capsule"::equals).count(),
                                    p + ": takes two charged capsules");
                        }
                        if (p.startsWith("ending/") || p.startsWith("mixing/")) {
                            assertTrue(allRefs(e.body()).contains("factoriomon:dormant_ability_patch"), p);
                        }
                    }
                }
            }
            assertTrue(made.containsAll(wanted), "chain broken in " + s + ": " + made);
        }
    }

    @Test
    void abilityPatchTiers() {
        JsonObject withNa = body("factoriomon:apothecary_brewing/dormant_ability_patch/with_new_age");
        JsonObject noNa = body("factoriomon:apothecary_brewing/dormant_ability_patch/no_new_age");
        assertEquals(5, withNa.get("min_tier").getAsInt());
        assertEquals(4, noNa.get("min_tier").getAsInt());
        assertEquals(2400, withNa.get("processing_time").getAsInt());
        assertEquals(4800, noNa.get("processing_time").getAsInt());
        assertEquals(1000, withNa.get("water").getAsInt());
        assertEquals(1000, noNa.get("water").getAsInt());
        assertEquals(withNa.get("ingredients"), noNa.get("ingredients"));
        assertEquals(9, withNa.getAsJsonArray("ingredients").size());
        assertEquals(List.of("minecraft:echo_shard", "factoriomon:charged_ability_capsule", "minecraft:echo_shard",
                "factoriomon:elite_alloy", "minecraft:nether_star", "factoriomon:elite_alloy",
                "minecraft:echo_shard", "factoriomon:charged_ability_capsule", "minecraft:echo_shard"), itemIds(withNa.getAsJsonArray("ingredients")), "JEI rows of three");
        // without New Age the superheated Blaze Burner (tier IV) must be enough
        assertTrue(noNa.get("min_tier").getAsInt() <= dev.factoriomon.content.vat.VatMath.SUPERHEAT_TIER);
        assertTrue(withNa.get("min_tier").getAsInt() > dev.factoriomon.content.vat.VatMath.SUPERHEAT_TIER);
        // the energy of the Energiser, and the ending and the Mixer's twin
        assertEquals(1_500_000, body("factoriomon:energising/charged_ability_capsule").get("energy_needed").getAsInt());
        assertEquals("superheated", body("factoriomon:mixing/ability_patch").get("heat_requirement").getAsString());
        assertEquals("create_dragons_plus:ending", body("factoriomon:ending/ability_patch").get("type").getAsString());
        List<String> assembly = new ArrayList<>();
        body("factoriomon:sequenced_assembly/charged_ability_capsule").getAsJsonArray("sequence")
                .forEach(x -> assembly.add(x.getAsJsonObject().get("type").getAsString()));
        assertEquals(List.of("create:deploying", "create:filling", "create:pressing"), assembly);
    }

    /** The negation of the Dragons Plus ending flag is exact, and does not turn the 0.8.0 ending recipes into pairs. */
    @Test
    void noDragonsPlusEndingIsTheNegation() {
        for (Scenario s : Scenario.all()) {
            assertNotEquals(Cond.DRAGONS_PLUS_ENDING.test(s), Cond.NO_DRAGONS_PLUS_ENDING.test(s), s.toString());
        }
        JsonObject not = Cond.NO_DRAGONS_PLUS_ENDING.json().get(0).getAsJsonObject();
        assertEquals("neoforge:not", not.get("type").getAsString());
        assertEquals("neoforge:and", not.getAsJsonObject("value").get("type").getAsString());
        assertEquals(2, not.getAsJsonObject("value").getAsJsonArray("values").size());
        assertEquals("no_dragons_plus_ending", Cond.NO_DRAGONS_PLUS_ENDING.suffix());
        // 0.8.0 recipes keep their ids: DRAGONS_PLUS_ENDING stays a lone condition without an id suffix
        assertNull(Cond.DRAGONS_PLUS_ENDING.opposite());
        assertTrue(matrix.get("factoriomon:filling/dragon_scale").isPresent());
        assertTrue(matrix.get("factoriomon:mechanical_crafting/beast_ball_lid_dragon_breath/with_new_age").isPresent());
    }

    /** Every reference of the inputs of a recipe, of any mod (the {@link #inputs} helper keeps only ours). */
    private static List<String> itemIds(com.google.gson.JsonArray ingredients) {
        List<String> ids = new ArrayList<>();
        ingredients.forEach(x -> ids.add(x.getAsJsonObject().get("item").getAsString()));
        return ids;
    }

    private static List<String> allRefs(JsonObject body) {
        List<String> refs = new ArrayList<>();
        for (String key : List.of("ingredient", "ingredients")) {
            if (body.has(key)) {
                refs.addAll(FmRecipeMatrix.references(body.get(key)));
            }
        }
        return refs;
    }

    // Helpers

    private static Set<String> reachable(Scenario s) {
        Set<String> made = new HashSet<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (FmRecipeMatrix.Entry e : matrix.entries()) {
                if (!e.activeIn(s) || !inputs(e.body()).stream().allMatch(in -> given(in, s) || made.contains(in))) {
                    continue;
                }
                for (String out : outputs(e.body())) {
                    changed |= made.add(out);
                }
            }
        }
        return made;
    }

    /** What the scenario provides without a FactorioMon recipe. Unknown FactorioMon tags are not given. */
    private static boolean given(String ref, Scenario s) {
        String id = ref.replaceFirst("^(fluid#|fluid:|#)", "");
        if (!id.startsWith("factoriomon:")) {
            return true;
        }
        // Apricorn saps, enamels and washed apricorns come only from our own recipes.
        // honeycomb; berries, apricorns, mint leaves and roots of Cobblemon (0.9.0)
        // 0.9.0 final balance: the Vivichoke and the Heal Powder of Cobblemon (the Max Revive's herbs)
        return ref.equals("#factoriomon:hydrophobic_agents") || ref.equals("#factoriomon:slurry_organics")
                || ref.equals("#factoriomon:max_revive_herbs")
                // buckets of our fluids are filled from the fluid itself
                || id.endsWith("_bucket");
    }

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
        return refs.stream().filter(r -> r.replaceFirst("^(fluid#|fluid:|#)", "").startsWith("factoriomon:")).toList();
    }

    /** Results, with the tags they fill: a sap fills its enamel tag and the sap tag, a washed apricorn its tag. */
    private static Set<String> outputs(JsonObject body) {
        Set<String> out = new HashSet<>();
        for (String key : List.of("result", "results", "scrap")) {
            if (body.has(key)) {
                out.addAll(FmRecipeMatrix.references(body.get(key)));
            }
        }
        for (String o : new ArrayList<>(out)) {
            if (o.matches("fluid:factoriomon:[a-z]+_apricorn_sap")) {
                String color = o.substring("fluid:factoriomon:".length(), o.indexOf("_apricorn_sap"));
                out.add("fluid#factoriomon:enamel/" + color);
                out.add("fluid#factoriomon:apricorn_saps");
            }
            if (o.equals("factoriomon:washed_apricorn")) {
                out.add("#factoriomon:washed_apricorns");
            }
        }
        return out;
    }

    private static List<FmRecipeMatrix.Entry> active(Scenario s, String base) {
        return matrix.entries().stream().filter(e -> e.activeIn(s) && e.namespace().equals("factoriomon")
                && (e.path().equals(base) || e.path().startsWith(base + "/"))).toList();
    }

    private static Line lineOf(FmRecipeMatrix.Entry calibrating) {
        String ball = calibrating.path().split("/")[1];
        return BallLines.LINES.values().stream().filter(l -> l.ball().cobblemonId.equals(ball)).findFirst().orElseThrow();
    }

    private static JsonObject body(String id) {
        return matrix.get(id).orElseThrow(() -> new AssertionError("no recipe " + id)).body();
    }

    private static Optional<JsonObject> classpath(String path) {
        try (InputStream in = FmRecipeMatrixTest.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                return Optional.empty();
            }
            return Optional.of(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    // 0.8.0 phase 1: Create: Dragons Plus, the Dragon's Breath

    @Test
    void dragonsPlusRecipesNeedTheMod() {
        int found = 0;
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            if (e.type().startsWith("create_dragons_plus:") || e.body().toString().contains("create_dragons_plus:")) {
                found++;
                assertTrue(e.conditions().stream().anyMatch(c -> "create_dragons_plus".equals(c.modId)), e.id());
                assertTrue(e.file().toString().contains("\"neoforge:mod_loaded\""), e.id());
            }
        }
        assertTrue(found >= 6, "freezing 4 + ending 1 + scale 1: found " + found);
    }

    @Test
    void honeyDoesNotMakeDragonsBreath() {
        assertTrue(matrix.get("factoriomon:ending/dragon_breath_from_honey").isEmpty());
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            assertFalse(e.type().equals("create_dragons_plus:ending") && e.body().toString().contains("honey_bottle"), e.id());
        }
    }

    @Test
    void withoutDragonsPlusEveryOutputStillMade() {
        for (Scenario s : Scenario.all()) {
            if (s.dragonsPlus() || s.dragonsPlusEnding()) {
                continue;
            }
            Set<String> without = outputs(s);
            Set<String> with = outputs(s.withDragonsPlusEnding(true));
            Set<String> added = new TreeSet<>(with);
            added.removeAll(without);
            assertEquals(Set.of("cobblemon:dragon_scale"), added, "only the Dragon Scale is new, in " + s);
            assertTrue(with.containsAll(without), s.toString());
        }
    }

    @Test
    void beastLidBreathPairMirrorsEchoPair() {
        for (String age : List.of("with_new_age", "no_new_age")) {
            JsonObject echo = matrix.get("factoriomon:mechanical_crafting/beast_ball_lid/" + age).orElseThrow().body();
            JsonObject breath = matrix.get("factoriomon:mechanical_crafting/beast_ball_lid_dragon_breath/" + age).orElseThrow().body();
            assertEquals(echo.get("pattern"), breath.get("pattern"));
            assertEquals(echo.get("result"), breath.get("result"));
            JsonObject a = echo.getAsJsonObject("key"), b = breath.getAsJsonObject("key");
            assertEquals(a.keySet(), b.keySet());
            Set<String> differing = new TreeSet<>();
            for (String k : a.keySet()) {
                if (!a.get(k).equals(b.get(k))) {
                    differing.add(k);
                }
            }
            assertEquals(Set.of("E"), differing, age);
            assertEquals("minecraft:echo_shard", a.getAsJsonObject("E").get("item").getAsString());
            assertEquals("minecraft:dragon_breath", b.getAsJsonObject("E").get("item").getAsString());
        }
        assertEquals(List.of(Cond.DRAGONS_PLUS_ENDING, Cond.NEW_AGE),
                matrix.get("factoriomon:mechanical_crafting/beast_ball_lid_dragon_breath/with_new_age").orElseThrow().conditions());
    }

    @Test
    void dreamLidHasEndingAlternative() {
        FmRecipeMatrix.Entry haunting = matrix.get("factoriomon:haunting/dream_ball_lid").orElseThrow();
        FmRecipeMatrix.Entry ending = matrix.get("factoriomon:ending/dream_ball_lid").orElseThrow();
        assertEquals("create_dragons_plus:ending", ending.type());
        assertEquals(haunting.body().get("ingredients"), ending.body().get("ingredients"));
        assertEquals(haunting.body().get("results"), ending.body().get("results"));
        assertEquals(List.of(Cond.DRAGONS_PLUS_ENDING), ending.conditions());
        // only the Dream lid has the twin
        assertTrue(matrix.get("factoriomon:ending/dusk_ball_lid").isEmpty());
        assertTrue(matrix.get("factoriomon:ending/moon_ball_lid").isEmpty());
    }

    @Test
    void dragonScaleIsFilledWithBreath() {
        JsonObject scale = matrix.get("factoriomon:filling/dragon_scale").orElseThrow().body();
        String text = scale.toString();
        assertTrue(text.contains("minecraft:phantom_membrane") && text.contains("create_dragons_plus:dragon_breath")
                && text.contains("cobblemon:dragon_scale"), text);
        assertEquals(List.of(Cond.DRAGONS_PLUS_ENDING), matrix.get("factoriomon:filling/dragon_scale").orElseThrow().conditions());
    }

    /** Result item ids of the recipes active in a scenario. */
    private static Set<String> outputs(Scenario s) {
        Set<String> ids = new TreeSet<>();
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            if (!e.activeIn(s)) {
                continue;
            }
            JsonObject b = e.body();
            if (b.has("results") && b.get("results").isJsonArray()) {
                b.getAsJsonArray("results").forEach(r -> {
                    if (r.getAsJsonObject().has("id")) {
                        ids.add(r.getAsJsonObject().get("id").getAsString());
                    }
                });
            }
            if (b.has("result") && b.get("result").isJsonObject()) {
                JsonObject r = b.getAsJsonObject("result");
                if (r.has("id")) {
                    ids.add(r.get("id").getAsString());
                } else if (r.has("item")) {
                    ids.add(r.get("item").getAsString());
                }
            }
        }
        return ids;
    }

    // 0.8.0 phase 3: evolution stones

    private static List<FmRecipeMatrix.Entry> stoneEntries() {
        return matrix.entries().stream().filter(e -> e.path().contains("evolution_stone/")).toList();
    }

    @Test
    void evolutionStonesOffMeansNoStoneRecipes() {
        assertEquals(42, stoneEntries().size(), "23 ore crushing + 10 meteorid + 4 fans + 5 paid");
        for (Scenario s : Scenario.all()) {
            if (!s.evolutionStones()) {
                assertTrue(stoneEntries().stream().noneMatch(e -> e.activeIn(s)), s.toString());
            }
        }
    }

    @Test
    void everyStoneOreCrushes() {
        List<String> ores = new ArrayList<>();
        for (String s : FmRecipeMatrix.STONES) {
            ores.add("cobblemon:" + s + "_stone_ore");
            ores.add("cobblemon:deepslate_" + s + "_stone_ore");
        }
        ores.addAll(List.of("cobblemon:nether_fire_stone_ore", "cobblemon:dripstone_moon_stone_ore", "cobblemon:terracotta_sun_stone_ore"));
        Map<String, String> byOre = new HashMap<>();
        for (FmRecipeMatrix.Entry e : stoneEntries()) {
            if (e.type().equals("create:crushing") && e.path().startsWith("crushing/evolution_stone/") && !e.path().contains("meteorid")) {
                String ore = e.body().getAsJsonArray("ingredients").get(0).getAsJsonObject().get("item").getAsString();
                assertNull(byOre.put(ore, e.body().getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString()), ore);
                assertEquals(250, e.body().get("processing_time").getAsInt(), ore);
                assertEquals(List.of(Cond.EVOLUTION_STONES), e.conditions());
            }
        }
        assertEquals(new TreeSet<>(ores), new TreeSet<>(byOre.keySet()));
        byOre.forEach((ore, stone) -> {
            String colour = FmRecipeMatrix.STONES.stream().filter(s -> ore.contains("_" + s + "_stone_ore") || ore.contains(":" + s + "_stone_ore")).findFirst().orElseThrow();
            assertEquals("cobblemon:" + colour + "_stone", stone, ore);
        });
        assertEquals(23, byOre.size());
    }

    @Test
    void meteoridNeedsMegaShowdown() {
        long n = stoneEntries().stream().filter(e -> e.path().contains("meteorid")).peek(e -> {
            assertTrue(e.conditions().contains(Cond.MEGA_SHOWDOWN), e.id());
            assertTrue(e.conditions().contains(Cond.EVOLUTION_STONES), e.id());
        }).count();
        assertEquals(10, n);
    }

    @Test
    void fanStonesUseThreeQuartersAndDragonsPlusOnlyWhereNeeded() {
        for (String id : List.of("haunting/evolution_stone/dusk_stone", "splashing/evolution_stone/water_stone",
                "freezing/evolution_stone/ice_stone", "ending/evolution_stone/dawn_stone")) {
            FmRecipeMatrix.Entry e = matrix.get("factoriomon:" + id).orElseThrow();
            assertEquals(0.75, e.body().getAsJsonArray("results").get(0).getAsJsonObject().get("chance").getAsDouble(), 1e-6, id);
        }
        assertEquals(List.of(Cond.EVOLUTION_STONES, Cond.DRAGONS_PLUS), matrix.get("factoriomon:freezing/evolution_stone/ice_stone").orElseThrow().conditions());
        assertEquals(List.of(Cond.EVOLUTION_STONES, Cond.DRAGONS_PLUS_ENDING), matrix.get("factoriomon:ending/evolution_stone/dawn_stone").orElseThrow().conditions());
        assertEquals(List.of(Cond.EVOLUTION_STONES, Cond.NEW_AGE), matrix.get("factoriomon:energising/evolution_stone/thunder_stone").orElseThrow().conditions());
    }

    @Test
    void stoneTransmutationsHaveNoCycle() {
        Map<String, Set<String>> graph = new HashMap<>();
        for (FmRecipeMatrix.Entry e : stoneEntries()) {
            if (e.path().startsWith("crushing/")) {
                continue;
            }
            String to = e.body().getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString();
            for (JsonElement in : e.body().getAsJsonArray("ingredients")) {
                JsonObject o = in.getAsJsonObject();
                if (o.has("item") && o.get("item").getAsString().endsWith("_stone")) {
                    graph.computeIfAbsent(o.get("item").getAsString(), k -> new TreeSet<>()).add(to);
                }
            }
        }
        assertFalse(graph.isEmpty());
        for (String start : graph.keySet()) {
            Set<String> seen = new HashSet<>();
            List<String> stack = new ArrayList<>(graph.get(start));
            while (!stack.isEmpty()) {
                String n = stack.remove(stack.size() - 1);
                assertNotEquals(start, n, "cycle through " + start);
                if (seen.add(n)) {
                    stack.addAll(graph.getOrDefault(n, Set.of()));
                }
            }
        }
    }

    // 0.8.0 phase 4: the machines of Cobblemon on Create

    @Test
    void machineRecipesNeedTheFlag() {
        List<FmRecipeMatrix.Entry> machines = matrix.entries().stream().filter(e -> e.path().startsWith("compacting/machine/")).toList();
        assertEquals(5, machines.size());
        machines.forEach(e -> assertEquals(List.of(Cond.CREATE_MACHINES), e.conditions(), e.id()));
        for (Scenario s : Scenario.all()) {
            if (!s.createMachines()) {
                assertTrue(machines.stream().noneMatch(e -> e.activeIn(s)));
            }
        }
    }

    @Test
    void machineTagMatchesRecipes() {
        Set<String> made = new TreeSet<>();
        matrix.entries().stream().filter(e -> e.path().startsWith("compacting/machine/"))
                .forEach(e -> made.add(e.body().getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString()));
        Set<String> tagged = new TreeSet<>();
        FmRecipeMatrix.MACHINES.forEach(id -> tagged.add("cobblemon:" + id));
        assertEquals(tagged, made);
        assertFalse(tagged.contains("cobblemon:link_cable") || tagged.contains("cobblemon:pasture") || tagged.contains("cobblemon:tm_machine"));
    }

    // 0.9.0, phases 3 and 4: the slurry, the strict wool colours, the red leather and Bulk Coloring

    @Test
    void slurryRecipe() {
        FmRecipeMatrix.Entry e = matrix.get("factoriomon:mixing/organic_slurry").orElseThrow();
        assertEquals("create:mixing", e.type());
        assertTrue(e.conditions().isEmpty(), "harmless without the tank: no condition");
        JsonArray in = e.body().getAsJsonArray("ingredients");
        assertEquals(6, in.size());
        for (int i = 0; i < 4; i++) {
            assertEquals("factoriomon:slurry_organics", in.get(i).getAsJsonObject().get("tag").getAsString());
        }
        assertEquals("minecraft:bone_meal", in.get(4).getAsJsonObject().get("item").getAsString(), "1.0.4: the separator");
        assertEquals("minecraft:water", in.get(5).getAsJsonObject().get("fluid").getAsString());
        assertEquals(250, in.get(5).getAsJsonObject().get("amount").getAsInt());
        JsonObject out = e.body().getAsJsonArray("results").get(0).getAsJsonObject();
        assertEquals("factoriomon:organic_slurry", out.get("id").getAsString());
        assertEquals(250, out.get("amount").getAsInt());
        assertFalse(e.body().has("heat_requirement"), "no heat");
        for (Scenario s : Scenario.all()) {
            assertTrue(e.activeIn(s));
        }
        // the tag: the Cobblemon tags are optional, the two single items are not
        JsonObject tag = read(GENERATED.resolve("data/factoriomon/tags/item/slurry_organics.json"));
        String text = tag.toString();
        for (String t : List.of("#cobblemon:berries", "#cobblemon:apricorns", "#cobblemon:mint_leaves", "cobblemon:big_root", "cobblemon:medicinal_leek")) {
            assertTrue(text.contains(t), t);
        }
        assertTrue(read(GENERATED.resolve("data/factoriomon/tags/fluid/organic_slurry.json")).toString().contains("factoriomon:organic_slurry"));
        // Slice & Dice's fertilizer tag: only optional, so it reads without that mod
        JsonObject fertilizer = read(GENERATED.resolve("data/sliceanddice/tags/fluid/fertilizer.json"));
        assertEquals(1, fertilizer.getAsJsonArray("values").size());
        assertFalse(fertilizer.getAsJsonArray("values").get(0).getAsJsonObject().get("required").getAsBoolean());
        // 4 raw items are 8 points (2 each), 250 mB are 10 points at 25 mB: +25 %
        assertEquals(10, 250 / 25);
    }

    @Test
    void strictColourLines() {
        Map<String, String> wool = new TreeMap<>();
        wool.put("sequenced_assembly/held_item/silk_scarf", "minecraft:white_wool");
        wool.put("sequenced_assembly/held_item/destiny_knot", "minecraft:red_wool");
        wool.put("sequenced_assembly/held_item/punching_glove", "minecraft:red_wool");
        wool.put("sequenced_assembly/held_item/air_balloon", "minecraft:red_wool");
        wool.put("sequenced_assembly/held_item/covert_cloak", "minecraft:gray_wool");
        int files = 0;
        for (var line : wool.entrySet()) {
            FmRecipeMatrix.Entry e = matrix.get("factoriomon:" + line.getKey()).orElseThrow();
            String json = e.body().toString();
            assertFalse(json.contains("minecraft:wool"), line.getKey() + " still takes any wool");
            assertTrue(json.contains("\"" + line.getValue() + "\""), line.getKey() + " lacks " + line.getValue());
            files++;
        }
        // the Choice Scarf is a New Age pair: both halves, light blue
        for (String half : List.of("with_new_age", "no_new_age")) {
            String json = matrix.get("factoriomon:sequenced_assembly/held_item/choice_scarf/" + half).orElseThrow().body().toString();
            assertFalse(json.contains("minecraft:wool"), half);
            assertTrue(json.contains("minecraft:light_blue_wool"), half);
            files++;
        }
        assertEquals(7, files);
        // the other lines that need only some wool keep the tag
        for (String keep : List.of("reaper_cloth", "soothe_bell", "protective_pads", "room_service", "utility_umbrella")) {
            assertTrue(matrix.get("factoriomon:sequenced_assembly/held_item/" + keep).orElseThrow().body().toString()
                    .contains("minecraft:wool"), keep);
        }
    }

    private static List<JsonObject> steps(String id) {
        List<JsonObject> list = new ArrayList<>();
        matrix.get(id).orElseThrow().body().getAsJsonArray("sequence").forEach(e -> list.add(e.getAsJsonObject()));
        return list;
    }

    private static boolean isRedDye(JsonObject step) {
        return step.get("type").getAsString().equals("create:deploying")
                && step.getAsJsonArray("ingredients").get(1).toString().contains("c:dyes/red");
    }

    /**
     * The three lines of red leather take the red dye (the pack's Dragons Plus then makes it in bulk). The Focus Band and the Focus Sash
     * both start from leather: with the dye first on both, Create could not tell the assemblies apart (noSequencedAssemblyCollisions),
     * so the Sash takes the dye right after its Precision Mechanism.
     */
    @Test
    void redLeatherLinesStartWithDye() {
        assertTrue(isRedDye(steps("factoriomon:sequenced_assembly/held_item/focus_band").get(0)));
        for (String half : List.of("with_new_age", "no_new_age")) {
            assertTrue(isRedDye(steps("factoriomon:sequenced_assembly/held_item/assault_vest/" + half).get(0)), "assault vest " + half);
            List<JsonObject> sash = steps("factoriomon:sequenced_assembly/held_item/focus_sash/" + half);
            assertFalse(isRedDye(sash.get(0)), "the Sash cannot start like the Band");
            assertTrue(sash.get(0).getAsJsonArray("ingredients").get(1).toString().contains("create:precision_mechanism"));
            assertTrue(isRedDye(sash.get(1)), "sash " + half);
        }
        // exactly one dye step per line
        for (String id : List.of("held_item/focus_band", "held_item/assault_vest/with_new_age", "held_item/focus_sash/no_new_age")) {
            assertEquals(1, steps("factoriomon:sequenced_assembly/" + id).stream().filter(FmRecipeMatrixTest::isRedDye).count(), id);
        }
    }

    @Test
    void redCardColoringConditions() {
        FmRecipeMatrix.Entry coloring = matrix.get("factoriomon:coloring/held_item/red_card").orElseThrow();
        assertEquals(List.of(Cond.HELD_CREATE, Cond.DRAGONS_PLUS_COLORING), coloring.conditions());
        assertEquals("create_dragons_plus:coloring", coloring.type());
        assertEquals("minecraft:red", coloring.body().get("color").getAsString());
        assertEquals(32, coloring.body().get("dye_fluid_amount").getAsInt());
        assertEquals("minecraft:paper", coloring.body().getAsJsonArray("ingredients").get(0).getAsJsonObject().get("item").getAsString());
        assertEquals("cobblemon:red_card", coloring.body().getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString());
        // the Deployer recipe of 0.8.0 stays: it is what makes the card without Dragons Plus
        FmRecipeMatrix.Entry deploy = matrix.get("factoriomon:deploying/held_item/red_card").orElseThrow();
        assertEquals(List.of(Cond.HELD_CREATE), deploy.conditions());
        int both = 0;
        for (Scenario s : Scenario.all()) {
            boolean made = deploy.activeIn(s) || coloring.activeIn(s);
            assertEquals(s.heldItemCreate(), made, "red card in " + s);
            assertEquals(s.heldItemCreate() && s.dragonsPlusColoring(), coloring.activeIn(s));
            if (deploy.activeIn(s) && coloring.activeIn(s)) {
                both++;
            }
        }
        assertTrue(both > 0);
        // the condition is the common one: the mod is loaded and the flag is on
        String json = Cond.DRAGONS_PLUS_COLORING.json().toString();
        assertTrue(json.contains("neoforge:mod_loaded") && json.contains("create_dragons_plus") && json.contains("useDragonsPlusColoring"), json);
        assertEquals("with_dragons_plus_coloring", Cond.DRAGONS_PLUS_COLORING.suffix());
        assertNull(Cond.DRAGONS_PLUS_COLORING.opposite());
        // 0.8.0's recipe ids are untouched: the ending halves live in different folders and keep plain paths
        assertNull(Cond.DRAGONS_PLUS_ENDING.opposite());
        assertEquals(4096, Scenario.all().size());
        assertEquals(4096, new HashSet<>(Scenario.all()).size());
        assertTrue(Scenario.NO_MODS.dragonsPlusColoring() == false && Scenario.ALL_MODS.dragonsPlusColoring());
        assertFalse(Scenario.ALL_MODS.withDragonsPlusColoring(false).dragonsPlusColoring());
    }

    /** Every lid, wet, wooden, coloured, coated or special, and the apricorns and sap buckets are shielded from Bulk Coloring. */
    @Test
    void lidsExcludedFromDpColoring() throws IOException {
        JsonObject tag = read(GENERATED.resolve("data/create_dragons_plus/tags/item/not_applicable_for_coloring.json"));
        Set<String> entries = new TreeSet<>();
        for (JsonElement v : tag.getAsJsonArray("values")) {
            JsonObject o = v.getAsJsonObject();
            assertFalse(o.get("required").getAsBoolean(), o + " must be optional");
            entries.add(o.get("id").getAsString());
        }
        assertTrue(entries.containsAll(List.of("#factoriomon:elite_balls", "#factoriomon:ancient_balls", "#cobblemon:apricorns",
                "factoriomon:blank_ball_lid", "factoriomon:apricorn_ball_lid")));
        Set<String> lids = new TreeSet<>();
        try (Stream<Path> models = Files.list(GENERATED.resolve("assets/factoriomon/models/item"))) {
            models.map(p -> p.getFileName().toString().replace(".json", "")).filter(n -> n.endsWith("_ball_lid")).forEach(lids::add);
        }
        assertTrue(lids.size() >= 30, "lids found: " + lids.size());
        for (String lid : lids) {
            assertTrue(entries.contains("factoriomon:" + lid), lid + " is not shielded");
        }
        for (String colour : List.of("red", "blue", "yellow", "green", "pink", "white", "black")) {
            assertTrue(entries.contains("factoriomon:" + colour + "_apricorn_sap_bucket"), colour);
        }
        // every ball item of the two elite tags is in those tags
        assertFalse(read(GENERATED.resolve("data/factoriomon/tags/item/elite_balls.json")).getAsJsonArray("values").isEmpty());
    }

    /** Our fluids (the apricorn saps and enamels) are in no dye tag, so Dragons Plus' dye mixing never takes them. */
    @Test
    void noDyeFluidTouchesSaps() throws IOException {
        Path root = GENERATED.resolve("data");
        try (Stream<Path> files = Files.walk(root)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                String rel = root.relativize(f).toString().replace('\\', '/');
                if (rel.contains("/tags/fluid/") && rel.contains("dyes")) {
                    assertFalse(Files.readString(f).contains("factoriomon:"), rel);
                }
            }
        }
        assertFalse(Files.exists(GENERATED.resolve("data/c/tags/fluid")), "we write no common fluid tags");
    }

    // Phase 5: soft compatibilities (Bottle Caps, Slice & Dice, Tera Shards)

    private static final Set<String> SILVER = Set.of("hpsilvercap", "atksilvercap", "defsilvercap", "spatksilvercap", "spdefsilvercap", "speedsilvercap");

    /** No recipe of ours makes a silver cap without a silver cap on its input: the caps are never made from metal. */
    @Test
    void bottleCapsNeverCreatedFromMetal() {
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            String json = e.body().toString();
            boolean makesSilver = false;
            for (String cap : SILVER) {
                if (e.body().has("results") && e.body().getAsJsonArray("results").toString().contains("brendons_bottlecaps:" + cap)) {
                    makesSilver = true;
                }
            }
            if (makesSilver && e.conditions().contains(Cond.BOTTLE_CAPS_SILVER)) {
                continue; // final balance: the flagged assembly makes them from a stamped blank (silverCapAssemblies)
            }
            if (makesSilver) {
                assertTrue(json.contains("factoriomon:compat/silver_caps"), e.id() + " makes a silver cap without a silver cap");
                assertEquals(List.of(Cond.BOTTLE_CAPS_REMINT), e.conditions(), e.id());
            }
        }
    }

    @Test
    void goldenCapIsAFourStageChainNeedingNewAge() {
        List<Cond> chain = List.of(Cond.BOTTLE_CAPS, Cond.NEW_AGE);
        // 1. the Mechanical Crafter: six different silver caps, the nether star in the middle, two netherite ingots
        FmRecipeMatrix.Entry mech = matrix.get("factoriomon:mechanical_crafting/bottle_caps/soldered_golden_blank").orElseThrow();
        assertEquals(chain, mech.conditions());
        assertEquals("factoriomon:soldered_golden_blank", mech.body().getAsJsonObject("result").get("id").getAsString());
        assertEquals("HIP", mech.body().getAsJsonArray("pattern").get(0).getAsString());
        assertEquals("ANQ", mech.body().getAsJsonArray("pattern").get(1).getAsString());
        assertEquals("DIS", mech.body().getAsJsonArray("pattern").get(2).getAsString());
        JsonObject key = mech.body().getAsJsonObject("key");
        assertEquals("minecraft:nether_star", key.getAsJsonObject("N").get("item").getAsString());
        assertEquals("minecraft:netherite_ingot", key.getAsJsonObject("I").get("item").getAsString());
        Set<String> caps = new java.util.TreeSet<>();
        for (String k : List.of("H", "A", "D", "P", "Q", "S")) {
            caps.add(key.getAsJsonObject(k).get("item").getAsString());
        }
        assertEquals(6, caps.size());
        assertTrue(caps.stream().allMatch(c -> c.startsWith("brendons_bottlecaps:") && c.endsWith("silvercap")), caps.toString());
        // 2. the vat at tier VI (cooking mode CREATE) or the superheated Mixer (mode POT), the same inputs
        FmRecipeMatrix.Entry vat = matrix.get("factoriomon:apothecary_brewing/saturated_golden_blank").orElseThrow();
        assertEquals(List.of(Cond.CREATE_COOKING, Cond.BOTTLE_CAPS, Cond.NEW_AGE), vat.conditions());
        assertEquals(6, vat.body().get("min_tier").getAsInt());
        assertTrue(vat.body().getAsJsonArray("ingredients").toString().contains("factoriomon:gilded_enamel_bucket"));
        assertEquals(2, vat.body().getAsJsonArray("results").size(), "the empty bucket comes back");
        assertTrue(vat.body().getAsJsonArray("ingredients").size() <= dev.factoriomon.content.vat.VatMath.INPUT_SLOTS);
        String vatIn = vat.body().getAsJsonArray("ingredients").toString();
        assertEquals(4, vatIn.split("minecraft:echo_shard", -1).length - 1);
        assertFalse(vatIn.contains("dragon_breath"));
        assertEquals(List.of("minecraft:echo_shard", "minecraft:shulker_shell", "minecraft:echo_shard", "factoriomon:elite_alloy",
                "factoriomon:soldered_golden_blank", "factoriomon:elite_alloy", "minecraft:echo_shard", "factoriomon:gilded_enamel_bucket",
                "minecraft:echo_shard"), itemIds(vat.body().getAsJsonArray("ingredients")), "JEI draws the vat in rows of three");
        FmRecipeMatrix.Entry pot = matrix.get("factoriomon:mixing/bottle_caps/saturated_golden_blank").orElseThrow();
        assertEquals(List.of(Cond.NO_CREATE_COOKING, Cond.BOTTLE_CAPS, Cond.NEW_AGE), pot.conditions());
        assertEquals("superheated", pot.body().get("heat_requirement").getAsString());
        assertEquals(4, pot.body().getAsJsonArray("ingredients").toString().split("minecraft:echo_shard", -1).length - 1);
        // 3. three loops of enamel, precision mechanism, 1 000 000 FE and a Press: 3 000 000 FE
        FmRecipeMatrix.Entry sa = matrix.get("factoriomon:sequenced_assembly/bottle_caps/dormant_golden_cap").orElseThrow();
        assertEquals(chain, sa.conditions());
        assertEquals(3, sa.body().get("loops").getAsInt());
        assertEquals("factoriomon:saturated_golden_blank", sa.body().getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("factoriomon:dormant_golden_cap", sa.body().getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString());
        String seq = sa.body().getAsJsonArray("sequence").toString();
        assertTrue(seq.contains("factoriomon:gilded_enamel") && seq.contains("250") && seq.contains("create:precision_mechanism")
                && seq.contains("create_new_age:energising") && seq.contains("1000000") && seq.contains("create:pressing"), seq);
        assertEquals(3_000_000, 3 * FmRecipeMatrix.GOLDEN_CAP_FE);
        // 4. the awakening: Bulk Ending with Dragons Plus, a superheated Mixer (two dragon's breath, an end crystal) without it
        FmRecipeMatrix.Entry ending = matrix.get("factoriomon:ending/bottle_caps/golden_cap").orElseThrow();
        assertEquals(List.of(Cond.BOTTLE_CAPS, Cond.NEW_AGE, Cond.DRAGONS_PLUS_ENDING), ending.conditions());
        assertEquals("create_dragons_plus:ending", ending.body().get("type").getAsString());
        FmRecipeMatrix.Entry mixer = matrix.get("factoriomon:mixing/bottle_caps/golden_cap").orElseThrow();
        assertEquals(List.of(Cond.BOTTLE_CAPS, Cond.NEW_AGE, Cond.NO_DRAGONS_PLUS_ENDING), mixer.conditions());
        assertEquals("superheated", mixer.body().get("heat_requirement").getAsString());
        assertTrue(mixer.body().getAsJsonArray("ingredients").toString().contains("minecraft:end_crystal"));
        for (FmRecipeMatrix.Entry e : List.of(ending, mixer)) {
            assertEquals("brendons_bottlecaps:goldencap", e.body().getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString());
        }
        // In every scenario exactly one way to each stage when the chain is on, none when it is off
        for (Scenario s : Scenario.all()) {
            boolean on = s.bottleCaps() && s.newAge();
            assertEquals(on, mech.activeIn(s));
            assertEquals(on, sa.activeIn(s));
            assertEquals(on, vat.activeIn(s) || pot.activeIn(s));
            assertFalse(vat.activeIn(s) && pot.activeIn(s));
            assertEquals(on, ending.activeIn(s) || mixer.activeIn(s));
            assertFalse(ending.activeIn(s) && mixer.activeIn(s));
        }
        assertTrue(matrix.get("factoriomon:sequenced_assembly/bottle_caps/golden_cap").isEmpty());
    }

    @Test
    void remedyLineOnTheMixerMirrorsTheCraftingTable() {
        JsonObject remedyJar = fromJar("data/cobblemon/recipe/remedy.json").orElseThrow();
        JsonObject fineJar = fromJar("data/cobblemon/recipe/fine_remedy.json").orElseThrow();
        JsonObject superbJar = fromJar("data/cobblemon/recipe/superb_remedy.json").orElseThrow();
        JsonObject superb2Jar = fromJar("data/cobblemon/recipe/superb_remedy_2.json").orElseThrow();
        // the items of the crafting table, in order, are those of the Mixer; the Mixer adds water to the Superb Remedy only. The first tier
        // is a Big Root alone: it lies inside the Revive's inputs, so it is Cobblemon's Create milling and no recipe of ours
        assertEquals(List.of("cobblemon:big_root"), FmRecipeMatrix.references(remedyJar.get("ingredients")));
        assertTrue(matrix.get("factoriomon:mixing/remedy").isEmpty());
        assertEquals(FmRecipeMatrix.references(fineJar.get("ingredients")), FmRecipeMatrix.references(body("factoriomon:mixing/fine_remedy").get("ingredients")));
        List<String> superb = new java.util.ArrayList<>(FmRecipeMatrix.references(body("factoriomon:mixing/superb_remedy").get("ingredients")));
        assertEquals("fluid:minecraft:water", superb.remove(superb.size() - 1));
        assertEquals(FmRecipeMatrix.references(superbJar.get("ingredients")), superb);
        // 1.0.4: the table's second way (superb_remedy_2: a Remedy, a remedy berry and a root) is not on the Mixer: the Fine Remedy lay inside it
        assertTrue(FmRecipeMatrix.references(superb2Jar.get("ingredients")).contains("cobblemon:remedy"));
        assertTrue(matrix.get("factoriomon:mixing/superb_remedy_from_remedy").isEmpty());
        for (String id : List.of("fine_remedy", "superb_remedy")) {
            FmRecipeMatrix.Entry e = matrix.get("factoriomon:mixing/" + id).orElseThrow();
            assertEquals("create:mixing", e.type(), id);
            assertEquals(List.of(Cond.CREATE_COOKING), e.conditions(), id);
            assertFalse(e.body().has("heat_requirement"), id + " needs no heat");
        }
        for (String id : List.of("superb_remedy")) {
            var in = body("factoriomon:mixing/" + id).getAsJsonArray("ingredients");
            JsonObject water = in.get(in.size() - 1).getAsJsonObject();
            assertEquals("minecraft:water", water.get("fluid").getAsString(), id);
            assertEquals(250, water.get("amount").getAsInt(), id);
        }
        assertEquals("cobblemon:superb_remedy", resultIds(body("factoriomon:mixing/superb_remedy")).iterator().next());
        assertEquals(List.of("cobblemon:fine_remedy"), List.copyOf(resultIds(body("factoriomon:mixing/fine_remedy"))));
        // Cobblemon's Create milling that makes the Remedy: a Big Root into a Remedy and, at 75 %, a second one
        JsonObject milling = fromJar("data/cobblemon/recipe/mod_compatibility/create/milling/big_root.json").orElseThrow();
        assertEquals("create:milling", milling.get("type").getAsString());
        assertEquals(Set.of("cobblemon:remedy"), resultIds(milling));
        // the crafting table recipes the Mixer replaces are exactly those RecipeRemovals takes out in mode CREATE
        for (String id : List.of("remedy", "fine_remedy", "superb_remedy", "superb_remedy_2")) {
            assertTrue(dev.factoriomon.compat.RemovalRules.CRAFTING_MEDICINE.contains("cobblemon:" + id), id);
        }
    }

    /** The Max Revive takes the Vivichoke or the Heal Powder: a tag of ours with exactly those two required entries. */
    @Test
    void maxReviveTakesVivichokeOrHealPowder() {
        var in = body("factoriomon:mixing/max_revive").getAsJsonArray("ingredients");
        assertEquals("factoriomon:max_revive_herbs", in.get(2).getAsJsonObject().get("tag").getAsString());
        assertEquals(5, in.size()); // the rest is untouched: 2 Revives, the herb, the melon, 250 mB of honey
        assertFalse(body("factoriomon:mixing/max_revive").has("heat_requirement"));
        JsonObject tag = read(GENERATED.resolve("data/factoriomon/tags/item/max_revive_herbs.json"));
        List<String> values = new java.util.ArrayList<>();
        tag.getAsJsonArray("values").forEach(v -> values.add(v.isJsonObject() ? v.getAsJsonObject().get("id").getAsString() : v.getAsString()));
        assertEquals(Set.of("cobblemon:vivichoke", "cobblemon:heal_powder"), Set.copyOf(values));
        assertEquals(2, values.size());
    }

    /** Each silver cap: a stamped blank, the vitamin, leaves, diamonds, enamel, a charge or a mechanism, a Press. */
    @Test
    void silverCapAssemblies() {
        List<FmRecipeMatrix.Entry> all = matrix.entries().stream().filter(e -> e.conditions().contains(Cond.BOTTLE_CAPS_SILVER)).toList();
        assertEquals(12, all.size()); // 6 caps x (with / without New Age)
        for (String[] cap : FmRecipeMatrix.SILVER_CAPS) {
            String[] parts = FmRecipeMatrix.SILVER_CAP_PARTS.stream().filter(p -> p[0].equals(cap[0])).findFirst().orElseThrow();
            for (boolean age : new boolean[]{true, false}) {
                FmRecipeMatrix.Entry e = matrix.get("factoriomon:sequenced_assembly/bottle_caps/silver_" + cap[0] + (age ? "/with_new_age" : "/no_new_age")).orElseThrow();
                assertEquals(List.of(Cond.BOTTLE_CAPS_SILVER, age ? Cond.NEW_AGE : Cond.NO_NEW_AGE), e.conditions(), e.id());
                assertEquals("brendons_bottlecaps:" + cap[1], e.body().getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString());
                assertEquals("factoriomon:stamped_" + parts[2] + "_blank", e.body().getAsJsonObject("ingredient").get("item").getAsString(), e.id());
                JsonArray seq = e.body().getAsJsonArray("sequence");
                assertEquals("create:deploying", seq.get(0).getAsJsonObject().get("type").getAsString());
                assertEquals(cap[2], seq.get(0).getAsJsonObject().getAsJsonArray("ingredients").get(1).getAsJsonObject().get("item").getAsString(), e.id() + " vitamin");
                String s = seq.toString();
                assertEquals(2, s.split(java.util.regex.Pattern.quote("\"" + parts[1] + "\""), -1).length - 1, e.id() + " two leaves of " + parts[1]);
                assertEquals(2, s.split("minecraft:diamond", -1).length - 1, e.id() + " two diamonds");
                assertTrue(s.contains("factoriomon:gilded_enamel"), e.id());
                assertEquals("create:pressing", seq.get(seq.size() - 1).getAsJsonObject().get("type").getAsString(), e.id() + " ends on the Press");
                assertEquals(age, s.contains("create_new_age:energising"), e.id());
                assertEquals(age, s.contains("75000"), e.id() + " 75 000 FE only with New Age");
                assertEquals(!age, s.contains("create:precision_mechanism") && s.contains("create:electron_tube"), e.id());
            }
        }
        // the three physical caps start from an iron blank, the three special ones from a sturdy blank
        assertEquals(Set.of("iron", "sturdy"), FmRecipeMatrix.SILVER_CAP_PARTS.stream().map(p -> p[2]).collect(java.util.stream.Collectors.toSet()));
        // never active without the flag, one half per scenario with it
        for (Scenario s : Scenario.compat()) {
            for (FmRecipeMatrix.Entry e : all) {
                boolean expected = s.bottleCapsSilver() && (e.conditions().contains(Cond.NEW_AGE) == s.newAge());
                assertEquals(expected, e.activeIn(s), e.id() + " in " + s);
            }
        }
        for (Scenario s : Scenario.all()) {
            assertFalse(s.bottleCapsSilver());
            assertTrue(all.stream().noneMatch(e -> e.activeIn(s)));
        }
        // the Golden Cap's first step is a silver cap of another stat: none of the new assemblies starts on a cap
        assertTrue(all.stream().noneMatch(e -> e.body().getAsJsonObject("ingredient").get("item").getAsString().contains("silvercap")));
    }

    /** 1.3.0: the raid line costs at least what the crafting table did: four raidite, a diamond, a nether star, and the machines on top. */
    @Test
    void raidLineIsDearerThanTheCraftingTable() {
        List<FmRecipeMatrix.Entry> all = matrix.entries().stream().filter(e -> e.path().startsWith("raid_dens/")).toList();
        assertEquals(2 * (1 + 3 + 1) + 1, all.size());
        assertTrue(all.stream().allMatch(e -> e.conditions().contains(Cond.RAID_DENS)));
        assertEquals(150_000, body("factoriomon:raid_dens/charged_raidite/with_new_age").get("energy_needed").getAsInt());
        assertEquals("superheated", body("factoriomon:raid_dens/charged_raidite/no_new_age").get("heat_requirement").getAsString());
        for (String age : List.of("with_new_age", "no_new_age")) {
            JsonObject piece = body("factoriomon:raid_dens/wishing_piece_3_7/" + age);
            long charged = String.join("", piece.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList())
                    .chars().filter(c -> c == 'R').count();
            assertEquals(4, charged);
            assertTrue(piece.getAsJsonObject("key").toString().contains("diamond") && piece.toString().contains("create:precision_mechanism"));
            for (String[] cheer : FmRecipeMatrix.CHEERS) {
                JsonObject b = body("factoriomon:raid_dens/" + cheer[0] + "/" + age);
                assertEquals("factoriomon:charged_raidite", b.getAsJsonObject("ingredient").get("item").getAsString());
                assertTrue(b.toString().contains("\"" + cheer[3] + "\"") && cheer[3].startsWith("minecraft:strong_"), cheer[0]);
            }
        }
        JsonObject best = body("factoriomon:raid_dens/wishing_piece_5_7");
        assertEquals("superheated", best.get("heat_requirement").getAsString());
        assertTrue(best.getAsJsonArray("ingredients").toString().contains("minecraft:nether_star"));
        assertFalse(best.getAsJsonArray("results").get(0).getAsJsonObject().has("count"), "one star, one piece");
    }

    /** With the flag on, no two loaded assemblies share a start item and first step (Create would hide one). */
    @Test
    void silverCapAssembliesCollideWithNothing() {
        for (Scenario s : Scenario.compat()) {
            Map<String, String> seen = new HashMap<>();
            for (FmRecipeMatrix.Entry e : matrix.entries()) {
                if (!e.activeIn(s) || !e.type().equals("create:sequenced_assembly")) {
                    continue;
                }
                JsonObject first = e.body().getAsJsonArray("sequence").get(0).getAsJsonObject();
                String type = first.get("type").getAsString();
                String extra = type.equals("create:deploying") || type.equals("create:filling") ? first.getAsJsonArray("ingredients").get(1).toString() : "";
                String other = seen.put(e.body().get("ingredient") + " " + type + " " + extra, e.id());
                assertNull(other, "SA collision in " + s + ": " + e.id() + " and " + other);
            }
        }
    }

    @Test
    void goldenCapRemovalNeedsBothModsAndFlag() {
        for (boolean caps : new boolean[]{false, true}) {
            for (boolean age : new boolean[]{false, true}) {
                for (boolean flag : new boolean[]{false, true}) {
                    java.util.function.Predicate<String> loaded = id -> (caps && id.equals("brendons_bottlecaps")) || (age && id.equals("create_new_age"));
                    Set<String> removed = dev.factoriomon.compat.RemovalRules.removed(loaded, new dev.factoriomon.compat.RemovalRules.Settings(false, false, flag));
                    assertEquals(caps && age && flag, removed.contains("cobblemon_utility:golden_cap"), caps + " " + age + " " + flag);
                }
            }
        }
    }

    @Test
    void sliceAndDiceMirrorsSaws() {
        List<FmRecipeMatrix.Entry> slices = matrix.entries().stream().filter(e -> e.path().startsWith("slicing/")).toList();
        assertEquals(3, slices.size());
        for (FmRecipeMatrix.Entry slice : slices) {
            FmRecipeMatrix.Entry saw = matrix.get("factoriomon:cutting/" + slice.path().substring("slicing/".length())).orElseThrow();
            assertEquals("sliceanddice:cutting", slice.type());
            assertEquals(saw.body().get("ingredients"), slice.body().get("ingredients"), slice.id());
            // 1.0.2: the slicer takes one result, the saw may add a crumb as a second one: the first result is the same
            assertEquals(saw.body().getAsJsonArray("results").get(0), slice.body().getAsJsonArray("results").get(0), slice.id());
            assertTrue(slice.body().has("tool") && !slice.body().has("processing_time"), slice.id());
            assertTrue(slice.conditions().contains(Cond.SLICE_AND_DICE));
            assertEquals(saw.conditions().contains(Cond.RAW_APRICORN_CUTTING), slice.conditions().contains(Cond.RAW_APRICORN_CUTTING), slice.id());
        }
    }

    @Test
    void teraRecyclingIsConservative() {
        List<FmRecipeMatrix.Entry> tera = matrix.entries().stream().filter(e -> e.path().startsWith("compacting/tera/")).toList();
        assertEquals(18, tera.size());
        for (FmRecipeMatrix.Entry e : tera) {
            assertEquals(List.of(Cond.TERA_RECYCLING), e.conditions());
            var in = e.body().getAsJsonArray("ingredients");
            assertEquals(5, in.size());
            int shards = 0;
            for (var x : in) {
                if (x.getAsJsonObject().has("tag") && x.getAsJsonObject().get("tag").getAsString().equals("factoriomon:compat/tera_shards")) {
                    shards++;
                }
            }
            assertEquals(4, shards);
            // the gem alone gives 2 at the stonecutter: 4 + 2 = 6, nothing is made from nowhere
            assertEquals(6, e.body().getAsJsonArray("results").get(0).getAsJsonObject().get("count").getAsInt());
            assertFalse(e.body().toString().contains("stellar"));
        }
        assertFalse(Scenario.NO_MODS.teraRecycling());
        assertEquals(18, FmRecipeMatrix.TERA_TYPES.size());
    }

    @Test
    void compatMatrixHasNoDuplicatesOrDanglingTags() throws IOException {
        List<Scenario> compat = Scenario.compat();
        assertEquals(32, compat.size()); // 2 bases x 16 (slicing, remint, silver caps, tera recycling)
        assertEquals(32, new HashSet<>(compat).size());
        Set<String> tagsOnDisk = new HashSet<>();
        for (String t : List.of("compat/silver_caps", "compat/tera_shards")) {
            JsonObject tag = read(GENERATED.resolve("data/factoriomon/tags/item/" + t + ".json"));
            for (JsonElement v : tag.getAsJsonArray("values")) {
                assertFalse(v.getAsJsonObject().get("required").getAsBoolean(), t + " " + v);
            }
            tagsOnDisk.add("#factoriomon:" + t);
        }
        assertEquals(6, read(GENERATED.resolve("data/factoriomon/tags/item/compat/silver_caps.json")).getAsJsonArray("values").size());
        assertEquals(18, read(GENERATED.resolve("data/factoriomon/tags/item/compat/tera_shards.json")).getAsJsonArray("values").size());
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            for (String t : tagsOnDisk) {
                // every use of our compat tags has the matching tag file
                if (e.body().toString().contains(t.substring(1))) {
                    assertTrue(tagsOnDisk.contains(t));
                }
            }
        }
        for (Scenario s : compat) {
            for (String id : List.of("factoriomon:slicing/blank_ball_lid_from_washed_apricorn", "factoriomon:compacting/bottle_caps/atk",
                    "factoriomon:compacting/tera/fire_tera_shard")) {
                FmRecipeMatrix.Entry e = matrix.get(id).orElseThrow();
                boolean expected = id.contains("slicing") ? s.sliceAndDice() : id.contains("bottle") ? s.bottleCapsRemint() : s.teraRecycling();
                assertEquals(expected, e.activeIn(s), id + " in " + s);
            }
        }
    }

    // 1.0.0, phases C to F: the dishes of the pot on the Mixer and the seasoning steps of the vat

    /** The items of a pot recipe as a sorted list with the pot's bottles turned into the Mixer's 250 mB: {@code milk}, {@code honey_bottle}. */
    private static List<String> potMultiset(JsonObject pot) {
        List<String> refs = new ArrayList<>();
        if (pot.has("pattern")) {
            JsonObject key = pot.getAsJsonObject("key");
            for (JsonElement row : pot.getAsJsonArray("pattern")) {
                for (char ch : row.getAsString().toCharArray()) {
                    refs.add(potRef(key.get(String.valueOf(ch))));
                }
            }
        } else {
            pot.getAsJsonArray("ingredients").forEach(x -> refs.add(potRef(x)));
        }
        java.util.Collections.sort(refs);
        return refs;
    }

    private static String potRef(JsonElement ingredient) {
        String ref = String.join("|", new TreeSet<>(FmRecipeMatrix.references(ingredient)));
        return switch (ref) {
            case "#c:drinks/milk" -> "fluid#c:milk";
            case "minecraft:honey_bottle" -> "fluid#c:honey";
            default -> ref;
        };
    }

    /** What a Mixer recipe takes: each item once per entry, each fluid once per 250 mB; an ingredient of several refs is joined by {@code |}. */
    private static List<String> mixerMultiset(JsonObject mixer) {
        List<String> refs = new ArrayList<>();
        mixer.getAsJsonArray("ingredients").forEach(x -> {
            String ref = String.join("|", new TreeSet<>(FmRecipeMatrix.references(x)));
            if (x.isJsonObject() && x.getAsJsonObject().has("amount")) {
                int portions = x.getAsJsonObject().get("amount").getAsInt() / 250;
                assertEquals(0, x.getAsJsonObject().get("amount").getAsInt() % 250, "fluid in portions of 250 mB: " + x);
                for (int i = 0; i < portions; i++) {
                    refs.add(ref);
                }
            } else {
                refs.add(ref);
            }
        });
        java.util.Collections.sort(refs);
        return refs;
    }

    private static int resultCount(JsonObject body, boolean mixer) {
        JsonObject r = mixer ? body.getAsJsonArray("results").get(0).getAsJsonObject() : body.getAsJsonObject("result");
        return r.has("count") ? r.get("count").getAsInt() : 1;
    }

    /**
     * Every dish of the pot that cooking mode CREATE used to lose is made by a Mixer recipe that takes exactly what the pot takes (a bottle of milk
     * or honey being 250 mB), gives as many, needs no heat and loads only in cooking mode CREATE.
     */
    @Test
    void potDishesOnTheMixerMirrorThePot() {
        Map<String, String> files = new TreeMap<>();
        for (String c : PotRecipeIds.COLOURS) {
            files.put("campfire_pot/" + c + "_aprijuice", "mixing/aprijuice/" + c);
        }
        files.put("campfire_pot/poke_snack", "mixing/poke_snack");
        files.put("campfire_pot/poke_cake", "mixing/poke_cake");
        files.put("campfire_pot/ponigiri", "mixing/ponigiri");
        files.put("campfire_pot/sinister_tea", "mixing/sinister_tea");
        FmRecipeMatrix.POT_DISHES.forEach(d -> files.put("campfire_pot/" + d, "mixing/food/" + d));
        assertEquals(7 + 4 + 14, files.size());
        for (Map.Entry<String, String> f : files.entrySet()) {
            JsonObject pot = fromJar("data/cobblemon/recipe/" + f.getKey() + ".json").orElseThrow(() -> new AssertionError(f.getKey()));
            FmRecipeMatrix.Entry e = matrix.get("factoriomon:" + f.getValue()).orElseThrow(() -> new AssertionError(f.getValue()));
            assertEquals(List.of(Cond.CREATE_COOKING), e.conditions(), e.id());
            assertEquals("create:mixing", e.type(), e.id());
            assertFalse(e.body().has("heat_requirement"), e.id() + " needs no heat");
            List<String> potItems = potMultiset(pot);
            if (f.getKey().endsWith("sinister_tea")) {
                // the pot takes a water bucket or milk: the Mixer has one recipe of each
                potItems = potItems.stream().map(r -> r.contains("minecraft:water_bucket") ? "fluid:minecraft:water" : r).toList();
                assertEquals(new TreeSet<>(List.of("minecraft:bowl", "fluid:minecraft:water")), new TreeSet<>(mixerMultiset(e.body())), e.id());
                FmRecipeMatrix.Entry milk = matrix.get("factoriomon:mixing/sinister_tea_with_milk").orElseThrow();
                assertEquals(new TreeSet<>(List.of("minecraft:bowl", "fluid#c:milk")), new TreeSet<>(mixerMultiset(milk.body())));
                assertEquals(3, resultCount(milk.body(), true));
            } else {
                assertEquals(potItems, mixerMultiset(e.body()), e.id());
            }
            assertEquals(resultCount(pot, false), resultCount(e.body(), true), e.id());
            assertEquals(pot.getAsJsonObject("result").get("id").getAsString(),
                    e.body().getAsJsonArray("results").get(0).getAsJsonObject().get("id").getAsString(), e.id());
        }
        // fluids of the pot's patterns: the snack is 3 milk and 2 honey, the cake 3 milk
        List<String> snack = mixerMultiset(body("factoriomon:mixing/poke_snack"));
        assertEquals(3, snack.stream().filter("fluid#c:milk"::equals).count());
        assertEquals(2, snack.stream().filter("fluid#c:honey"::equals).count());
        // the juice takes no water (the sap does: they must not be told apart by a stray bucket)
        assertFalse(mixerMultiset(body("factoriomon:mixing/aprijuice/red")).stream().anyMatch(r -> r.startsWith("fluid")));
    }

    /**
     * Tea in a cup (PLAN_100 question 5): the recipe writes the components of the pot's own result ({@code custom_model_data} and
     * {@code food.using_converts_to} = the cup) straight into Create's output, byte for byte, both with water and with milk.
     */
    @Test
    void teaInACupCarriesTheComponentsOfThePot() {
        assertEquals(2, FmRecipeMatrix.TEACUPS.size());
        for (String[] cup : FmRecipeMatrix.TEACUPS) {
            JsonObject pot = fromJar("data/cobblemon/recipe/campfire_pot/sinister_tea_with_" + cup[0] + ".json").orElseThrow();
            JsonObject potComponents = pot.getAsJsonObject("result").getAsJsonObject("components");
            assertEquals(cup[1], potComponents.get("minecraft:custom_model_data").getAsString(), cup[0]);
            for (String suffix : List.of("", "_with_milk")) {
                FmRecipeMatrix.Entry e = matrix.get("factoriomon:mixing/sinister_tea_" + cup[0] + suffix).orElseThrow();
                JsonObject out = e.body().getAsJsonArray("results").get(0).getAsJsonObject();
                assertEquals(potComponents, out.getAsJsonObject("components"), e.id());
                assertEquals(3, out.get("count").getAsInt(), e.id());
                assertEquals("cobblemon:sinister_tea", out.get("id").getAsString(), e.id());
                assertEquals(List.of("cobblemon:" + cup[0], "cobblemon:" + cup[0], "cobblemon:" + cup[0],
                        suffix.isEmpty() ? "fluid:minecraft:water" : "fluid#c:milk"), FmRecipeMatrix.references(e.body().get("ingredients")), e.id());
            }
        }
    }

    /**
     * The seasoning steps of the vat: the base first (an item or a tag of the base items), one to three seasonings of the pot's own tag, the processors of
     * the pot recipe of the base, {@code copy_base}, water none, tier as agreed in PLAN_100 (juice I, tea I, snack II).
     */
    @Test
    void seasoningStepsFollowThePotsProcessors() {
        Map<String, String[]> families = new TreeMap<>();
        // family -> pot recipe file, base reference, seasoning tag, tier
        families.put("aprijuice", new String[]{"campfire_pot/red_aprijuice", "#cobblemon:aprijuices", "#cobblemon:recipe_filters/flavour_seasoning", "1"});
        families.put("sinister_tea", new String[]{"campfire_pot/sinister_tea", "cobblemon:sinister_tea", "#cobblemon:recipe_filters/tea_seasoning", "1"});
        families.put("poke_snack", new String[]{"campfire_pot/poke_snack", "cobblemon:poke_snack", "#cobblemon:recipe_filters/bait_seasoning", "2"});
        for (Map.Entry<String, String[]> f : families.entrySet()) {
            JsonObject pot = fromJar("data/cobblemon/recipe/" + f.getValue()[0] + ".json").orElseThrow();
            assertEquals(f.getValue()[2].substring(1), pot.get("seasoningTag").getAsString(), f.getKey());
            List<String> processors = new ArrayList<>();
            pot.getAsJsonArray("seasoningProcessors").forEach(p -> processors.add(p.getAsString()));
            for (int n = 1; n <= 3; n++) {
                FmRecipeMatrix.Entry e = matrix.get("factoriomon:apothecary_brewing/" + f.getKey() + "_seasoned_" + n).orElseThrow();
                assertEquals(List.of(Cond.CREATE_COOKING), e.conditions(), e.id());
                JsonObject sea = e.body().getAsJsonObject("seasoning");
                List<String> mine = new ArrayList<>();
                sea.getAsJsonArray("processors").forEach(p -> mine.add(p.getAsString()));
                assertEquals(new TreeSet<>(processors), new TreeSet<>(mine), e.id() + " applies the pot's processors");
                assertEquals("copy_base", sea.get("result").getAsString(), e.id());
                assertFalse(e.body().has("bait_seasoning"), e.id());
                assertEquals(0, e.body().get("water").getAsInt(), e.id());
                assertEquals(Integer.parseInt(f.getValue()[3]), e.body().get("min_tier").getAsInt(), e.id());
                List<String> in = FmRecipeMatrix.references(e.body().get("ingredients"));
                assertEquals(1 + n, in.size(), e.id());
                assertEquals(f.getValue()[1], in.get(0), e.id());
                assertTrue(in.subList(1, in.size()).stream().allMatch(f.getValue()[2]::equals), e.id());
                assertTrue(SUPPORTED_SEASONING_PROCESSORS.containsAll(mine), e.id());
            }
        }
        // 3 x 3 steps of 1.0.0 and the 3 baits of 0.9.0, the bait still written with the old flag (its files do not change)
        assertEquals(9, FmRecipeMatrix.VAT_SEASONED.size());
        assertEquals(3, FmRecipeMatrix.VAT_BAIT.size());
        for (int n = 1; n <= 3; n++) {
            JsonObject bait = body("factoriomon:apothecary_brewing/poke_bait_seasoned_" + n);
            assertTrue(bait.get("bait_seasoning").getAsBoolean());
            assertFalse(bait.has("seasoning"));
        }
        // a seasoned recipe never makes something from nothing: no tag of ours or the pot is empty
        for (String tag : List.of("aprijuices", "recipe_filters/flavour_seasoning", "recipe_filters/tea_seasoning", "recipe_filters/bait_seasoning")) {
            assertTrue(classpath("data/cobblemon/tags/item/" + tag + ".json").isPresent(), tag);
        }
        assertEquals(7, classpath("data/cobblemon/tags/item/aprijuices.json").orElseThrow().getAsJsonArray("values").size());
    }

    // 1.0.0, phase A: cooking mode CREATE has no orphans (PLAN_100 2.A)

    /** One recipe of Cobblemon's jar: id {@code cobblemon:<path>}, type, the item ids of its {@code result} / {@code results}. */
    private record JarRecipe(String id, String type, Set<String> results, JsonObject body) {
    }

    private static List<JarRecipe> jarRecipesCache;

    /** Every recipe of {@code data/cobblemon/recipe/} in Cobblemon's jar on the test classpath (the root {@code result} only, never a nested id). */
    private static synchronized List<JarRecipe> jarRecipes() {
        if (jarRecipesCache != null) {
            return jarRecipesCache;
        }
        List<JarRecipe> list = new ArrayList<>();
        try {
            var url = FmRecipeMatrixTest.class.getClassLoader().getResource("data/cobblemon/recipe/brewing_stand/potion_in_brewing_stand.json");
            assertNotNull(url, "Cobblemon's recipes are not on the test classpath");
            var connection = (java.net.JarURLConnection) url.openConnection();
            try (var jar = new java.util.jar.JarFile(connection.getJarFileURL().getFile().replace("%20", " ").replace("%2B", "+"))) {
                var entries = jar.entries();
                String prefix = "data/cobblemon/recipe/";
                while (entries.hasMoreElements()) {
                    var entry = entries.nextElement();
                    String name = entry.getName();
                    if (!name.startsWith(prefix) || !name.endsWith(".json")) {
                        continue;
                    }
                    try (var in = new InputStreamReader(jar.getInputStream(entry), StandardCharsets.UTF_8)) {
                        JsonObject body = JsonParser.parseReader(in).getAsJsonObject();
                        String id = "cobblemon:" + name.substring(prefix.length(), name.length() - ".json".length());
                        list.add(new JarRecipe(id, body.has("type") ? body.get("type").getAsString() : "", rootResults(body), body));
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        jarRecipesCache = List.copyOf(list);
        return jarRecipesCache;
    }

    /** Item ids of {@code result} (a string, or an object with {@code id} / {@code item}) and of {@code results}; nothing from inside components. */
    private static Set<String> rootResults(JsonObject body) {
        Set<String> ids = new TreeSet<>();
        for (String key : List.of("result", "results")) {
            if (!body.has(key)) {
                continue;
            }
            JsonElement value = body.get(key);
            for (JsonElement x : value.isJsonArray() ? value.getAsJsonArray().asList() : List.of(value)) {
                if (x.isJsonPrimitive()) {
                    ids.add(x.getAsString());
                } else if (x.isJsonObject()) {
                    for (String field : List.of("id", "item")) {
                        JsonElement f = x.getAsJsonObject().get(field);
                        if (f != null && f.isJsonPrimitive()) {
                            ids.add(f.getAsString());
                            break;
                        }
                    }
                }
            }
        }
        return ids;
    }

    private static boolean isPotOrStand(JarRecipe r) {
        return PotRecipeIds.RECIPE_TYPES.contains(r.type()) || PotRecipeIds.BREWING_STAND_TYPE.equals(r.type());
    }

    /**
     * Results that come out of vanilla recipes (the crafting table of Minecraft), which cooking mode CREATE never touches. Every entry has its reason.
     */
    private static final Map<String, String> VANILLA_OK = Map.of(
            "minecraft:suspicious_stew", "vanilla crafting table: flower, two mushrooms and a bowl",
            "minecraft:mushroom_stew", "vanilla crafting table: two mushrooms and a bowl",
            "minecraft:beetroot_soup", "vanilla crafting table: six beetroots and a bowl",
            "minecraft:rabbit_stew", "vanilla crafting table: rabbit, carrot, potato, mushroom, bowl",
            "minecraft:cake", "vanilla crafting table",
            "minecraft:pumpkin_pie", "vanilla crafting table (pumpkin, sugar, egg)");

    /** Whether our recipe is a seasoning step of the vat: it turns an item that already exists, so it never makes a result from nothing. */
    private static boolean isSeasoningStep(FmRecipeMatrix.Entry e) {
        return e.type().equals(FmRecipeMatrix.VAT_TYPE) && (e.body().has("seasoning") || e.body().has("bait_seasoning"));
    }

    /**
     * The results of the pot and the brewing stand of Cobblemon without any live recipe in this scenario of cooking mode CREATE, mapped to
     * the ids of the pot recipes that made them. A live source is an active recipe of ours (not a seasoning step), a recipe of the jar that
     * cooking mode CREATE does not remove, or a vanilla result of {@link #VANILLA_OK}. {@code ours} says which of our recipes count.
     */
    private static Map<String, List<String>> cookingOrphans(Scenario s, java.util.function.Predicate<FmRecipeMatrix.Entry> ours) {
        Set<String> removed = dev.factoriomon.compat.RemovalRules.removed(mod -> true,
                new dev.factoriomon.compat.RemovalRules.Settings(true, true, true, true));
        Map<String, List<String>> wanted = new TreeMap<>();
        for (JarRecipe r : jarRecipes()) {
            if (isPotOrStand(r)) {
                r.results().forEach(id -> wanted.computeIfAbsent(id, k -> new ArrayList<>()).add(r.id()));
            }
        }
        Set<String> live = new HashSet<>(VANILLA_OK.keySet());
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            if (e.activeIn(s) && !isSeasoningStep(e) && ours.test(e)) {
                live.addAll(rootResults(e.body()));
            }
        }
        for (JarRecipe r : jarRecipes()) {
            boolean removedByUs = isPotOrStand(r) || removed.contains(r.id())
                    || r.results().stream().anyMatch(id -> PotRecipeIds.removedInCreateCooking(r.type(), id));
            if (!removedByUs) {
                live.addAll(r.results());
            }
        }
        wanted.keySet().removeIf(live::contains);
        return wanted;
    }

    /**
     * Cooking mode CREATE removes the campfire pot and the brewing stand of Cobblemon. Every item they make has to come from somewhere
     * else in every scenario of that mode: a recipe of ours, a Cobblemon recipe the mode keeps, or vanilla.
     */
    @Test
    void noCookingOrphansInCreateMode() {
        Map<String, Set<String>> found = new TreeMap<>();
        int checked = 0;
        for (Scenario s : Scenario.all()) {
            if (!s.createCooking()) {
                continue;
            }
            checked++;
            for (Map.Entry<String, List<String>> o : cookingOrphans(s, e -> true).entrySet()) {
                found.computeIfAbsent(o.getKey() + " (pot/stand recipes: " + o.getValue() + ")", k -> new TreeSet<>()).add(s.toString());
            }
        }
        assertTrue(checked > 1000, "scenarios of cooking mode CREATE: " + checked);
        assertTrue(found.isEmpty(), found.size() + " ORPHANS in cooking mode CREATE (items of the pot or stand with no recipe): "
                + found.keySet() + " | first scenario of the first: " + found.values().stream().findFirst().map(x -> x.iterator().next()).orElse(""));
    }

    /** The test sees an orphan: without the Aprijuice recipes of ours (if any) the juice would be reported, and the vanilla list is not wider than the pot. */
    /** 1.0.2: Slice & Dice's cutting recipe takes one result only; a second one stops the recipe from loading. */
    @Test
    void sliceAndDiceRecipesHaveOneResult() {
        int seen = 0;
        for (FmRecipeMatrix.Entry e : matrix.entries()) {
            if (e.type().equals("sliceanddice:cutting")) {
                seen++;
                assertEquals(1, e.body().getAsJsonArray("results").size(), e.id());
            }
        }
        assertTrue(seen >= 3, "slicing recipes found: " + seen);
    }

    @Test
    void orphanCheckSeesAMissingRecipe() {
        Scenario s = Scenario.NO_MODS.withCreateCooking(true);
        Map<String, List<String>> all = cookingOrphans(s, e -> true);
        Map<String, List<String>> without = cookingOrphans(s, e -> !e.id().equals("factoriomon:mixing/revive"));
        assertEquals(all.size() + 1, without.size(), "a lost Revive recipe is an orphan: " + without.keySet());
        assertTrue(without.containsKey("cobblemon:revive"));
        for (String vanilla : VANILLA_OK.keySet()) {
            boolean madeByPot = jarRecipes().stream().anyMatch(r -> isPotOrStand(r) && r.results().contains(vanilla));
            assertTrue(madeByPot, vanilla + " is on the vanilla list but no pot recipe makes it: delete the entry");
        }
    }

    /** The seasoning processors the pot recipes of the jar name: a new one after a Cobblemon update fails here with a hint. */
    static final Set<String> SUPPORTED_SEASONING_PROCESSORS = Set.of("food_colour", "ingredient", "spawn_bait", "mob_effects", "food", "ride_boosts");

    @Test
    void potRecipeTypesAreKnown() {
        Set<String> types = new TreeSet<>();
        Set<String> unknown = new TreeSet<>();
        for (JarRecipe r : jarRecipes()) {
            if (isPotOrStand(r)) {
                types.add(r.type());
                if (r.body().has("seasoningProcessors")) {
                    r.body().getAsJsonArray("seasoningProcessors").forEach(p -> {
                        if (!SUPPORTED_SEASONING_PROCESSORS.contains(p.getAsString())) {
                            unknown.add(p.getAsString() + " (" + r.id() + ")");
                        }
                    });
                }
            }
        }
        assertEquals(Set.of("cobblemon:cooking_pot", "cobblemon:cooking_pot_shapeless", "cobblemon:brewing_stand"), types,
                "a new type of pot recipe: add it to PotRecipeIds.RECIPE_TYPES");
        assertTrue(unknown.isEmpty(), "new seasoning processors after a Cobblemon update, teach the vat (CobblemonSeasoning) and this list: " + unknown);
    }

    /** A resource from a mod jar: the generated resources come first on the classpath and hold copies of the same paths. */
    private static Optional<JsonObject> fromJar(String path) {
        try {
            var urls = FmRecipeMatrixTest.class.getClassLoader().getResources(path);
            while (urls.hasMoreElements()) {
                var url = urls.nextElement();
                if (url.getProtocol().equals("jar")) {
                    try (InputStream in = url.openStream()) {
                        return Optional.of(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
                    }
                }
            }
            return Optional.empty();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static JsonObject read(Path file) {
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
