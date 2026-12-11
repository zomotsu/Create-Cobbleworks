package dev.factoriomon.cooking;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Which recipes belong to Cobblemon's campfire pot (DESIGN.md 17), by ids only: no game class, so unit tests check it
 * against the recipes of the Cobblemon jar. Used by {@link CobblemonPots}.
 */
public final class PotRecipeIds {
    public static final List<String> COLOURS = List.of("black", "blue", "green", "pink", "red", "white", "yellow");
    /** The two recipe types the campfire pot cooks with. */
    public static final Set<String> RECIPE_TYPES = Set.of("cobblemon:cooking_pot", "cobblemon:cooking_pot_shapeless");
    /**
     * 0.7.1: Cobblemon's brewing stand recipe type (27 recipes in 1.8.4). Cooking mode CREATE switches it off too: the
     * Mixer and the Apothecary Vat make every one of its results. Vanilla potions are another type and never touched.
     */
    public static final String BREWING_STAND_TYPE = "cobblemon:brewing_stand";
    /** The seven campfire pot items. */
    public static final Set<String> POT_ITEMS = COLOURS.stream().map(c -> "cobblemon:campfire_pot_" + c)
            .collect(Collectors.toUnmodifiableSet());

    private PotRecipeIds() {
    }

    /**
     * Whether cooking mode CREATE removes the recipe: the campfire pot's ({@link #ofThePot}) and every recipe of
     * Cobblemon's brewing stand, whatever its result.
     */
    public static boolean removedInCreateCooking(String recipeType, String resultItem) {
        return BREWING_STAND_TYPE.equals(recipeType) || ofThePot(recipeType, resultItem);
    }

    /** Whether a recipe of this type with this result (an item id, {@code null} if unknown) belongs to the pot. */
    public static boolean ofThePot(String recipeType, String resultItem) {
        return RECIPE_TYPES.contains(recipeType) || (resultItem != null && POT_ITEMS.contains(resultItem));
    }
}
