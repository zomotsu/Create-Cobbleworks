package dev.factoriomon.compat;

import com.mojang.logging.LogUtils;
import dev.factoriomon.config.CookingMode;
import dev.factoriomon.config.FmConfig;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Removes recipes of other mods that a chain of ours replaces (0.9.0, PLAN_090 1.7), by id. A reload listener added after the
 * vanilla ones, wired as {@code CobblemonPots} and {@code HeldItemRecipes} are: it takes the recipes the
 * {@link RecipeManager} has just loaded and puts back all but the removed ones. Which ids go is decided by the pure
 * {@link RemovalRules#removed}.
 * <p>
 * Phase 5: {@code cobblemon_utility:golden_cap} when Bottle Caps and New Age are loaded and {@code bottleCapsGolden} (and {@code useNewAge}) are on.
 * Final balance: the six silver caps with {@code recipes.bottleCapsSilver}; in cooking mode CREATE the crafting table recipes of Cobblemon's
 * medicine ({@link RemovalRules#CRAFTING_MEDICINE}), which the Mixer replaces.
 * Phase 1: {@code mega_showdown:ability_patch} (crafting table), in cooking mode CREATE with
 * {@code recipes.replaceAbilityPatchRecipe}: otherwise the chain of the Energiser, the vat and the ending would be bypassed at
 * the crafting table.
 */
public final class RecipeRemovals {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** How many recipes the last reload removed (game tests); -1 before the first reload. */
    private static volatile int lastRemoved = -1;

    private RecipeRemovals() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RecipeRemovals::addReloadListener);
    }

    private static void addReloadListener(AddReloadListenerEvent event) {
        RecipeManager recipes = event.getServerResources().getRecipeManager();
        event.addListener((ResourceManagerReloadListener) resources ->
                lastRemoved = switchOff(recipes, id -> ModList.get().isLoaded(id), settings()));
    }

    /** The current settings of the common config (their defaults while it is not loaded). */
    public static RemovalRules.Settings settings() {
        return new RemovalRules.Settings(FmConfig.cookingMode() == CookingMode.CREATE,
                FmConfig.on(FmConfig.COMMON.replaceAbilityPatchRecipe), FmConfig.on(FmConfig.COMMON.bottleCapsGolden) && FmConfig.on(FmConfig.COMMON.useNewAge), // our assembly needs New Age used
                FmConfig.on(FmConfig.COMMON.bottleCapsSilver), FmConfig.on(FmConfig.COMMON.raidDensLine));
    }

    public static int lastRemoved() {
        return lastRemoved;
    }

    /** Removes the recipes of {@link RemovalRules#removed}; returns how many were removed. */
    public static int switchOff(RecipeManager recipes, Predicate<String> modLoaded, RemovalRules.Settings settings) {
        Set<String> ids = RemovalRules.removed(modLoaded, settings);
        if (ids.isEmpty()) {
            return 0;
        }
        List<RecipeHolder<?>> kept = new ArrayList<>();
        int removed = 0;
        for (RecipeHolder<?> holder : recipes.getRecipes()) {
            if (ids.contains(holder.id().toString())) {
                removed++;
            } else {
                kept.add(holder);
            }
        }
        if (removed > 0) {
            recipes.replaceRecipes(kept);
        }
        LOGGER.info("FactorioMon recipe removals: {} of {} recipes removed", removed, ids);
        return removed;
    }
}
