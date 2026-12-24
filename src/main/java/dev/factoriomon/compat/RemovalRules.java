package dev.factoriomon.compat;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Which recipes of other mods {@link RecipeRemovals} removes (0.9.0, PLAN_090 1.7), as plain strings: no Minecraft class, so
 * a unit test checks the decision without a game. Entries: the Ability Patch of Mega Showdown, the Golden Cap and (final balance)
 * the six silver caps of Brendon's Bottle Caps and the crafting table recipes of Cobblemon's medicine in cooking mode CREATE;
 * later phases add a field to {@link Settings} and a line to {@link #removed}.
 */
public final class RemovalRules {
    public static final String MEGA_ABILITY_PATCH = "mega_showdown:ability_patch";
    /** The crafting table recipe of the Golden Cap (Brendon's Bottle Caps keeps its recipes in the {@code cobblemon_utility} namespace). */
    public static final String GOLDEN_CAP = "cobblemon_utility:golden_cap";

    /** The six silver caps (Bottle Caps keeps its recipes in {@code cobblemon_utility}). */
    public static final java.util.List<String> SILVER_CAPS = java.util.List.of(
            "cobblemon_utility:hp_silver_cap", "cobblemon_utility:atk_silver_cap", "cobblemon_utility:def_silver_cap",
            "cobblemon_utility:sp_atk_silver_cap", "cobblemon_utility:sp_def_silver_cap", "cobblemon_utility:speed_silver_cap");
    /**
     * Every crafting table (shapeless) recipe of Cobblemon 1.8.4 that makes a medicine, found by scanning {@code data/cobblemon/recipe/}
     * of the jar: the Remedy line (Remedy, Fine Remedy, and both ways to the Superb Remedy) and the Heal Powder. Potions, status heals,
     * Revives, Ethers, Elixirs and vitamins have no crafting table recipe in 1.8.4: they come from the campfire pot and the brewing stand,
     * which cooking mode CREATE switches off by recipe type (CobblemonPots). Cobblemon's own Create milling (Big Root to Remedy, Revival
     * Herb to Heal Powder) stays: the Heal Powder still comes from the Revival Herb and the Remedy from the Big Root.
     */
    public static final java.util.List<String> CRAFTING_MEDICINE = java.util.List.of(
            "cobblemon:remedy", "cobblemon:fine_remedy", "cobblemon:superb_remedy", "cobblemon:superb_remedy_2", "cobblemon:heal_powder");

    /** 1.3.0: the Wishing Pieces of Raid Dens that the raid line makes. Those from one star stay, so raids can be started without a factory. */
    public static final java.util.List<String> WISHING_PIECES = java.util.List.of(
            "cobblemonraiddens:wishing_piece/wishing_piece_3_7", "cobblemonraiddens:wishing_piece/wishing_piece_5_7");

    private RemovalRules() {
    }

    /** The settings the decision reads. */
    public record Settings(boolean cookingCreate, boolean replaceAbilityPatchRecipe, boolean bottleCapsGolden, boolean bottleCapsSilver,
                           boolean raidDensLine) {
        /** Without a word on the raid line (1.3.0): off. */
        public Settings(boolean cookingCreate, boolean replaceAbilityPatchRecipe, boolean bottleCapsGolden, boolean bottleCapsSilver) {
            this(cookingCreate, replaceAbilityPatchRecipe, bottleCapsGolden, bottleCapsSilver, false);
        }

        /** Without a word on the silver caps (final balance): off. */
        public Settings(boolean cookingCreate, boolean replaceAbilityPatchRecipe, boolean bottleCapsGolden) {
            this(cookingCreate, replaceAbilityPatchRecipe, bottleCapsGolden, false);
        }

        /** Without a word on the Golden Cap (phase 5): off. */
        public Settings(boolean cookingCreate, boolean replaceAbilityPatchRecipe) {
            this(cookingCreate, replaceAbilityPatchRecipe, false, false);
        }
    }

    /** Ids ({@code namespace:path}) of the recipes to remove for these mods and settings. */
    public static Set<String> removed(Predicate<String> modLoaded, Settings settings) {
        Set<String> ids = new LinkedHashSet<>();
        // Without this the chain of the Energiser, the vat and the ending would be bypassed at the crafting table
        if (settings.cookingCreate() && settings.replaceAbilityPatchRecipe() && modLoaded.test("mega_showdown")) {
            ids.add(MEGA_ABILITY_PATCH);
        }
        // The assembly exists only with New Age; without it the crafting table recipe has to stay or the chain breaks
        if (settings.bottleCapsGolden() && modLoaded.test("brendons_bottlecaps") && modLoaded.test("create_new_age")) {
            ids.add(GOLDEN_CAP);
        }
        // The assembly works with and without New Age (a precision mechanism and an electron tube instead of the Energiser)
        if (settings.bottleCapsSilver() && modLoaded.test("brendons_bottlecaps")) {
            ids.addAll(SILVER_CAPS);
        }
        // The line works with and without New Age
        if (settings.raidDensLine() && modLoaded.test("cobblemonraiddens")) {
            ids.addAll(WISHING_PIECES);
        }
        // Cooking mode CREATE: the Remedy line is on the Mixer (and the Heal Powder on Create's milling), not on the crafting table
        if (settings.cookingCreate()) {
            ids.addAll(CRAFTING_MEDICINE);
        }
        return ids;
    }
}
