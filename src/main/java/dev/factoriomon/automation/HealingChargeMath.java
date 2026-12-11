package dev.factoriomon.automation;

/**
 * Charging of the Healing Machine on Forge Energy (0.9.0, PLAN_090 2.2), without Minecraft, for unit tests.
 * <p>
 * Cobblemon charges {@code max / (seconds * 20)} per tick, with {@code seconds} = {@code secondsToChargeHealingMachine} (900).
 * We only replace {@code seconds}: the charge per tick becomes the sum of
 * <ul>
 * <li>the emergency charge {@code max / (emergencySeconds * 20)}: no power, 120 s for a full charge (1.0.1);</li>
 * <li>the powered charge {@code min(max / (poweredSeconds * 20), buffer / fePerCharge)}: as fast as the buffer allows, and the
 * buffer pays {@code fePerCharge} FE for each unit.</li>
 * </ul>
 * Cobblemon's own {@code coerceIn(0, max)} and the block updates stay with Cobblemon.
 */
public final class HealingChargeMath {
    private HealingChargeMath() {
    }

    /**
     * @param enabled            false: the result is {@code original} and nothing is drained (flag off, no New Age, infinite machine)
     * @param max                charge capacity of the machine (Cobblemon: 6)
     * @param original           {@code secondsToChargeHealingMachine} of Cobblemon
     * @param emergencySeconds     seconds to charge an empty machine without power (1.0.1: 120)
     * @param poweredSeconds     seconds to charge an empty machine with a full buffer
     * @param fePerCharge        FE a unit of charge costs
     * @param buffer             FE in the buffer now
     */
    public record Input(boolean enabled, double max, double original, double emergencySeconds, double poweredSeconds,
                        int fePerCharge, int buffer) {
    }

    /** {@code seconds} to give Cobblemon, and the FE to take out of the buffer for this tick. */
    public record Result(double seconds, int drain) {
    }

    public static Result compute(Input in) {
        if (!in.enabled() || in.original() <= 0 || in.max() <= 0) {
            return new Result(in.original(), 0);
        }
        double emergency = in.max() / (Math.max(in.emergencySeconds(), 1e-9) * 20);
        double fast = in.max() / (Math.max(in.poweredSeconds(), 1e-9) * 20);
        double affordable = in.fePerCharge() > 0 ? (double) Math.max(in.buffer(), 0) / in.fePerCharge() : 0;
        double powered = Math.max(0, Math.min(fast, affordable));
        int drain = (int) Math.min(Math.max(in.buffer(), 0), Math.ceil(powered * in.fePerCharge() - 1e-9));
        double perTick = emergency + powered;
        return new Result(in.max() / (perTick * 20), drain);
    }
}
