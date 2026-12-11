package dev.factoriomon.automation;

/**
 * Arithmetic of the Restoration Tank on slurry and Forge Energy (0.9.0, PLAN_090 3.2), without Minecraft, for unit tests.
 * Cobblemon 1.8.4 counts {@code TIME_TO_TAKE = 14400} ticks down in stages of {@code TIME_PER_STAGE = 1800}; the mixin takes a few
 * extra ticks off before Cobblemon's own decrement, and never past a stage boundary, so every stage still shows.
 */
public final class RestorationMath {
    /** Organic material that starts the machine ({@code MATERIAL_TO_START}) and the most the tank holds. */
    public static final int FULL = 128;
    /** Ticks of one stage ({@code TIME_PER_STAGE}). */
    public static final int STAGE = 1800;

    private RestorationMath() {
    }

    /**
     * Extra ticks to take off {@code timeRemaining} this tick.
     * <pre>
     * byFe  = buffer / fePerExtraTick
     * b     = ((timeRemaining - 1) / 1800) * 1800     nearest stage boundary below
     * extra = min(maxSpeedup - 1, byFe, timeRemaining - 1 - b)
     * </pre>
     * Cobblemon then does its own {@code timeRemaining--}, which lands on {@code b} at the lowest, so the stage tick
     * ({@code timeRemaining % 1800 == 0}) and the final one at 0 are never jumped over.
     */
    public static int extraTicks(int timeRemaining, int buffer, int fePerExtraTick, int maxSpeedup) {
        if (timeRemaining <= 1 || buffer <= 0 || fePerExtraTick <= 0 || maxSpeedup <= 1) {
            return 0;
        }
        int byFe = buffer / fePerExtraTick;
        int boundary = ((timeRemaining - 1) / STAGE) * STAGE;
        return Math.max(0, Math.min(Math.min(maxSpeedup - 1, byFe), timeRemaining - 1 - boundary));
    }

    /**
     * Millibuckets of slurry the tank takes: all that fits, in whole points ({@code perPoint} mB each), rounded down.
     * Nothing while the machine runs or is full.
     */
    public static int acceptedMillibuckets(int amount, int organic, int perPoint, boolean running) {
        if (running || amount <= 0 || perPoint <= 0 || organic >= FULL) {
            return 0;
        }
        int points = Math.min(amount / perPoint, FULL - organic);
        return Math.max(0, points) * perPoint;
    }
}
