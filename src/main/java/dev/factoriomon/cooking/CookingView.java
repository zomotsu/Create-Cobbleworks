package dev.factoriomon.cooking;

import net.minecraft.world.item.crafting.RecipeManager;

/**
 * What a player sees of cooking (0.7.1, DESIGN.md 22.7), decided by the recipes the server sent, never by the client's
 * own {@code factoriomon-common.toml}: JEI builds its runtime on every join, so a client of mode POT that joins a server
 * of mode CREATE (or the other way round) gets the right list. Three facts, read from a {@link RecipeManager}:
 * <ul>
 * <li>{@code potLoaded}: Cobblemon's campfire pot has recipes (mode POT),</li>
 * <li>{@code brewingLoaded}: Cobblemon's brewing stand has recipes (mode POT),</li>
 * <li>{@code createLoaded}: the recipes of cooking mode CREATE are loaded (Mixer, Compactor, vat).</li>
 * </ul>
 * The modes never overlap: {@link #exclusive()} is false only for a broken world (a datapack that brings its own pot
 * or stand recipes back in CREATE), and then JEI shows everything that has recipes.
 */
public record CookingView(boolean potLoaded, boolean brewingLoaded, boolean createLoaded) {
    public static CookingView of(RecipeManager recipes) {
        return new CookingView(CobblemonPots.potRecipesLoaded(recipes), CobblemonPots.brewingStandRecipesLoaded(recipes),
                CobblemonPots.createCookingLoaded(recipes));
    }

    /** The seven campfire pots are listed only where the pot cooks. */
    public boolean showPots() {
        return potLoaded;
    }

    /**
     * The Apothecary Vat (item, page, category, catalyst), the caramel and its bucket, the unfinished XL candy: only where
     * the recipes of mode CREATE are loaded. In mode POT nothing of Create's cooking is left to show.
     */
    public boolean showCreateCooking() {
        return createLoaded;
    }

    /** Whether the mode is one thing: Create's cooking or Cobblemon's pot and stand, not both and not neither. */
    public boolean exclusive() {
        boolean cobblemon = potLoaded || brewingLoaded;
        return cobblemon != createLoaded;
    }
}
