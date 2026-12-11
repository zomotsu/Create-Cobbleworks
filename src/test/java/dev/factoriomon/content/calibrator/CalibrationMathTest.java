package dev.factoriomon.content.calibrator;

import dev.factoriomon.content.calibrator.CalibrationMath.Action;
import dev.factoriomon.content.calibrator.CalibrationMath.Overspeed;
import dev.factoriomon.content.calibrator.CalibrationMath.Settings;
import dev.factoriomon.content.calibrator.CalibrationMath.Speed;
import dev.factoriomon.content.calibrator.CalibrationMath.Window;
import org.junit.jupiter.api.Test;

import static dev.factoriomon.content.calibrator.CalibrationMath.*;
import static org.junit.jupiter.api.Assertions.*;

/** Pure math of the Calibrator against the numbers of DESIGN.md 3.2–3.5. */
class CalibrationMathTest {
    private static final double EPS = 1e-9;

    @Test
    void defaultsMatchDesign() {
        assertEquals(new Window(32, 64, 44, 52), DEFAULT_LOW);
        assertEquals(new Window(192, 256, 196, 208), DEFAULT_HIGH);
        assertEquals(new Window(192, 256, 216, 228), DEFAULT_HIGH_OVERCHARGED);
        assertEquals(new Window(232, 252, 238, 246), DEFAULT_HIGH_STRICT);
        assertEquals(new Window(16, 64, 60, 64), DEFAULT_COPPER);
        assertEquals(new Window(96, 160, 140, 152), DEFAULT_COPPER_FINE);
        Settings s = Settings.DEFAULTS;
        assertEquals(DEFAULT_HIGH, s.high());
        assertEquals(DEFAULT_HIGH_OVERCHARGED, s.highOvercharged());
        assertEquals(DEFAULT_HIGH_STRICT, s.highStrict());
        assertEquals(DEFAULT_COPPER, s.copper());
        assertEquals(DEFAULT_COPPER_FINE, s.copperFine());
        assertEquals(4.0, s.stressLight());
        assertEquals(16.0, s.stressHeavy());
        assertEquals(1.0, s.timeMultiplier());
        assertEquals(10, s.enamelPerBall());
        assertTrue(s.scrapEnabled());
        assertEquals(1.0, s.scrapMultiplier());
        assertEquals(1.0, s.yieldScale());
        assertTrue(s.yieldLevers());
        assertEquals(4.0, s.stressImpact(false));
        assertEquals(16.0, s.stressImpact(true));
    }

    @Test
    void heavyWindows() {
        assertFalse(DEFAULT_LOW.heavy());
        assertTrue(DEFAULT_HIGH.heavy());
        assertTrue(DEFAULT_HIGH_OVERCHARGED.heavy());
        assertTrue(DEFAULT_HIGH_STRICT.heavy());
        assertFalse(DEFAULT_COPPER.heavy());
        assertFalse(DEFAULT_COPPER_FINE.heavy());
        assertTrue(new Window(128, 160, 1, 0).heavy());
        assertFalse(new Window(127, 160, 1, 0).heavy());
    }

