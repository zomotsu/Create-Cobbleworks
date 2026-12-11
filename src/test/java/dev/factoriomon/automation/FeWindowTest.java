package dev.factoriomon.automation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The rolling intake behind the Display Link line of the Healing Machine (0.9.0). */
class FeWindowTest {
    @Test
    void aSteadyIntakeReadsAsItself() {
        int window = 0;
        long last = 0;
        for (long t = 1; t <= 400; t++) {
            window = FeWindow.fed(window, t - last, 100);
            last = t;
        }
        assertEquals(100, FeWindow.perTick(window, 0), 3.0);
        assertTrue(FeWindow.recent(window, 0));
    }

    @Test
    void itGoesQuietAfterTheWindow() {
        int window = FeWindow.fed(0, 0, 500);
        assertTrue(FeWindow.recent(window, FeWindow.WINDOW - 1));
        assertFalse(FeWindow.recent(window, FeWindow.WINDOW));
        assertEquals(0, FeWindow.perTick(window, FeWindow.WINDOW));
        // a late intake starts a new window
        assertEquals(70, FeWindow.fed(window, 1000, 70));
        // time running backwards (a reloaded world) is a new window too
        assertEquals(70, FeWindow.fed(window, -5, 70));
        assertFalse(FeWindow.recent(0, 0));
    }

    @Test
    void theAverageDecaysLinearly() {
        int window = FeWindow.fed(0, 0, 400);
        assertEquals(10, FeWindow.perTick(window, 0), 1e-9);
        assertEquals(5, FeWindow.perTick(window, 20), 1e-9);
    }
}
