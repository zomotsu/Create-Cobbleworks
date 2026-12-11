package dev.factoriomon.content.calibrator;

/**
 * Numbers of the Ball Calibrator (DESIGN.md, sections 3.2–3.5). No Minecraft classes here, so the whole
 * class is covered by plain JUnit tests in {@code src/test}.
 */
public final class CalibrationMath {
    /** Number of quality levers: precision die, boiled enamel in the tank, exact RPM window. */
    public static final int LEVERS = 3;
    /** Base processing times in ticks when the recipe sets none. */
    public static final int LOW_TIME = 100;
    public static final int HIGH_TIME = 60;
    public static final int ELITE_TIME = 200;
    /** Time from overspeed to the destroyed ball. */
    public static final int DESTROY_TIME = 20;
    /** A window whose lower edge is at least this fast puts the Calibrator into heavy stress mode. */
    public static final int HEAVY_FROM_RPM = 128;

    private CalibrationMath() {
    }

    /** RPM window with the exact window inside it. Speeds are compared by absolute value. */
    public record Window(int min, int max, int exactMin, int exactMax) {
        public boolean heavy() {
            return min >= HEAVY_FROM_RPM;
        }

        public boolean hasExact() {
            return exactMin <= exactMax;
        }
    }

    public static final Window DEFAULT_LOW = new Window(32, 64, 44, 52);
    /** Iron balls (0.5.0, DESIGN.md 20.7): the exact window 196–208 sits apart from the other two high windows. */
    public static final Window DEFAULT_HIGH = new Window(192, 256, 196, 208);
    /** 0.5.0, DESIGN.md 20.7: the six overcharged (golden mechanism) balls; the same range, the exact window 216–228. */
    public static final Window DEFAULT_HIGH_OVERCHARGED = new Window(192, 256, 216, 228);
    /**
     * 0.5.0, DESIGN.md 20.7: no power of two falls inside 232–252 (128 is below, 256 above and overspeed), so plain
     * cogwheels never reach it: elite balls and, without New Age, the Energiser lines need a Rotation Speed Controller,
     * an adjustable chain gearshift or a New Age motor.
     */
    public static final Window DEFAULT_HIGH_STRICT = new Window(232, 252, 238, 246);
    /** 0.5.0, the eight basic modern copper balls before brass: cogwheels reach the window (16, 32) and the exact 64. */
    public static final Window DEFAULT_COPPER = new Window(16, 64, 60, 64);
    /** 0.5.0, Great, Park and Safari: 128 by cogwheels, the exact 144 only with a controller after brass; light mode. */
    public static final Window DEFAULT_COPPER_FINE = new Window(96, 160, 140, 152);

    /** Values of {@code factoriomon-server.toml}; {@link #DEFAULTS} matches the defaults of the file. */
    public record Settings(double stressLight, double stressHeavy, double timeMultiplier, int enamelPerBall,
                           Window low, Window high, Window highOvercharged, Window highStrict, Window copper, Window copperFine,
                           boolean scrapEnabled, double scrapMultiplier, double yieldScale, boolean yieldLevers) {
        public static final Settings DEFAULTS = new Settings(4.0, 16.0, 1.0, 10,
                DEFAULT_LOW, DEFAULT_HIGH, DEFAULT_HIGH_OVERCHARGED, DEFAULT_HIGH_STRICT, DEFAULT_COPPER, DEFAULT_COPPER_FINE, true, 1.0, 1.0, true);

        public double stressImpact(boolean heavyMode) {
            return heavyMode ? stressHeavy : stressLight;
        }
    }

    public enum Speed {
        /** Not turning (or overstressed). */
        STOPPED,
        BELOW,
        IN_WINDOW,
        /** Inside the exact window: lever 3. */
        EXACT,
        OVERSPEED
    }

    /** What happens above the window. */
    public enum Overspeed {
        /** The ball is not taken (modern balls). */
        REJECT,
        /** The ball breaks into scrap (ancient balls). */
        DESTROY
    }

    public enum Action {
        WAIT,
        PROCESS,
        DESTROY
    }

    public static Speed classify(float rpm, Window window) {
        float speed = Math.abs(rpm);
        if (speed < 0.5f) {
            return Speed.STOPPED;
        }
        if (speed < window.min()) {
            return Speed.BELOW;
        }
        if (speed > window.max()) {
            return Speed.OVERSPEED;
        }
        if (window.hasExact() && speed >= window.exactMin() && speed <= window.exactMax()) {
            return Speed.EXACT;
        }
        return Speed.IN_WINDOW;
    }

    public static Action action(Speed speed, Overspeed overspeed) {
        return switch (speed) {
            case IN_WINDOW, EXACT -> Action.PROCESS;
            case OVERSPEED -> overspeed == Overspeed.DESTROY ? Action.DESTROY : Action.WAIT;
            case STOPPED, BELOW -> Action.WAIT;
        };
    }

    public static int levers(boolean die, boolean enamel, Speed speed) {
        return (die ? 1 : 0) + (enamel ? 1 : 0) + (speed == Speed.EXACT ? 1 : 0);
    }

    /** {@link #scrapChance(double, int, int, double, boolean, boolean)} with zero scrap at all three levers. */
    public static double scrapChance(double base, int levers, double multiplier, boolean enabled, boolean elite) {
        return scrapChance(base, levers, LEVERS, multiplier, enabled, elite);
    }

    /**
     * {@code base × (1 − L/N) × multiplier}, clamped to 0…1, where N ({@code zeroAt}, 1…3) is the number of levers
     * that brings scrap to exactly 0; more levers than N change nothing. Elite balls and disabled scrap always give 0.
     */
    public static double scrapChance(double base, int levers, int zeroAt, double multiplier, boolean enabled, boolean elite) {
        if (!enabled || elite) {
            return 0;
        }
        int n = clamp(zeroAt, 1, LEVERS);
        int l = clamp(levers, 0, n);
        if (l == n) {
            return 0;
        }
        double chance = base * (1 - l / (double) n) * multiplier;
        return Math.max(0, Math.min(1, chance));
    }

    /** {@code yields[L] × scale}, rounded to the nearest whole ball and never below 1. Without levers: {@code yields[0]}. */
    public static int yield(int[] yields, int levers, double scale, boolean leversEnabled) {
        return CalibrationMath.yield(yields, levers, scale, leversEnabled, true);
    }

    /**
     * As {@link #yield(int[], int, double, boolean)}; a recipe without duplication ({@code dupe = false}) gives exactly
     * one ball whatever its yield list, the levers and the yield scale say.
     */
    public static int yield(int[] yields, int levers, double scale, boolean leversEnabled, boolean dupe) {
        if (yields.length != LEVERS + 1) {
            throw new IllegalArgumentException("yield needs " + (LEVERS + 1) + " values, got " + yields.length);
        }
        if (!dupe) {
            return 1;
        }
        int base = yields[leversEnabled ? clamp(levers, 0, LEVERS) : 0];
        return Math.max(1, (int) Math.round(base * scale));
    }

    /** The recipe's own time if set (above 0), else LOW 100 / HIGH 60 / elite 200; then × multiplier, at least 1 tick. */
    public static int processingTime(int recipeTime, boolean heavyWindow, boolean elite, double timeMultiplier) {
        int base = recipeTime > 0 ? recipeTime : elite ? ELITE_TIME : heavyWindow ? HIGH_TIME : LOW_TIME;
        return Math.max(1, (int) Math.round(base * timeMultiplier));
    }

    /** {@code roll} is uniform in [0, 1). */
    public static boolean isScrap(double chance, double roll) {
        return roll < chance;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