    /**
     * 0.5.0 (DESIGN.md 20.6): what cogwheels alone reach. Fixed sources turn at 4, 8, 16 or 32 RPM, a cogwheel pair
     * doubles or halves, so only powers of two up to 256 come out.
     */
    @Test
    void speedLadderOfTheWindows() {
        int[] cogs = {16, 32, 64, 128, 256};
        boolean strictByCogs = false;
        for (int rpm : cogs) {
            strictByCogs |= classify(rpm, DEFAULT_HIGH_STRICT) == Speed.IN_WINDOW || classify(rpm, DEFAULT_HIGH_STRICT) == Speed.EXACT;
        }
        assertFalse(strictByCogs, "the strict window needs a controller");
        assertEquals(Speed.IN_WINDOW, classify(16, DEFAULT_COPPER));
        assertEquals(Speed.IN_WINDOW, classify(32, DEFAULT_COPPER));
        assertEquals(Speed.EXACT, classify(64, DEFAULT_COPPER));
        assertEquals(Speed.OVERSPEED, classify(128, DEFAULT_COPPER));
        assertEquals(Speed.BELOW, classify(64, DEFAULT_COPPER_FINE));
        assertEquals(Speed.IN_WINDOW, classify(128, DEFAULT_COPPER_FINE));
        assertEquals(Speed.EXACT, classify(144, DEFAULT_COPPER_FINE)); // 128 x 1.125: adjustable chain gearshift, signal 1
        assertEquals(Speed.OVERSPEED, classify(256, DEFAULT_COPPER_FINE));
        assertEquals(Speed.EXACT, classify(240, DEFAULT_HIGH_STRICT)); // a controller, a chain gearshift or a New Age motor
        assertEquals(Speed.OVERSPEED, classify(256, DEFAULT_HIGH_STRICT));
        assertEquals(Speed.BELOW, classify(128, DEFAULT_HIGH_STRICT));
        assertEquals(Speed.BELOW, classify(224, DEFAULT_HIGH_STRICT));
        // 0.5.0 (DESIGN.md 20.7): 224 is exact for the overcharged balls only, merely in the window for the iron ones
        assertEquals(Speed.IN_WINDOW, classify(224, DEFAULT_HIGH));
        assertEquals(Speed.EXACT, classify(224, DEFAULT_HIGH_OVERCHARGED));
        assertEquals(Speed.IN_WINDOW, classify(256, DEFAULT_HIGH));
        assertEquals(Speed.IN_WINDOW, classify(256, DEFAULT_HIGH_OVERCHARGED));
        for (int rpm : cogs) {
            assertFalse(classify(rpm, DEFAULT_LOW) == Speed.EXACT, rpm + " RPM reaches the exact low window");
            assertFalse(classify(rpm, DEFAULT_COPPER_FINE) == Speed.EXACT, rpm + " RPM reaches the exact improved window");
        }
    }

    @Test
    void lowWindowEdges() {
        assertEquals(Speed.STOPPED, classify(0, DEFAULT_LOW));
        assertEquals(Speed.STOPPED, classify(0.4f, DEFAULT_LOW));
        assertEquals(Speed.BELOW, classify(16, DEFAULT_LOW));
        assertEquals(Speed.BELOW, classify(31.9f, DEFAULT_LOW));
        assertEquals(Speed.IN_WINDOW, classify(32, DEFAULT_LOW));
        assertEquals(Speed.IN_WINDOW, classify(43, DEFAULT_LOW));
        assertEquals(Speed.EXACT, classify(44, DEFAULT_LOW));
        assertEquals(Speed.EXACT, classify(48, DEFAULT_LOW));
        assertEquals(Speed.EXACT, classify(52, DEFAULT_LOW));
        assertEquals(Speed.IN_WINDOW, classify(53, DEFAULT_LOW));
        assertEquals(Speed.IN_WINDOW, classify(64, DEFAULT_LOW));
        assertEquals(Speed.OVERSPEED, classify(64.5f, DEFAULT_LOW));
        assertEquals(Speed.OVERSPEED, classify(256, DEFAULT_LOW));
    }

    @Test
    void directionDoesNotMatter() {
        assertEquals(Speed.EXACT, classify(-48, DEFAULT_LOW));
        assertEquals(Speed.OVERSPEED, classify(-128, DEFAULT_LOW));
        assertEquals(Speed.EXACT, classify(-200, DEFAULT_HIGH));
    }

