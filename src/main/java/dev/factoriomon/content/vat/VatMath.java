package dev.factoriomon.content.vat;

import java.util.Arrays;

/**
 * Numbers of the Apothecary Vat (0.7.0, DESIGN.md 22), without Minecraft, for unit tests.
 * <ul>
 * <li>Power tiers I..VI: the vat draws exactly the tier's threshold (FE per tick) and works {@link #MULTIPLIERS} times
 * faster than at tier I. Below tier I's threshold it stops. The cost grows faster than the speed (superlinear).</li>
 * <li>Rotation: at least {@link #MIN_RPM}; the speed factor is |RPM| / 128, clamped to 0.25..2.</li>
 * <li>Time of a recipe: base ticks / (tier multiplier × RPM factor).</li>
 * <li>Heat (fallback without New Age): a lit Blaze Burner below is tier II, a superheated one tier IV.</li>
 * </ul>
 */
public final class VatMath {
    public static final int TIERS = 6;
    /**
     * FE per tick a tier draws, I..VI. After 1.3.0 tier II is 80, not 128: a Poké Generator gives 110 at most, and 83 with an
     * average crew at level 100, so it never carried a vat past tier I.
     */
    public static final int[] DEFAULT_THRESHOLDS = {24, 80, 512, 1536, 3072, 6144};
    /** Speed of a tier against tier I. */
    public static final double[] MULTIPLIERS = {1, 1.5, 2, 3, 4, 5};
    /**
     * Recipes ask for tier VI at most (0.9.0; before, III). Without New Age the Blaze Burner reaches IV at most ({@link #SUPERHEAT_TIER}),
     * so a recipe of tier V or VI needs Forge Energy; the Ability Patch has a heat-reachable twin for that reason.
     */
    public static final int MAX_RECIPE_TIER = 6;
    public static final int CAPACITY = 64_000;
    public static final int MAX_RECEIVE = 8_192;
    /** Ticks the governor averages the intake over, and waits with a full buffer before it steps up (2 s). */
    public static final int WINDOW = 40;
    public static final int MIN_RPM = 32;
    public static final int BASE_RPM = 128;
    public static final double MIN_RPM_FACTOR = 0.25;
    public static final double MAX_RPM_FACTOR = 2;
    /** Stress impact, SU per RPM. */
    public static final double STRESS = 8;
    public static final int HEAT_TIER = 2;
    public static final int SUPERHEAT_TIER = 4;
    /** Ticks after the last item came in before the vat looks for a recipe. */
    public static final int SETTLE_TICKS = 10;
    public static final int TANK = 4_000;
    public static final int INPUT_SLOTS = 9;
    public static final int OUTPUT_SLOTS = 4;

    private VatMath() {
    }

    /** Speed multiplier of a tier; 0 below tier I. */
    public static double multiplier(int tier) {
        return tier <= 0 ? 0 : MULTIPLIERS[Math.min(tier, TIERS) - 1];
    }

    /** The highest tier whose threshold the flow reaches; 0 when it reaches none. */
    public static int tierFor(double flow, int[] thresholds) {
        int tier = 0;
        for (int i = 0; i < thresholds.length; i++) {
            if (flow >= thresholds[i]) {
                tier = i + 1;
            }
        }
        return tier;
    }

    /** 0 below {@link #MIN_RPM}, else |RPM| / 128 clamped to 0.25..2. */
    public static double rpmFactor(float speed) {
        float rpm = Math.abs(speed);
        if (rpm < MIN_RPM) {
            return 0;
        }
        return Math.max(MIN_RPM_FACTOR, Math.min(MAX_RPM_FACTOR, rpm / BASE_RPM));
    }

    /** Progress per tick, in base ticks. */
    public static double progressPerTick(int tier, float speed) {
        return multiplier(tier) * rpmFactor(speed);
    }

