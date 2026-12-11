package dev.factoriomon.automation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The speed-up and the slurry intake of the Restoration Tank (0.9.0, PLAN_090 3.4), without a game. */
class RestorationMathTest {
    private static final int FE = 64;
    private static final int TOP = 4;

    /** Cobblemon counts down one tick after our call; no stage tick (a multiple of 1800 on the way down) may be jumped over. */
    @Test
    void neverCrossesAStageBoundary() {
        for (int tr = 2; tr <= 14_400; tr++) {
            for (int buffer : new int[]{0, 1, 63, 64, 100, 191, 192, 193, 1_000, 10_000, 1_000_000}) {
                int extra = RestorationMath.extraTicks(tr, buffer, FE, TOP);
                int landing = tr - extra - 1; // after Cobblemon's own decrement
                assertTrue(landing >= 0, "tr " + tr + " buffer " + buffer + " lands at " + landing);
                for (int m = 0; m <= 14_400; m += RestorationMath.STAGE) {
                    // a multiple strictly between the landing and the plain next value (tr - 1) would be skipped
                    assertFalse(extra > 0 && m > landing && m <= tr - 1,
                            "tr " + tr + " buffer " + buffer + " extra " + extra + " skips " + m);
                }
            }
        }
    }

    @Test
    void neverMoreThanTheTopSpeedMinusOne() {
        for (int top = 1; top <= 8; top++) {
            for (int tr : new int[]{2, 3, 100, 1799, 1800, 1802, 5000, 14_400}) {
                assertTrue(RestorationMath.extraTicks(tr, 1_000_000, FE, top) <= top - 1);
            }
        }
        assertEquals(0, RestorationMath.extraTicks(5000, 1_000_000, FE, 1), "top speed 1 is the speed-up off");
    }

    @Test
    void justAboveABoundaryNothingIsTaken() {
        assertEquals(0, RestorationMath.extraTicks(1801, 1_000_000, FE, TOP));
        assertEquals(0, RestorationMath.extraTicks(3601, 1_000_000, FE, TOP));
        assertEquals(1, RestorationMath.extraTicks(1802, 1_000_000, FE, TOP));
    }

    @Test
    void justBelowABoundaryItTakesAtMostThree() {
        assertEquals(3, RestorationMath.extraTicks(1800, 1_000_000, FE, TOP));
        assertEquals(3, RestorationMath.extraTicks(3600, 1_000_000, FE, TOP));
        assertEquals(1, RestorationMath.extraTicks(2, 1_000_000, FE, TOP), "the last tick before the end is Cobblemon's own");
    }

    @Test
    void anEmptyBufferTakesNothingAndALowOneTakesWhatItPaysFor() {
        assertEquals(0, RestorationMath.extraTicks(10_000, 0, FE, TOP));
        assertEquals(0, RestorationMath.extraTicks(10_000, FE - 1, FE, TOP));
        assertEquals(1, RestorationMath.extraTicks(10_000, FE, FE, TOP));
        assertEquals(2, RestorationMath.extraTicks(10_000, 2 * FE + 5, FE, TOP));
        assertEquals(0, RestorationMath.extraTicks(0, 1_000_000, FE, TOP));
        assertEquals(0, RestorationMath.extraTicks(1, 1_000_000, FE, TOP));
    }

    /** A full run on a full buffer: all eight stages, in order, in 3600 ticks, for 691 200 FE. */
    @Test
    void aFullRunKeepsEveryStageAndTakesAQuarterOfTheTime() {
        int tr = 14_400;
        int buffer = 2_000_000;
        int ticks = 0;
        int paid = 0;
        int stages = 0;
        int lastStage = 14_400;
        while (tr > 0) {
            int extra = RestorationMath.extraTicks(tr, buffer, FE, TOP);
            tr -= extra;
            buffer -= extra * FE;
            paid += extra * FE;
            tr--;
            ticks++;
            if (tr % RestorationMath.STAGE == 0) {
                assertEquals(lastStage - RestorationMath.STAGE, tr, "stage out of order");
                lastStage = tr;
                stages++;
            }
        }
        assertEquals(8, stages);
        assertEquals(3600, ticks);
        assertEquals(10_800 * FE, paid);
        assertEquals(691_200, paid);
    }

    @Test
    void slurryComesInWholePointsAndStopsWhenFullOrRunning() {
        assertEquals(25, RestorationMath.acceptedMillibuckets(30, 0, 25, false));
        assertEquals(0, RestorationMath.acceptedMillibuckets(24, 0, 25, false));
        assertEquals(3200, RestorationMath.acceptedMillibuckets(5000, 0, 25, false));
        assertEquals(800, RestorationMath.acceptedMillibuckets(5000, 96, 25, false));
        assertEquals(0, RestorationMath.acceptedMillibuckets(5000, 128, 25, false));
        assertEquals(0, RestorationMath.acceptedMillibuckets(5000, 10, 25, true));
        assertEquals(0, RestorationMath.acceptedMillibuckets(0, 10, 25, false));
        assertEquals(0, RestorationMath.acceptedMillibuckets(100, 10, 0, false));
    }

    @Test
    void fourBerriesInSlurryAreWorthTenPointsNotEight() {
        // 4 raw items = 8 points; 250 mB = 10 points at 25 mB a point: +25 %
        assertEquals(250, RestorationMath.acceptedMillibuckets(250, 0, 25, false));
        assertEquals(10, 250 / 25);
        assertEquals(128 * 25, 3200);
    }
}
