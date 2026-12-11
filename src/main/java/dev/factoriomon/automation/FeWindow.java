package dev.factoriomon.automation;

/**
 * The rolling intake of a {@link FeBuffer} (0.9.0), without Minecraft, for unit tests: FE taken in about the last
 * {@link #WINDOW} ticks, kept as one number that decays linearly with the time since the last intake. A steady intake of
 * {@code x} FE per tick settles at {@code 40 x}, so {@link #perTick} returns {@code x}.
 */
public final class FeWindow {
    /** Ticks the intake is averaged over (2 s, as the vat's governor). */
    public static final int WINDOW = 40;

    private FeWindow() {
    }

    /** The window after {@code accepted} FE came in {@code age} ticks after the last intake. */
    public static int fed(int window, long age, int accepted) {
        if (age < 0 || age >= WINDOW) {
            return accepted;
        }
        return (int) Math.min(Integer.MAX_VALUE, Math.round(window * (1.0 - (double) age / WINDOW)) + accepted);
    }

    /** Average FE per tick over the last {@link #WINDOW} ticks, {@code age} ticks after the last intake; 0 when stale. */
    public static double perTick(int window, long age) {
        if (!recent(window, age)) {
            return 0;
        }
        return window * (1.0 - (double) age / WINDOW) / WINDOW;
    }

    /** Whether FE came in during the last {@link #WINDOW} ticks. */
    public static boolean recent(int window, long age) {
        return window > 0 && age >= 0 && age < WINDOW;
    }
}