    @Test
    void highWindows() {
        assertEquals(Speed.BELOW, classify(128, DEFAULT_HIGH));
        assertEquals(Speed.IN_WINDOW, classify(192, DEFAULT_HIGH));
        assertEquals(Speed.IN_WINDOW, classify(195, DEFAULT_HIGH));
        assertEquals(Speed.EXACT, classify(196, DEFAULT_HIGH));
        assertEquals(Speed.EXACT, classify(200, DEFAULT_HIGH));
        assertEquals(Speed.EXACT, classify(208, DEFAULT_HIGH));
        assertEquals(Speed.IN_WINDOW, classify(209, DEFAULT_HIGH));
        assertEquals(Speed.IN_WINDOW, classify(256, DEFAULT_HIGH));
        assertEquals(Speed.BELOW, classify(191, DEFAULT_HIGH_OVERCHARGED));
        assertEquals(Speed.IN_WINDOW, classify(192, DEFAULT_HIGH_OVERCHARGED));
        assertEquals(Speed.IN_WINDOW, classify(215, DEFAULT_HIGH_OVERCHARGED));
        assertEquals(Speed.EXACT, classify(216, DEFAULT_HIGH_OVERCHARGED));
        assertEquals(Speed.EXACT, classify(228, DEFAULT_HIGH_OVERCHARGED));
        assertEquals(Speed.IN_WINDOW, classify(229, DEFAULT_HIGH_OVERCHARGED));
        assertEquals(Speed.BELOW, classify(231, DEFAULT_HIGH_STRICT));
        assertEquals(Speed.IN_WINDOW, classify(232, DEFAULT_HIGH_STRICT));
        assertEquals(Speed.IN_WINDOW, classify(237, DEFAULT_HIGH_STRICT));
        assertEquals(Speed.EXACT, classify(238, DEFAULT_HIGH_STRICT));
        assertEquals(Speed.EXACT, classify(246, DEFAULT_HIGH_STRICT));
        assertEquals(Speed.IN_WINDOW, classify(247, DEFAULT_HIGH_STRICT));
        assertEquals(Speed.IN_WINDOW, classify(252, DEFAULT_HIGH_STRICT));
        assertEquals(Speed.OVERSPEED, classify(253, DEFAULT_HIGH_STRICT));
        assertEquals(Speed.OVERSPEED, classify(256, DEFAULT_HIGH_STRICT));
        // no power of two (16 to 256) is exact or even in the strict window
        for (int rpm = 16; rpm <= 256; rpm *= 2) {
            Speed sp = classify(rpm, DEFAULT_HIGH_STRICT);
            assertFalse(sp == Speed.IN_WINDOW || sp == Speed.EXACT, rpm + " RPM must not reach the strict window");
        }
    }

    @Test
    void windowWithoutExactPartNeverGivesLever() {
        Window none = new Window(32, 64, 256, 0);
        assertFalse(none.hasExact());
        assertEquals(Speed.IN_WINDOW, classify(48, none));
    }

    @Test
    void ancientBallsBreakAboveWindowModernWait() {
        Speed at256 = classify(256, DEFAULT_LOW);
        assertEquals(Action.DESTROY, action(at256, Overspeed.DESTROY));
        assertEquals(Action.WAIT, action(at256, Overspeed.REJECT));
        assertEquals(Action.PROCESS, action(classify(48, DEFAULT_LOW), Overspeed.DESTROY));
        assertEquals(Action.PROCESS, action(classify(60, DEFAULT_LOW), Overspeed.DESTROY));
        for (Overspeed mode : Overspeed.values()) {
            assertEquals(Action.WAIT, action(Speed.STOPPED, mode));
            assertEquals(Action.WAIT, action(Speed.BELOW, mode));
        }
    }

    @Test
    void leverCount() {
        assertEquals(0, levers(false, false, Speed.IN_WINDOW));
        assertEquals(1, levers(true, false, Speed.IN_WINDOW));
        assertEquals(1, levers(false, true, Speed.IN_WINDOW));
        assertEquals(1, levers(false, false, Speed.EXACT));
        assertEquals(2, levers(true, true, Speed.IN_WINDOW));
        assertEquals(3, levers(true, true, Speed.EXACT));
    }

    @Test
    void scrapFallsToZeroWithThreeLevers() {
        double base = 0.15;
        assertEquals(0.15, scrapChance(base, 0, 1, true, false), EPS);
        assertEquals(0.10, scrapChance(base, 1, 1, true, false), EPS);
        assertEquals(0.05, scrapChance(base, 2, 1, true, false), EPS);
        assertEquals(0.0, scrapChance(base, 3, 1, true, false));
        // Even a huge multiplier cannot bring scrap back at L = 3.
        assertEquals(0.0, scrapChance(1.0, 3, 5, true, false));
    }

    @Test
    void scrapMultiplierAndSwitch() {
        assertEquals(0.30, scrapChance(0.15, 0, 2, true, false), EPS);
        assertEquals(0.0, scrapChance(0.15, 0, 0, true, false));
        assertEquals(0.0, scrapChance(0.15, 0, 1, false, false));
        assertEquals(1.0, scrapChance(0.6, 0, 3, true, false), EPS);
        assertEquals(0.0, scrapChance(0.6, 0, -1, true, false));
    }

    @Test
    void eliteBallsNeverScrap() {
        assertEquals(0.0, scrapChance(0.5, 0, 3, true, true));
        assertEquals(0.0, scrapChance(1.0, 0, 1, true, true));
    }

