package dev.factoriomon.content.vat;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The Apothecary Vat's numbers (DESIGN.md 22.3) and strict matching (22.4), without a game. */
class VatMathTest {
    private static final int[] T = VatMath.DEFAULT_THRESHOLDS;

    @Test
    void tiersByFlow() {
        assertEquals(0, VatMath.tierFor(0, T));
        assertEquals(0, VatMath.tierFor(23.9, T));
        assertEquals(1, VatMath.tierFor(24, T));
        assertEquals(1, VatMath.tierFor(79, T));
        assertEquals(2, VatMath.tierFor(80, T)); // a Poké Generator at level 100: 83 on average, 110 at most
        assertEquals(3, VatMath.tierFor(1024, T)); // one copper wire carries 1024 FE/t: tier III
        assertEquals(4, VatMath.tierFor(2048, T)); // an overcharged iron wire
        assertEquals(5, VatMath.tierFor(4096, T)); // overcharged gold
        assertEquals(6, VatMath.tierFor(8192, T)); // overcharged diamond
    }

    /** 0.9.0: recipes may ask for the tiers V and VI (the Ability Patch), the Blaze Burner reaches IV at most. */
    @Test
    void recipesReachTierSix() {
        assertEquals(6, VatMath.MAX_RECIPE_TIER);
        assertEquals(VatMath.TIERS, VatMath.MAX_RECIPE_TIER);
        assertTrue(VatMath.SUPERHEAT_TIER < 5);
    }

    /** Superlinear: each tier costs more energy per recipe than the one below it, and works faster. */
    @Test
    void costGrowsFasterThanSpeed() {
        long previous = 0;
        int previousTicks = Integer.MAX_VALUE;
        for (int tier = 1; tier <= VatMath.TIERS; tier++) {
            long energy = VatMath.energy(600, tier, 128, 1.0, T);
            int ticks = VatMath.ticks(600, tier, 128, 1.0);
            assertTrue(energy > previous, "tier " + tier + " costs " + energy);
            assertTrue(ticks < previousTicks, "tier " + tier + " takes " + ticks);
            previous = energy;
            previousTicks = ticks;
        }
        assertEquals(600, VatMath.ticks(600, 1, 128, 1.0));
        assertEquals(120, VatMath.ticks(600, 6, 128, 1.0));
        assertEquals(600L * 24, VatMath.energy(600, 1, 128, 1.0, T));
    }

    @Test
    void rotation() {
        assertEquals(0, VatMath.rpmFactor(0));
        assertEquals(0, VatMath.rpmFactor(31));
        assertEquals(0.25, VatMath.rpmFactor(32));
        assertEquals(0.25, VatMath.rpmFactor(-32));
        assertEquals(1, VatMath.rpmFactor(128));
        assertEquals(2, VatMath.rpmFactor(256));
        assertEquals(Integer.MAX_VALUE, VatMath.ticks(100, 3, 16, 1.0));
        assertEquals(Integer.MAX_VALUE, VatMath.ticks(100, 0, 128, 1.0));
        assertEquals(50, VatMath.ticks(100, 1, 256, 1.0));
        assertEquals(200, VatMath.ticks(100, 1, 128, 2.0));
    }

    @Test
    void thresholdsMustRise() {
        assertArrayEquals(T, VatMath.sane(new int[]{24, 24, 512, 1536, 3072, 6144}));
        assertArrayEquals(T, VatMath.sane(new int[]{24, 80}));
        assertArrayEquals(T, VatMath.sane(new int[]{24, 80, 512, 1536, 3072, 9000}));
        int[] own = {10, 20, 30, 40, 50, 60};
        assertArrayEquals(own, VatMath.sane(own));
    }

    // Governor: a simulated supply into the 64 000 FE buffer

    /** Ticks of a constant supply while working; returns the tiers seen at the end and the share of ticks at each tier. */
    private static int[] run(int supply, int ticks, VatMath.Governor g, int[] stored) {
        int[] time = new int[VatMath.TIERS + 1];
        for (int t = 0; t < ticks; t++) {
            int taken = Math.min(Math.min(supply, VatMath.MAX_RECEIVE), VatMath.CAPACITY - stored[0]);
            stored[0] += taken;
            g.tick(taken, stored[0], true, T);
            int draw = g.draw(T);
            if (stored[0] >= draw) {
                stored[0] -= draw;
            }
            time[g.tier()]++;
        }
        return time;
    }

    @Test
    void governorClimbsToWhatTheFlowCarries() {
        VatMath.Governor g = new VatMath.Governor();
        int[] stored = {VatMath.CAPACITY};
        int[] time = run(2048, 4000, g, stored); // one overcharged iron wire
        assertEquals(4, g.tier(), g.toString());
        // Mostly IV; it probes V on a full buffer and falls back when the buffer runs low; never VI
        assertTrue(time[4] > 2 * time[5], java.util.Arrays.toString(time));
        assertEquals(0, time[6], java.util.Arrays.toString(time));
    }

