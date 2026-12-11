package dev.factoriomon.cooking;

import com.mojang.logging.LogUtils;
import dev.factoriomon.config.CookingMode;
import dev.factoriomon.config.FmConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Switches Cobblemon's campfire pot off in {@link CookingMode#CREATE} (DESIGN.md 17). A reload listener added after
 * the vanilla ones (NeoForge appends {@link AddReloadListenerEvent} listeners, and {@code SimpleReloadInstance} runs
 * the apply steps in list order, each after the previous one) takes the recipes the {@link RecipeManager} has just
 * loaded and puts them back without
 * <ul>
 * <li>every recipe of the two campfire pot types ({@code cobblemon:cooking_pot}, {@code cobblemon:cooking_pot_shapeless}),
 * Cobblemon's 117 and any a datapack adds, and</li>
 * <li>every recipe whose result is one of the seven campfire pots (Cobblemon's crafting recipes), and</li>
 * <li>0.7.1: every recipe of Cobblemon's brewing stand ({@code cobblemon:brewing_stand}, 27 in 1.8.4): the Mixer and the
 * Apothecary Vat make all their results. The stand, its slots and Cobblemon's JEI page read the {@link RecipeManager}
 * only, so they go quiet with it. Vanilla potions are another recipe type and stay.</li>
 * </ul>
 * Nothing else changes, and in {@link CookingMode#POT} the listener does nothing at all. A placed pot stays a container:
 * Cobblemon looks its recipe up in the {@link RecipeManager} every tick and finds none, so nothing cooks and nothing is
 * lost. Clients get the reduced list with the recipe sync, which empties Cobblemon's JEI category.
 * Mixin-free on purpose: no Cobblemon file is copied, so a Cobblemon update cannot leave stale recipes behind.
 */
public final class CobblemonPots {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final Set<String> RECIPE_TYPES = PotRecipeIds.RECIPE_TYPES;
    public static final Set<String> POT_ITEMS = PotRecipeIds.POT_ITEMS;
    /** Stands for the recipes of cooking mode CREATE (69 in 0.7.0; three of them only with Mega Showdown). */
    public static final String BREWING_STAND_TYPE = PotRecipeIds.BREWING_STAND_TYPE;
    public static final ResourceLocation CARAMEL_RECIPE = ResourceLocation.fromNamespaceAndPath("factoriomon", "mixing/apricorn_caramel");

    private CobblemonPots() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CobblemonPots::addReloadListener);
    }

    private static void addReloadListener(AddReloadListenerEvent event) {
        RecipeManager recipes = event.getServerResources().getRecipeManager();
        HolderLookup.Provider registries = event.getRegistryAccess();
        event.addListener((ResourceManagerReloadListener) resources -> switchOff(recipes, registries, FmConfig.cookingMode()));
    }

    /** Removes the pot's recipes in {@link CookingMode#CREATE}; returns how many were removed. */
    public static int switchOff(RecipeManager recipes, HolderLookup.Provider registries, CookingMode mode) {
        if (mode != CookingMode.CREATE) {
            return 0;
        }
        List<RecipeHolder<?>> kept = new ArrayList<>();
        int removed = 0;
        for (RecipeHolder<?> holder : recipes.getRecipes()) {
            if (removedInCreateCooking(holder, registries)) {
                removed++;
            } else {
                kept.add(holder);
            }
        }
        if (removed > 0) {
            recipes.replaceRecipes(kept);
        }
        LOGGER.info("FactorioMon cooking mode CREATE: {} campfire pot and brewing stand recipes removed, {} recipes kept", removed, kept.size());
        return removed;
    }

    /**
     * Whether a recipe manager holds any campfire pot recipe. On a client this is what the server sent, so JEI and
     * tooltips follow the server's mode, not the client's own {@code factoriomon-common.toml}.
     */
    public static boolean potRecipesLoaded(RecipeManager recipes) {
        for (String id : RECIPE_TYPES) {
            var type = BuiltInRegistries.RECIPE_TYPE.getOptional(ResourceLocation.parse(id));
            if (type.isPresent() && !recipes.getAllRecipesFor(cast(type.get())).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether any recipe of Cobblemon's brewing stand is loaded (a client sees what its server sent). In a world of ours
     * the opposite of {@link #createCookingLoaded}: mode POT has the stand, mode CREATE has the Mixer and the vat.
     */
    public static boolean brewingStandRecipesLoaded(RecipeManager recipes) {
        var type = BuiltInRegistries.RECIPE_TYPE.getOptional(ResourceLocation.parse(BREWING_STAND_TYPE));
        return type.isPresent() && !recipes.getAllRecipesFor(cast(type.get())).isEmpty();
    }

    /** Whether the recipes of cooking mode CREATE are loaded (the caramel recipe stands for all 30). */
    public static boolean createCookingLoaded(RecipeManager recipes) {
        return recipes.byKey(CARAMEL_RECIPE).isPresent();
    }

    @SuppressWarnings("unchecked")
    private static <I extends net.minecraft.world.item.crafting.RecipeInput, T extends net.minecraft.world.item.crafting.Recipe<I>>
    net.minecraft.world.item.crafting.RecipeType<T> cast(net.minecraft.world.item.crafting.RecipeType<?> type) {
        return (net.minecraft.world.item.crafting.RecipeType<T>) type;
    }

    /** What mode CREATE removes: the pot's recipes ({@link #ofThePot}) and Cobblemon's brewing stand recipes. */
    public static boolean removedInCreateCooking(RecipeHolder<?> holder, HolderLookup.Provider registries) {
        String type = String.valueOf(BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType()));
        return BREWING_STAND_TYPE.equals(type) || ofThePot(holder, registries);
    }

    public static boolean ofThePot(RecipeHolder<?> holder, HolderLookup.Provider registries) {
        ResourceLocation type = BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType());
        String typeId = String.valueOf(type);
        if (RECIPE_TYPES.contains(typeId)) {
            return true; // no need to ask for the result
        }
        String result;
        try {
            ItemStack out = holder.value().getResultItem(registries);
            result = out.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(out.getItem()).toString();
        } catch (RuntimeException e) {
            result = null; // a special recipe without a fixed result
        }
        return PotRecipeIds.ofThePot(typeId, result);
    }
}
