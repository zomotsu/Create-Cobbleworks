package dev.factoriomon.content.vat;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which Create packages the vat takes (0.9.0, PLAN_090 6.1), on strings: ingredient equals item. */
class VatUnpackingDecisionTest {
    private static final List<List<String>> RECIPES = List.of(
            List.of("brew", "sitrus"),          // Hyper Potion
            List.of("brew", "hopo"),            // Elixir
            List.of("root", "sugar"));          // Revive

    private static boolean accepts(List<String> existing, List<String> incoming) {
        return VatUnpackingDecision.accepts(RECIPES, existing, incoming, String::equals);
    }

    @Test
    void emptyVatTakesAWholeOrPartialRecipe() {
        assertTrue(accepts(List.of(), List.of("brew", "sitrus")));
        assertTrue(accepts(List.of(), List.of("brew")));
        assertTrue(accepts(List.of(), List.of("root", "root", "sugar", "sugar")), "k copies");
    }

    @Test
    void secondRecipeIsRefused() {
        assertFalse(accepts(List.of("brew", "sitrus"), List.of("brew", "hopo")));
        assertFalse(accepts(List.of(), List.of("brew", "sitrus", "hopo")), "a package of two recipes");
        assertFalse(accepts(List.of("root"), List.of("brew")));
    }

    @Test
    void strayItemAndEmptyPackageAreRefused() {
        assertFalse(accepts(List.of(), List.of("dirt")));
        assertFalse(accepts(List.of("brew"), List.of("sitrus", "dirt")));
        assertFalse(accepts(List.of(), List.of()));
    }

    @Test
    void partOfTheSameRecipeCompletesIt() {
        assertTrue(accepts(List.of("brew"), List.of("sitrus")));
        assertTrue(accepts(List.of("brew", "sitrus"), List.of("brew", "sitrus")));
    }

    @Test
    void aMixtureAlreadyInsideRefusesEverything() {
        assertFalse(accepts(List.of("brew", "sitrus", "hopo"), List.of("brew")));
    }
}
