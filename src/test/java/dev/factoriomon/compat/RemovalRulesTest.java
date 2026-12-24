package dev.factoriomon.compat;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/** Which recipes of other mods are removed (0.9.0, PLAN_090 1.7), as a pure decision. */
class RemovalRulesTest {
    @Test
    void abilityPatchOfMegaShowdownGoesOnlyWithTheChain() {
        for (boolean cooking : new boolean[]{false, true}) {
            for (boolean flag : new boolean[]{false, true}) {
                for (boolean mega : new boolean[]{false, true}) {
                    Predicate<String> loaded = id -> mega && id.equals("mega_showdown");
                    Set<String> removed = new java.util.LinkedHashSet<>(RemovalRules.removed(loaded, new RemovalRules.Settings(cooking, flag)));
                    removed.removeAll(RemovalRules.CRAFTING_MEDICINE); // the medicine of cooking mode CREATE is its own test
                    boolean expected = cooking && flag && mega;
                    assertEquals(expected ? Set.of("mega_showdown:ability_patch") : Set.of(), removed,
                            "cooking CREATE " + cooking + ", flag " + flag + ", Mega Showdown " + mega);
                }
            }
        }
    }

    @Test
    void otherModsDoNotMatter() {
        Predicate<String> everythingBut = id -> !id.equals("mega_showdown");
        Set<String> removed = RemovalRules.removed(everythingBut, new RemovalRules.Settings(true, true));
        assertEquals(Set.copyOf(RemovalRules.CRAFTING_MEDICINE), removed); // only the medicine of cooking mode CREATE
        assertTrue(RemovalRules.removed(everythingBut, new RemovalRules.Settings(false, true)).isEmpty());
    }

    @Test
    void medicineOfTheCraftingTableGoesOnlyInCookingCreate() {
        for (boolean cooking : new boolean[]{false, true}) {
            Set<String> removed = RemovalRules.removed(id -> false, new RemovalRules.Settings(cooking, false));
            assertEquals(cooking ? Set.copyOf(RemovalRules.CRAFTING_MEDICINE) : Set.of(), removed, "cooking CREATE " + cooking);
        }
        // the line to the Superb Remedy: both crafting table ways go (superb_remedy and superb_remedy_2), the Remedy and the Fine Remedy too
        assertTrue(RemovalRules.CRAFTING_MEDICINE.containsAll(java.util.List.of("cobblemon:remedy", "cobblemon:fine_remedy",
                "cobblemon:superb_remedy", "cobblemon:superb_remedy_2")));
    }

    @Test
    void betterWishingPiecesGoOnlyWithTheModAndTheFlag() {
        for (boolean flag : new boolean[]{false, true}) {
            for (boolean mod : new boolean[]{false, true}) {
                Set<String> removed = RemovalRules.removed(id -> mod && id.equals("cobblemonraiddens"),
                        new RemovalRules.Settings(false, false, false, false, flag));
                assertEquals(flag && mod ? Set.of("cobblemonraiddens:wishing_piece/wishing_piece_3_7", "cobblemonraiddens:wishing_piece/wishing_piece_5_7")
                        : Set.of(), removed, "flag " + flag + ", mod " + mod);
            }
        }
    }

    @Test
    void silverCapsGoOnlyWithTheModAndTheFlag() {
        for (boolean flag : new boolean[]{false, true}) {
            for (boolean mod : new boolean[]{false, true}) {
                Set<String> removed = RemovalRules.removed(id -> mod && id.equals("brendons_bottlecaps"),
                        new RemovalRules.Settings(false, false, false, flag));
                assertEquals(flag && mod ? Set.copyOf(RemovalRules.SILVER_CAPS) : Set.of(), removed, "flag " + flag + ", mod " + mod);
            }
        }
        assertEquals(6, RemovalRules.SILVER_CAPS.size());
        // the Golden Cap is a different switch and needs New Age
        assertEquals(Set.of(RemovalRules.GOLDEN_CAP), RemovalRules.removed(id -> id.equals("brendons_bottlecaps") || id.equals("create_new_age"),
                new RemovalRules.Settings(false, false, true, false)));
        // without New Age the silver caps are replaced all the same (precision mechanism instead of the Energiser)
        assertEquals(Set.copyOf(RemovalRules.SILVER_CAPS), RemovalRules.removed(id -> id.equals("brendons_bottlecaps"),
                new RemovalRules.Settings(false, false, true, true)));
    }
}
