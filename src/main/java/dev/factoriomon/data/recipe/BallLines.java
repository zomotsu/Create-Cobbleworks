package dev.factoriomon.data.recipe;

import dev.factoriomon.content.Ball;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static dev.factoriomon.data.recipe.Step.deploy;
import static dev.factoriomon.data.recipe.Step.energise;
import static dev.factoriomon.data.recipe.Step.press;
import static dev.factoriomon.data.recipe.Step.saw;
import static dev.factoriomon.data.recipe.Step.spout;

/**
 * The 48 ball lines of DESIGN.md section 7: workshop, start mechanism, assembly steps, RPM window, scrap and yield.
 * Pure data, no game classes; {@link FmRecipeMatrix} turns it into sequenced assembly (or, for the 11 modern copper
 * balls of 0.5.0, basin and Spout) recipes and calibrating recipes.
 */
public final class BallLines {
    public static final String NS = "factoriomon";

    /** Six workshops plus the elite line (DESIGN.md 1). */
    public enum Workshop {
        ANCIENT("Древний", 1, 1, 2, 2),
        MASS("Массовый", 2, 3, 3, 4),
        WATER("Водный", 2, 2, 3, 3),
        MYSTIC("Мистический", 2, 2, 3, 3),
        HEAVY("Тяжёлый", 2, 2, 3, 3),
        AERO("Аэро", 1, 1, 2, 2),
        ELITE("Элита", 1, 1, 1, 1);

        public final String ru;
        /** Yield by levers 0..3 (DESIGN.md 3.5); ancient lines of the Heavy workshop use the ancient yield. */
        private final int[] yield;

        Workshop(String ru, int... yield) {
            this.ru = ru;
            this.yield = yield;
        }
    }

    /** Start mechanisms of ball assemblies; the scrap item follows the tier (DESIGN.md 4.3). */
    public enum Mechanism {
        COPPER("copper_ball_mechanism", false, "deformed_copper_casing"),
        IRON("iron_ball_mechanism", false, "deformed_iron_casing"),
        BRASS("brass_ball_mechanism", false, "deformed_brass_casing"),
        STURDY("sturdy_ball_mechanism", false, null),
        COPPER_ANCIENT("copper_ancient_ball_mechanism", true, "splintered_ancient_casing"),
        IRON_ANCIENT("iron_ancient_ball_mechanism", true, "splintered_ancient_casing"),
        BRASS_ANCIENT("brass_ancient_ball_mechanism", true, "splintered_ancient_casing"),
        STURDY_ANCIENT("sturdy_ancient_ball_mechanism", true, "splintered_ancient_casing");

        public final String item;
        public final boolean ancient;
        /** {@code null} for sturdy tiers: only elite balls are made on them and they never give scrap. */
        public final String scrap;

        Mechanism(String path, boolean ancient, String scrap) {
            this.item = NS + ":" + path;
            this.ancient = ancient;
            this.scrap = scrap == null ? null : NS + ":" + scrap;
        }
    }

    /** RPM window name of the {@code factoriomon:calibrating} recipe. */
    public enum Window {
        LOW("low"), HIGH("high"), HIGH_STRICT("high_strict"),
        /** 0.5.0: the eight basic modern copper balls (16–64, exact 60–64). */
        COPPER("copper"),
        /** 0.5.0: Great, Park and Safari (96–160, exact 140–152). */
        COPPER_FINE("copper_fine"),
        /** 0.5.0, DESIGN.md 20.7: the six overcharged (golden mechanism) modern balls (192–256, exact 216–228). */
        HIGH_OVERCHARGED("high_overcharged");

        public final String json;

        Window(String json) {
            this.json = json;
        }
    }