    /** Ticks a recipe of {@code baseTicks} takes; {@link Integer#MAX_VALUE} when the vat does not run. */
    public static int ticks(int baseTicks, int tier, float speed, double timeMultiplier) {
        double p = progressPerTick(tier, speed);
        if (p <= 0) {
            return Integer.MAX_VALUE;
        }
        return Math.max(1, (int) Math.ceil(baseTicks * timeMultiplier / p - 1e-9));
    }

    /** Energy a whole recipe takes at a tier: the draw times the ticks. */
    public static long energy(int baseTicks, int tier, float speed, double timeMultiplier, int[] thresholds) {
        int t = ticks(baseTicks, tier, speed, timeMultiplier);
        return t == Integer.MAX_VALUE || tier <= 0 ? 0 : (long) t * thresholds[tier - 1];
    }

    /** Thresholds must rise strictly; otherwise the defaults. */
    public static int[] sane(int[] thresholds) {
        if (thresholds.length != TIERS) {
            return DEFAULT_THRESHOLDS.clone();
        }
        for (int i = 0; i < TIERS; i++) {
            if (thresholds[i] <= 0 || (i > 0 && thresholds[i] <= thresholds[i - 1]) || thresholds[i] > MAX_RECEIVE) {
                return DEFAULT_THRESHOLDS.clone();
            }
        }
        return thresholds.clone();
    }

    /**
     * Picks the power tier from what actually flows in. While the vat works:
     * <ul>
     * <li>it starts at the tier the average intake (over {@link #WINDOW} ticks) reaches, at least I when it holds tier I's
     * draw;</li>
     * <li>it rises at once to the tier the average intake reaches;</li>
     * <li>with the buffer full for {@link #WINDOW} ticks and the intake paying for the current tier it steps one tier up (a
     * full buffer takes only what is drawn, so the intake cannot show more);</li>
     * <li>with the buffer below a quarter and an average intake below the current tier, it steps down to the tier the
     * intake reaches, then waits {@link #WINDOW} ticks before it steps down again.</li>
     * </ul>
     * Idle, it keeps its tier. A supply between two thresholds makes it alternate, so the vat works on average about as
     * fast as the energy pays for.
     */
    public static final class Governor {
        private final int[] history = new int[WINDOW];
        private int index;
        private long sum;
        private int tier;
        private int fullTicks;
        private int cooldown;

        public int tier() {
            return tier;
        }

        public void setTier(int tier) {
            this.tier = Math.max(0, Math.min(TIERS, tier));
        }

        /** Average intake of the last {@link #WINDOW} ticks. */
        public double average() {
            return (double) sum / WINDOW;
        }

        /** FE per tick the current tier draws. */
        public int draw(int[] thresholds) {
            return tier <= 0 ? 0 : thresholds[tier - 1];
        }

        /**
         * One tick, after the intake and before the draw: {@code received} came in this tick, {@code stored} is in the
         * buffer now.
         */
        public void tick(int received, int stored, boolean working, int[] thresholds) {
            sum += received - history[index];
            history[index] = received;
            index = (index + 1) % WINDOW;
            if (cooldown > 0) {
                cooldown--;
            }
            if (!working) {
                fullTicks = 0;
                return;
            }
            int byFlow = tierFor(average(), thresholds);
            if (tier == 0) {
                tier = Math.max(byFlow, stored >= thresholds[0] ? 1 : 0);
                fullTicks = 0;
                return;
            }
            if (byFlow > tier) {
                tier = byFlow;
                fullTicks = 0;
            }
            if (stored >= CAPACITY - MAX_RECEIVE / 8 && stored >= CAPACITY * 9 / 10) {
                if (++fullTicks >= WINDOW && tier < TIERS && average() >= draw(thresholds)) {
                    tier++;
                    fullTicks = 0;
                }
            } else {
                fullTicks = 0;
            }
            if (stored < CAPACITY / 4 && byFlow < tier && cooldown == 0) {
                tier = Math.min(tier - 1, byFlow);
                if (tier < 0) {
                    tier = 0;
                }
                cooldown = WINDOW;
            }
        }

        @Override
        public String toString() {
            return "Governor[tier " + tier + ", average " + average() + ", history " + Arrays.toString(history) + "]";
        }
    }
}
