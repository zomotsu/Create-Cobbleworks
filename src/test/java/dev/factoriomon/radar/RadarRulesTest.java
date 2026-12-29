package dev.factoriomon.radar;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RadarRulesTest {
    @Test
    void allSwitchCombinations() {
        String[] labels = {"legendary", "mythical", "ultra_beast", "paradox"};
        for (int mask = 0; mask < 64; mask++) {
            for (int i = 0; i < labels.length; i++) {
                assertEquals((mask & (1 << i)) != 0, RadarRules.matches(mask, "test", Set.of(labels[i]), false, false));
            }
            assertEquals((mask & 16) != 0, RadarRules.matches(mask, "test", Set.of(), true, false));
            assertEquals((mask & 32) != 0, RadarRules.matches(mask, "test", Set.of(), false, true));
            assertFalse(RadarRules.matches(mask, "test", Set.of(), false, false));
        }
    }

    @Test
    void overlappingCategories() {
        assertTrue(RadarRules.matches(1, "miraidon", Set.of("paradox"), false, false));
        assertTrue(RadarRules.matches(8, "miraidon", Set.of("paradox"), false, false));
        assertFalse(RadarRules.matches(0, "miraidon", Set.of("paradox"), true, true));
    }

    /** What a player without Notifier gets. */
    @Test
    void defaultsShowEveryRareKind() {
        for (String label : new String[]{"legendary", "mythical", "ultra_beast", "paradox"}) {
            assertTrue(RadarRules.matches(RadarRules.DEFAULT_MASK, "test", Set.of(label), false, false), label);
        }
        assertTrue(RadarRules.matches(RadarRules.DEFAULT_MASK, "test", Set.of(), true, false), "shiny");
        assertFalse(RadarRules.matches(RadarRules.DEFAULT_MASK, "test", Set.of(), false, false), "common");
        assertEquals(0xffaa00, RadarRules.color("test", Set.of("legendary")));
        assertEquals(0xff55ff, RadarRules.color("test", Set.of("mythical", "legendary")));
        assertEquals(0x55ffff, RadarRules.color("test", Set.of("ultra_beast")));
        assertEquals(0x55ff55, RadarRules.color("test", Set.of("paradox")));
        assertEquals(0xffaa00, RadarRules.color("miraidon", Set.of("paradox")));
        assertEquals(0xffff55, RadarRules.color("test", Set.of()));
    }

    @Test
    void rangeRequiresTrackingAndLoadedChunks() {
        assertTrue(RadarRules.inRange(8, 8, 10, true, true));
        assertFalse(RadarRules.inRange(9, 8, 10, true, true));
        assertFalse(RadarRules.inRange(11, 127, 10, true, true));
        assertFalse(RadarRules.inRange(1, 8, 10, false, true));
        assertFalse(RadarRules.inRange(1, 8, 10, true, false));
    }
}