    /**
     * How a line without an assembly is made (0.5.0, the modern copper tier before brass: no Deployer). {@code type} is
     * {@code create:compacting} (Press over an unheated Basin: {@code items} and the fluid) or {@code create:filling}
     * (Spout: {@code items} holds the one uncalibrated ball it fills). {@code fluid} is a fluid or {@code #}fluid tag.
     */
    public record Made(String type, List<String> items, String fluid, int amount) {
        public boolean basin() {
            return type.equals("create:compacting");
        }
    }

    /**
     * One ball line. {@code energy} &gt; 0 marks a line with an Energiser step: it then exists in two variants,
     * with Create: New Age and without (DESIGN.md 5). A line with {@code made} has no assembly ({@code steps} empty): its
     * uncalibrated ball comes from the Basin or the Spout; the mechanism still gives its scrap and window.
     */
    public record Line(Ball ball, Workshop workshop, Mechanism mechanism, List<Step> steps, Made made, Window window,
                       float scrapChance) {
        /** Whether the uncalibrated ball comes from a sequenced assembly on the mechanism. */
        public boolean assembled() {
            return made == null;
        }

        public boolean elite() {
            return ball.elite;
        }

        public boolean ancient() {
            return ball.ancient;
        }

        /** FE of the Energiser step, 0 if the line has none. */
        public int energy() {
            return steps.stream().filter(s -> s.kind() == Step.Kind.ENERGISE).mapToInt(Step::amount).sum();
        }

        public boolean needsNewAgePair() {
            return energy() > 0;
        }

        /** Steps without New Age: the Energiser step is dropped. */
        public List<Step> stepsWithoutNewAge() {
            return steps.stream().filter(s -> s.kind() != Step.Kind.ENERGISE).toList();
        }

        /** False for the balls of {@link #NO_DUPE}: one ball per calibration, whatever the levers and the yield scale. */
        public boolean dupe() {
            return !NO_DUPE.contains(ball);
        }

        /**
         * Levers that bring scrap to 0 (0.3.0): 2 for modern balls that may be duplicated, 3 for the balls without
         * duplication and for ancient balls. Elite balls never scrap anyway.
         */
        public int zeroScrapLevers() {
            return ancient() || !dupe() ? 3 : 2;
        }

        public int[] yields() {
            if (!dupe()) {
                return new int[]{1, 1, 1, 1};
            }
            Workshop w = ancient() && !elite() ? Workshop.ANCIENT : workshop;
            return w.yield.clone();
        }

        public String uncalibrated() {
            return NS + ":" + ball.unfinishedId();
        }

        public String result() {
            return "cobblemon:" + ball.cobblemonId;
        }
    }

    /**
     * Balls a calibration never duplicates (0.3.0): Level and Heavy of the iron tier, Dusk, Timer and Quick of the
     * overcharged (golden) tier. They also need all three levers for zero scrap.
     */
    public static final Set<Ball> NO_DUPE = Collections.unmodifiableSet(
            EnumSet.of(Ball.LEVEL, Ball.HEAVY, Ball.DUSK, Ball.TIMER, Ball.QUICK));

    /** Sap tag prefix and the sap of a copper ball (as the Spout step of the assemblies before 0.5.0). */
    private static final String SAP = "#" + NS + ":enamel/";
    public static final int SAP_AMOUNT = 50;

    public static final Map<Ball, Line> LINES;

    // Short names for lids and fluids of the table
    private static Step lid(String color) {
        return deploy(NS + ":" + color + "_ball_lid");
    }

    private static Step coated(String color) {
        return deploy(NS + ":coated_" + color + "_ball_lid");
    }

    private static Step special(Ball ball) {
        return deploy(NS + ":" + ball.cobblemonId + "_lid");
    }

    private static Step wood() {
        return deploy(NS + ":apricorn_ball_lid");
    }

    private static Step sap(String color) {
        return spout("#" + NS + ":enamel/" + color, 50);
    }

    private static Step fluid(String path) {
        return spout(NS + ":" + path, 100);
    }

