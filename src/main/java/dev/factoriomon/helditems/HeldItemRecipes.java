package dev.factoriomon.helditems;

import com.mojang.logging.LogUtils;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.config.HeldItemMode;
import dev.factoriomon.registry.FmTags;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Switches the crafting table recipes of held items off in {@link HeldItemMode#CREATE} (DESIGN.md 18), the way
 * {@code CobblemonPots} switches the campfire pot off: a reload listener added after the vanilla ones takes the recipes
 * the {@link RecipeManager} has just loaded and puts them back without every recipe that
 * <ul>
 * <li>is of a serializer of {@link HeldItemIds#REMOVED_TYPES} (crafting table, smithing table, Cobblemon's brewing
 * stand), and</li>
 * <li>makes an item of the tag {@code factoriomon:create_mode/held_items}, {@code create_mode/mega_items} or
 * {@code create_mode/form_items} (or {@code create_mode/form_line} while that line is on), and</li>
 * <li>is not an exchange: a recipe with at least one ingredient, all of whose ingredients are in
 * {@code factoriomon:create_mode/held_item_exchange_inputs}, stays.</li>
 * </ul>
 * Mechanical Crafters, Create's machines and every other type are never touched, so no recipe of ours can be removed
 * by it. In {@link HeldItemMode#VANILLA} the listener does nothing at all.
 * <p>
 * The tags are read from the condition context of this reload, not from the item registry: NeoForge binds the newly
 * loaded tags to the registries only after every reload listener has run ({@code ReloadableServerResources}), so
 * {@code ItemStack.is(tag)} here would see the tags of the previous load, or none on the first one.
 */
public final class HeldItemRecipes {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** Stands for the recipes of held item mode CREATE. */
    public static final ResourceLocation MARKER_RECIPE = FactorioMon.id("sequenced_assembly/held_item/power_core");

    /** How many recipes the last reload removed (game tests); -1 before the first reload. */
    private static volatile int lastRemoved = -1;

    private HeldItemRecipes() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(HeldItemRecipes::addReloadListener);
    }

    private static void addReloadListener(AddReloadListenerEvent event) {
        RecipeManager recipes = event.getServerResources().getRecipeManager();
        HolderLookup.Provider registries = event.getRegistryAccess();
        ICondition.IContext context = event.getConditionContext();
        event.addListener((ResourceManagerReloadListener) resources ->
                lastRemoved = switchOff(recipes, registries, context, FmConfig.heldItemMode()));
    }

    public static int lastRemoved() {
        return lastRemoved;
    }

    /** Removes the crafting table recipes of tagged held items in {@link HeldItemMode#CREATE}; returns how many. */
    public static int switchOff(RecipeManager recipes, HolderLookup.Provider registries, ICondition.IContext context,
                                HeldItemMode mode) {
        if (mode != HeldItemMode.CREATE) {
            return 0;
        }
        Set<Item> held = items(context, FmTags.HELD_ITEMS);
        held.addAll(items(context, FmTags.MEGA_ITEMS));
        held.addAll(items(context, FmTags.FORM_ITEMS));
        if (FmConfig.on(FmConfig.COMMON.formLine)) { // else the table is their only way
            held.addAll(items(context, FmTags.FORM_LINE));
        }
        Set<Item> exchange = items(context, FmTags.HELD_ITEM_EXCHANGE_INPUTS);
        List<RecipeHolder<?>> kept = new ArrayList<>();
        int removed = 0;
        for (RecipeHolder<?> holder : recipes.getRecipes()) {
            if (removed(holder, registries, context, held, exchange)) {
                removed++;
            } else {
                kept.add(holder);
            }
        }
        if (removed > 0) {
            recipes.replaceRecipes(kept);
        }
        LOGGER.info("FactorioMon held item mode CREATE: {} recipes of {} tagged held items removed, {} recipes kept",
                removed, held.size(), kept.size());
        return removed;
    }

    public static boolean removed(RecipeHolder<?> holder, HolderLookup.Provider registries, ICondition.IContext context,
                                  Set<Item> held, Set<Item> exchange) {
        String serializer = String.valueOf(BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer()));
        if (!HeldItemIds.REMOVED_TYPES.contains(serializer)) {
            return false; // no need to ask for the result
        }
        ItemStack out;
        try {
            out = holder.value().getResultItem(registries);
        } catch (RuntimeException e) {
            return false; // a special recipe without a fixed result
        }
        boolean resultInTag = !out.isEmpty() && held.contains(out.getItem());
        return HeldItemIds.removed(serializer, resultInTag, resultInTag && onlyExchangeInputs(holder, context, exchange));
    }

    /** At least one ingredient, and every item of every ingredient is an exchange input. */
    private static boolean onlyExchangeInputs(RecipeHolder<?> holder, ICondition.IContext context, Set<Item> exchange) {
        int ingredients = 0;
        for (Ingredient ingredient : holder.value().getIngredients()) {
            Set<Item> items = items(ingredient, context);
            if (items.isEmpty()) {
                continue;
            }
            ingredients++;
            if (!exchange.containsAll(items)) {
                return false;
            }
        }
        return ingredients > 0;
    }

    private static Set<Item> items(Ingredient ingredient, ICondition.IContext context) {
        Set<Item> items = new HashSet<>();
        if (ingredient.isCustom()) {
            for (ItemStack stack : ingredient.getItems()) {
                items.add(stack.getItem());
            }
            return items;
        }
        for (Ingredient.Value value : ingredient.getValues()) {
            if (value instanceof Ingredient.TagValue(TagKey<Item> tag)) {
                items.addAll(items(context, tag));
            } else {
                value.getItems().forEach(stack -> items.add(stack.getItem()));
            }
        }
        return items;
    }

    private static Set<Item> items(ICondition.IContext context, TagKey<Item> tag) {
        Set<Item> items = new HashSet<>();
        for (Holder<Item> holder : context.getTag(tag)) {
            items.add(holder.value());
        }
        return items;
    }

    /**
     * Whether the recipes of held item mode CREATE are loaded (the power core line stands for all). On a client this is
     * what the server sent, so JEI follows the server's mode.
     */
    public static boolean createModeLoaded(RecipeManager recipes) {
        return recipes.byKey(MARKER_RECIPE).isPresent();
    }
}