    @Test
    void yieldGrowsTwoToFour() {
        int[] yields = {2, 3, 3, 4};
        assertEquals(2, CalibrationMath.yield(yields, 0, 1, true));
        assertEquals(3, CalibrationMath.yield(yields, 1, 1, true));
        assertEquals(3, CalibrationMath.yield(yields, 2, 1, true));
        assertEquals(4, CalibrationMath.yield(yields, 3, 1, true));
    }

    @Test
    void yieldScaleAndLeverSwitch() {
        int[] yields = {2, 3, 3, 4};
        assertEquals(2, CalibrationMath.yield(yields, 3, 1, false), "levers off: always the base yield");
        assertEquals(8, CalibrationMath.yield(yields, 3, 2, true));
        assertEquals(2, CalibrationMath.yield(yields, 3, 0.5, true));
        assertEquals(1, CalibrationMath.yield(yields, 0, 0.25, true), "never below one ball");
        assertEquals(1, CalibrationMath.yield(yields, 0, 0.1, true));
        assertEquals(5, CalibrationMath.yield(yields, 1, 1.5, true), "3 × 1.5 = 4.5 rounds half up");
        assertEquals(4, CalibrationMath.yield(yields, 7, 1, true), "levers are clamped to 3");
    }

    /** 0.3.0: most modern balls lose all scrap with any two levers. */
    @Test
    void scrapFallsToZeroWithTwoLevers() {
        assertEquals(0.15, scrapChance(0.15, 0, 2, 1, true, false), EPS);
        assertEquals(0.075, scrapChance(0.15, 1, 2, 1, true, false), EPS);
        assertEquals(0.0, scrapChance(0.15, 2, 2, 1, true, false));
        assertEquals(0.0, scrapChance(0.15, 3, 2, 1, true, false), "more levers than needed change nothing");
        assertEquals(0.0, scrapChance(1.0, 2, 2, 5, true, false), "the multiplier cannot bring scrap back");
        assertEquals(0.30, scrapChance(0.15, 0, 2, 2, true, false), EPS);
        assertEquals(scrapChance(0.15, 1, 1, true, false), scrapChance(0.15, 1, 3, 1, true, false), EPS);
        assertEquals(0.0, scrapChance(0.5, 0, 2, 1, true, true), "elite");
    }

    /** 0.3.0: Level, Heavy, Dusk, Timer and Quick never duplicate, whatever the levers and the yield scale. */
    @Test
    void noDupeAlwaysGivesOne() {
        int[] yields = {2, 3, 3, 4};
        for (int levers = 0; levers <= 3; levers++) {
            for (double scale : new double[] {0.1, 1, 2, 4}) {
                assertEquals(1, CalibrationMath.yield(yields, levers, scale, true, false), levers + " levers, scale " + scale);
                assertEquals(1, CalibrationMath.yield(yields, levers, scale, false, false));
            }
        }
        assertEquals(4, CalibrationMath.yield(yields, 3, 1, true, true));
        assertThrows(IllegalArgumentException.class, () -> CalibrationMath.yield(new int[] {1}, 0, 1, true, false));
    }

    @Test
    void yieldNeedsFourValues() {
        assertThrows(IllegalArgumentException.class, () -> CalibrationMath.yield(new int[] {1, 2, 3}, 0, 1, true));
    }

    @Test
    void processingTimes() {
        assertEquals(100, processingTime(0, false, false, 1));
        assertEquals(60, processingTime(0, true, false, 1));
        assertEquals(200, processingTime(0, true, true, 1));
        assertEquals(200, processingTime(0, false, true, 1));
        assertEquals(80, processingTime(80, true, true, 1), "the recipe's own time wins");
        assertEquals(50, processingTime(0, false, false, 0.5));
        assertEquals(120, processingTime(0, true, false, 2));
        assertEquals(1, processingTime(0, false, false, 0.001), "at least one tick");
    }

    @Test
    void scrapRoll() {
        assertTrue(isScrap(0.15, 0.0));
        assertTrue(isScrap(0.15, 0.1499));
        assertFalse(isScrap(0.15, 0.15));
        assertFalse(isScrap(0.0, 0.0));
        assertTrue(isScrap(1.0, 0.9999));
    }
}