    static {
        Map<Ball, Line> m = new EnumMap<>(Ball.class);
        Workshop MASS = Workshop.MASS, ANCIENT = Workshop.ANCIENT;
        Mechanism CU = Mechanism.COPPER, FE = Mechanism.IRON, BR = Mechanism.BRASS, ST = Mechanism.STURDY;
        Mechanism ACU = Mechanism.COPPER_ANCIENT, AFE = Mechanism.IRON_ANCIENT, ABR = Mechanism.BRASS_ANCIENT,
                AST = Mechanism.STURDY_ANCIENT;
        Window LOW = Window.LOW, HIGH = Window.HIGH, OVERCH = Window.HIGH_OVERCHARGED, STRICT = Window.HIGH_STRICT;
        String CRUMB = NS + ":apricorn_crumb";

        // Mass workshop, copper mechanism. 0.5.0: the workshop before brass, no Deployer: Press and Basin take the
        // mechanism and two lids (sap where the ball had one); Great and Park are the Azure and the Verdant ball through a
        // Spout of sap, Safari the Verdant ball pressed with a crumb and yellow sap. Every basin set is unique.
        basin(m, Ball.POKE, 0.10f, null, lidItem("red"), lidItem("white"));
        basin(m, Ball.PREMIER, 0.10f, "red", lidItem("white"), lidItem("white"));
        basin(m, Ball.CITRINE, 0.10f, null, lidItem("yellow"), lidItem("white"));
        basin(m, Ball.VERDANT, 0.10f, null, lidItem("green"), lidItem("white"));
        basin(m, Ball.AZURE, 0.10f, null, lidItem("blue"), lidItem("white"));
        basin(m, Ball.ROSEATE, 0.10f, null, lidItem("pink"), lidItem("white"));
        basin(m, Ball.SLATE, 0.10f, null, lidItem("black"), lidItem("white"));
        basin(m, Ball.CHERISH, 0.15f, "black", lidItem("red"), lidItem("black"));
        made(m, Ball.SAFARI, Window.COPPER_FINE, 0.10f, new Made("create:compacting", List.of(NS + ":" + Ball.VERDANT.unfinishedId(), CRUMB),
                SAP + "yellow", SAP_AMOUNT));
        // 0.3.0: Great and Park moved to copper (copper scrap); Park lost its Energiser step. 0.5.0: windows of DESIGN.md 20.6:
        // the eight basin balls COPPER, Great, Park and Safari COPPER_FINE.
        made(m, Ball.GREAT, Window.COPPER_FINE, 0.10f, new Made("create:filling", List.of(NS + ":" + Ball.AZURE.unfinishedId()), SAP + "red", SAP_AMOUNT));
        made(m, Ball.PARK, Window.COPPER_FINE, 0.10f, new Made("create:filling", List.of(NS + ":" + Ball.VERDANT.unfinishedId()), SAP + "blue", SAP_AMOUNT));
        // Mass workshop, iron mechanism, HIGH
        put(m, Ball.FAST, MASS, FE, HIGH, 0.15f, lid("yellow"), sap("red"), lid("white"), press());
        put(m, Ball.SPORT, MASS, FE, HIGH, 0.15f, lid("red"), sap("white"), lid("white"), press());
        put(m, Ball.FRIEND, MASS, FE, HIGH, 0.10f, deploy(CRUMB), lid("green"), sap("red"), lid("white"), press());
        put(m, Ball.NEST, MASS, FE, HIGH, 0.10f, deploy("#minecraft:leaves"), lid("green"), sap("yellow"), lid("white"), press());
        // 0.3.0: Heal (from copper), Love, Ultra (from overcharged) moved to iron, HIGH, iron scrap
        put(m, Ball.HEAL, MASS, FE, HIGH, 0.15f, saw(), lid("pink"), sap("white"), lid("white"), press());
        put(m, Ball.LOVE, MASS, FE, HIGH, 0.15f, lid("pink"), sap("white"), lid("white"), press());
        put(m, Ball.ULTRA, MASS, FE, HIGH, 0.15f, lid("black"), fluid("gilded_enamel"), lid("white"), press(), energise(20_000));
        // 0.3.0: Level is harder (two experience nuggets of Create's crushing), never duplicated, three levers
        String XP = "create:experience_nugget";
        put(m, Ball.LEVEL, MASS, FE, HIGH, 0.15f, deploy(XP), saw(), lid("yellow"), sap("black"), deploy(XP), lid("white"), press());
        // Mass workshop, overcharged (golden) mechanism, OVERCH
        put(m, Ball.QUICK, MASS, BR, OVERCH, 0.20f, lid("blue"), sap("yellow"), lid("white"), press(), energise(30_000));
        put(m, Ball.TIMER, MASS, BR, OVERCH, 0.20f, lid("white"), sap("red"), sap("black"), lid("white"), press(), energise(30_000));
        put(m, Ball.REPEAT, MASS, BR, OVERCH, 0.20f, lid("red"), sap("yellow"), lid("black"), press(), energise(30_000));
        // Water workshop: 0.3.0 Dive and Net moved to the overcharged (golden) mechanism, Lure stays on iron
        put(m, Ball.DIVE, Workshop.WATER, BR, OVERCH, 0.20f, special(Ball.DIVE), lid("white"), press());
        put(m, Ball.NET, Workshop.WATER, BR, OVERCH, 0.20f, special(Ball.NET), lid("white"), press());
        put(m, Ball.LURE, Workshop.WATER, FE, HIGH, 0.15f, special(Ball.LURE), lid("white"), press());
        // Mystic workshop
        put(m, Ball.MOON, Workshop.MYSTIC, FE, HIGH, 0.15f, special(Ball.MOON), lid("black"), press());
        put(m, Ball.DUSK, Workshop.MYSTIC, BR, OVERCH, 0.15f, special(Ball.DUSK), lid("black"), press());
        // Heavy workshop, modern; 0.3.0 Luxury moved to iron
        put(m, Ball.HEAVY, Workshop.HEAVY, FE, HIGH, 0.15f, special(Ball.HEAVY), lid("white"), press(), press());
        put(m, Ball.LUXURY, Workshop.HEAVY, FE, HIGH, 0.15f, special(Ball.LUXURY), fluid("gilded_enamel"), lid("black"), press());
        // Elite line, sturdy mechanism; 0.5.0: the strict window (no cogwheel speed in it), with and without New Age
        String ALLOY = NS + ":elite_alloy";
        put(m, Ball.MASTER, Workshop.ELITE, ST, STRICT, 0f, special(Ball.MASTER), deploy(ALLOY), energise(1_000_000), lid("white"), press());
        put(m, Ball.BEAST, Workshop.ELITE, ST, STRICT, 0f, special(Ball.BEAST), deploy(ALLOY), energise(600_000), special(Ball.BEAST), press());
        put(m, Ball.DREAM, Workshop.ELITE, ST, STRICT, 0f, special(Ball.DREAM), deploy(ALLOY), energise(400_000), lid("pink"), press());
        // Ancient workshop, LOW
        Step glaze = fluid("tumblestone_glaze");
        put(m, Ball.ANCIENT_POKE, ANCIENT, ACU, LOW, 0.15f, coated("red"), glaze, saw(), wood(), press());
        put(m, Ball.ANCIENT_AZURE, ANCIENT, ACU, LOW, 0.15f, coated("blue"), glaze, saw(), wood(), press());
        put(m, Ball.ANCIENT_CITRINE, ANCIENT, ACU, LOW, 0.15f, coated("yellow"), glaze, saw(), wood(), press());
        put(m, Ball.ANCIENT_ROSEATE, ANCIENT, ACU, LOW, 0.15f, coated("pink"), glaze, saw(), wood(), press());
        put(m, Ball.ANCIENT_SLATE, ANCIENT, ACU, LOW, 0.15f, coated("black"), glaze, saw(), wood(), press());
        put(m, Ball.ANCIENT_VERDANT, ANCIENT, ACU, LOW, 0.15f, coated("green"), glaze, saw(), wood(), press());
        put(m, Ball.ANCIENT_IVORY, ANCIENT, ACU, LOW, 0.15f, coated("white"), glaze, saw(), deploy(NS + ":blank_ball_lid"), press());
        put(m, Ball.ANCIENT_GREAT, ANCIENT, AFE, LOW, 0.15f, coated("blue"), sap("red"), glaze, saw(), wood());
        put(m, Ball.ANCIENT_ULTRA, ANCIENT, ABR, LOW, 0.15f, coated("black"), sap("yellow"), glaze, saw(), wood());
        // Heavy workshop, ancient
        put(m, Ball.ANCIENT_HEAVY, Workshop.HEAVY, ACU, LOW, 0.15f, special(Ball.ANCIENT_HEAVY), wood(), saw(), press());
        put(m, Ball.ANCIENT_LEADEN, Workshop.HEAVY, AFE, LOW, 0.15f, special(Ball.ANCIENT_LEADEN), wood(), saw(), press());
        put(m, Ball.ANCIENT_GIGATON, Workshop.HEAVY, ABR, LOW, 0.15f, special(Ball.ANCIENT_GIGATON), wood(), saw(), press(), press());
        // Aero workshop
        Step sky = fluid("sky_glaze");
        put(m, Ball.ANCIENT_FEATHER, Workshop.AERO, ACU, LOW, 0.15f, sky, coated("white"), saw(), wood(), press());
        put(m, Ball.ANCIENT_WING, Workshop.AERO, AFE, LOW, 0.15f, sky, coated("blue"), saw(), sap("blue"), wood(), press());
        put(m, Ball.ANCIENT_JET, Workshop.AERO, ABR, LOW, 0.15f, sky, coated("blue"), saw(), saw(), wood(), press());
        // Elite, ancient
        put(m, Ball.ANCIENT_ORIGIN, Workshop.ELITE, AST, STRICT, 0f, special(Ball.ANCIENT_ORIGIN), deploy("minecraft:nether_star"),
                energise(800_000), special(Ball.ANCIENT_ORIGIN), saw());

        if (m.size() != Ball.values().length) {
            List<Ball> missing = new ArrayList<>(List.of(Ball.values()));
            missing.removeAll(m.keySet());
            throw new IllegalStateException("Ball lines missing: " + missing);
        }
        LINES = Collections.unmodifiableMap(m);
    }

