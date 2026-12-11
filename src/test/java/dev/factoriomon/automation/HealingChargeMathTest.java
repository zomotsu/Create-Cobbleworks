package dev.factoriomon.automation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The charging of the Healing Machine on Forge Energy (0.9.0, PLAN_090 2.5), without a game. */
class HealingChargeMathTest {
    private static final double MAX = 6;
    private static final double ORIGINAL = 900;

    private static HealingChargeMath.Result at(int buffer) {
        return HealingChargeMath.compute(new HealingChargeMath.Input(true, MAX, ORIGINAL, 120.0, 5.0, 2000, buffer));
    }

    @Test
    void offIsExactlyCobblemon() {
        for (int buffer : new int[]{0, 100, 12_000}) {
            HealingChargeMath.Result r = HealingChargeMath.compute(
                    new HealingChargeMath.Input(false, MAX, ORIGINAL, 120.0, 5.0, 2000, buffer));
            assertEquals(ORIGINAL, r.seconds());
            assertEquals(0, r.drain());
        }
    }

    @Test
    void emptyBufferChargesInTwoMinutes() {
        HealingChargeMath.Result r = at(0);
        assertEquals(120.0, r.seconds(), 1e-6);
        assertEquals(0, r.drain());
    }

    @Test
    void fullBufferChargesInFiveSeconds() {
        HealingChargeMath.Result r = at(12_000);
        // the emergency charge comes on top, so a hair under 5 s
        assertEquals(4.8, r.seconds(), 0.01); // 5 s of power plus the passive 120 s charge
        assertTrue(r.seconds() < 5.0);
        assertEquals(120, r.drain()); // 0.06 units per tick * 2000 FE
    }

    /** A whole charge from empty to 6 units costs 12 000 FE and takes 100 ticks, simulated tick by tick as Cobblemon's ticker does. */
    @Test
    void aFullChargeCosts12000() {
        double charge = 0;
        int buffer = 12_000;
        int drained = 0;
        int ticks = 0;
        while (charge < MAX && ticks < 10_000) {
            HealingChargeMath.Result r = at(buffer);
            charge = Math.min(MAX, charge + MAX / (r.seconds() * 20));
            buffer -= r.drain();
            drained += r.drain();
            ticks++;
        }
        // the passive charge (120 s for the whole machine) pays 4 % of it, so the buffer pays 11 520 FE
        assertEquals(11_520, drained);
        assertEquals(480, buffer);
        assertTrue(ticks >= 95 && ticks <= 98, "ticks " + ticks);
    }

    /** Below one tick of full power the charge follows the buffer linearly, and the drain is all the buffer holds. */
    @Test
    void partialBufferIsLinear() {
        double base = MAX / (120.0 * 20);
        double thirty = MAX / (at(30).seconds() * 20) - base;
        double sixty = MAX / (at(60).seconds() * 20) - base;
        assertEquals(30.0 / 2000, thirty, 1e-9);
        assertEquals(2 * thirty, sixty, 1e-9);
        assertEquals(30, at(30).drain());
        assertEquals(60, at(60).drain());
        // between 120 FE and a full buffer the speed is the full one
        assertEquals(at(120).seconds(), at(12_000).seconds(), 1e-9);
        assertEquals(120, at(5_000).drain());
    }

    @Test
    void neverDrainsMoreThanTheBuffer() {
        for (int buffer = 0; buffer <= 300; buffer++) {
            assertTrue(at(buffer).drain() <= buffer, "buffer " + buffer);
        }
    }

    @Test
    void zeroSecondsDoNotDivideByZero() {
        HealingChargeMath.Result r = HealingChargeMath.compute(new HealingChargeMath.Input(true, MAX, 0, 120.0, 5.0, 2000, 12_000));
        assertEquals(0, r.seconds());
        assertEquals(0, r.drain());
        assertEquals(0, HealingChargeMath.compute(new HealingChargeMath.Input(true, 0, ORIGINAL, 120.0, 5.0, 2000, 5)).drain());
        assertTrue(Double.isFinite(HealingChargeMath.compute(new HealingChargeMath.Input(true, MAX, ORIGINAL, 120.0, 0.5, 100, 0)).seconds()));
    }
}