    /** Whatever the supply, the vat never draws more than came in plus what the buffer held (it cannot make energy). */
    @Test
    void governorSpendsOnlyWhatCameIn() {
        for (int supply : new int[]{30, 100, 300, 700, 2048, 5000, 8192}) {
            VatMath.Governor g = new VatMath.Governor();
            int stored = VatMath.CAPACITY;
            long in = 0;
            long drawn = 0;
            for (int t = 0; t < 20_000; t++) {
                int taken = Math.min(Math.min(supply, VatMath.MAX_RECEIVE), VatMath.CAPACITY - stored);
                stored += taken;
                in += taken;
                g.tick(taken, stored, true, T);
                int draw = g.draw(T);
                if (stored >= draw) {
                    stored -= draw;
                    drawn += draw;
                }
            }
            assertEquals(VatMath.CAPACITY + in - drawn, stored, "supply " + supply);
            assertTrue(drawn <= in + VatMath.CAPACITY, "supply " + supply);
            // and it uses most of the supply
            assertTrue(drawn >= in * 0.8, "supply " + supply + ": drew " + drawn + " of " + in);
        }
    }

    @Test
    void governorStepsDownWhenTheSupplyFalls() {
        VatMath.Governor g = new VatMath.Governor();
        int[] stored = {VatMath.CAPACITY};
        run(8192, 3000, g, stored);
        assertEquals(6, g.tier());
        run(150, 6000, g, stored);
        assertTrue(g.tier() <= 3, g.toString());
        int[] time = run(150, 6000, g, stored);
        assertTrue(time[2] > time[3], java.util.Arrays.toString(time)); // mostly II at 150 FE/t
        run(0, 3000, g, stored);
        assertEquals(0, g.tier(), "no supply, empty buffer: " + g);
    }

    /** A thin supply cannot reach tier III, however long it waits: the buffer alone does not carry a tier. */
    @Test
    void aThinSupplyNeverReachesTierThree() {
        VatMath.Governor g = new VatMath.Governor();
        int[] stored = {VatMath.CAPACITY};
        int[] time = run(60, 40_000, g, stored); // below the draw of tier II
        assertEquals(0, time[3] + time[4] + time[5] + time[6], java.util.Arrays.toString(time));
        assertTrue(time[1] > 0);
    }

    /** One Poké Generator with a good crew (100 FE/t) pays for tier II: the vat stays there, but for short bursts of III on the surplus. */
    @Test
    void aGeneratorCarriesTierTwo() {
        VatMath.Governor g = new VatMath.Governor();
        int[] stored = {0};
        int[] time = run(100, 40_000, g, stored);
        assertTrue(time[2] > 36_000, java.util.Arrays.toString(time));
        assertEquals(0, time[4] + time[5] + time[6], java.util.Arrays.toString(time));
    }

    @Test
    void idleKeepsTheTier() {
        VatMath.Governor g = new VatMath.Governor();
        g.setTier(3);
        for (int t = 0; t < 500; t++) {
            g.tick(0, VatMath.CAPACITY, false, T);
        }
        assertEquals(3, g.tier());
        assertEquals(T[2], g.draw(T));
    }

    @Test
    void startsAtTierOneFromAFullBuffer() {
        VatMath.Governor g = new VatMath.Governor();
        g.tick(0, VatMath.CAPACITY, true, T);
        assertEquals(1, g.tier());
        VatMath.Governor empty = new VatMath.Governor();
        empty.tick(0, 0, true, T);
        assertEquals(0, empty.tier());
    }

    // Strict matching

    private static VatMatching.Match match(List<Set<String>> recipe, List<String> items, int... counts) {
        return VatMatching.match(recipe, items, java.util.Arrays.stream(counts).boxed().toList(), Set::contains);
    }

    @Test
    void exactMultiplesOnly() {
        List<Set<String>> potion = List.of(Set.of("brew"), Set.of("sitrus"));
        assertEquals(1, match(potion, List.of("brew", "sitrus"), 1, 1).batches());
        assertEquals(5, match(potion, List.of("brew", "sitrus"), 5, 5).batches());
        assertFalse(match(potion, List.of("brew", "sitrus"), 5, 4).matches());
        assertFalse(match(potion, List.of("brew", "sitrus", "lum"), 1, 1, 1).matches(), "a stray item");
        assertFalse(match(potion, List.of("brew"), 2).matches());
        assertFalse(match(potion, List.of(), new int[0]).matches());
        // split over slots
        VatMatching.Match m = match(potion, List.of("brew", "sitrus", "brew"), 2, 3, 1);
        assertEquals(3, m.batches());
        assertEquals(2, m.oneBatch().length);
    }

    @Test
    void repeatedIngredientsAndTags() {
        List<Set<String>> soup = List.of(Set.of("mushroom"), Set.of("mushroom"), Set.of("mushroom"), Set.of("bowl"));
        assertEquals(2, match(soup, List.of("mushroom", "bowl"), 6, 2).batches());
        assertFalse(match(soup, List.of("mushroom", "bowl"), 5, 2).matches());
        // a Max Soup and a Max Honey mixed: neither recipe
        List<Set<String>> honey = List.of(Set.of("mushroom"), Set.of("honeycomb"));
        assertFalse(match(soup, List.of("mushroom", "bowl", "honeycomb"), 4, 1, 1).matches());
        assertFalse(match(honey, List.of("mushroom", "bowl", "honeycomb"), 4, 1, 1).matches());
        // overlapping tags: one ingredient takes a or b, the other only a
        List<Set<String>> overlap = List.of(Set.of("a", "b"), Set.of("a"));
        assertEquals(1, match(overlap, List.of("a", "b"), 1, 1).batches());
        assertEquals(2, match(overlap, List.of("a"), 4).batches());
        assertFalse(match(overlap, List.of("b"), 2).matches());
    }
}