    private BallLines() {
    }

    private static void put(Map<Ball, Line> m, Ball ball, Workshop workshop, Mechanism mechanism, Window window,
                            float scrap, Step... steps) {
        add(m, new Line(ball, workshop, mechanism, List.of(steps), null, window, scrap));
    }

    private static String lidItem(String color) {
        return NS + ":" + color + "_ball_lid";
    }

    /** A modern copper ball pressed in the Basin: the copper mechanism, the lids and the sap of {@code sapColor}, if any. */
    private static void basin(Map<Ball, Line> m, Ball ball, float scrap, String sapColor, String... lids) {
        List<String> items = new ArrayList<>();
        items.add(Mechanism.COPPER.item);
        items.addAll(List.of(lids));
        made(m, ball, Window.COPPER, scrap, new Made("create:compacting", items, sapColor == null ? null : SAP + sapColor,
                sapColor == null ? 0 : SAP_AMOUNT));
    }

    private static void made(Map<Ball, Line> m, Ball ball, Window window, float scrap, Made made) {
        add(m, new Line(ball, Workshop.MASS, Mechanism.COPPER, List.of(), made, window, scrap));
    }

    private static void add(Map<Ball, Line> m, Line line) {
        if (m.put(line.ball(), line) != null) {
            throw new IllegalStateException("Two lines for " + line.ball());
        }
    }
}
