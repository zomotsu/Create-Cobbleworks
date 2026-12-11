package dev.factoriomon.compat.cobblemon;

import com.cobblemon.mod.common.item.crafting.SeasoningProcessor;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

/**
 * The one place that calls Cobblemon's seasoning processors ({@code SeasoningProcessor}, 0.9.0 PLAN_090 1.2; generalised in 1.0.0 PLAN_100 1), so
 * that {@code content.vat} does not import Cobblemon. The pot applies the processors named in its recipe to a dish made with seasonings; the
 * Apothecary Vat does the same for a recipe with a {@code seasoning} object, by the same names, from the same registry
 * ({@code SeasoningProcessor.Companion.getProcessors()}): so what a recipe of the vat does is what Cobblemon's own processor does.
 */
public final class CobblemonSeasoning {
    private CobblemonSeasoning() {
    }

    private static Map<String, SeasoningProcessor> registry() {
        return SeasoningProcessor.Companion.getProcessors();
    }

    /** Whether Cobblemon has a processor of this name (the names of the pot's JSON: {@code ingredient}, {@code spawn_bait}, ...). */
    public static boolean isKnown(String name) {
        return registry().containsKey(name);
    }

    /** The names Cobblemon registers, for tests. */
    public static java.util.Set<String> names() {
        return java.util.Set.copyOf(registry().keySet());
    }

    /** Applies the named processors, in this order, to {@code result}: {@code seasonings} are one stack each, without the base item. */
    public static void apply(ItemStack result, List<ItemStack> seasonings, List<String> processors) {
        for (String name : processors) {
            SeasoningProcessor processor = registry().get(name);
            if (processor == null) {
                throw new IllegalStateException("Unknown seasoning processor " + name);
            }
            processor.apply(result, seasonings);
        }
    }

    /** Whether one of the named processors takes the seasoning up (Cobblemon's {@code consumesItem}): the pot would use the item. */
    public static boolean consumes(List<String> processors, ItemStack seasoning) {
        for (String name : processors) {
            SeasoningProcessor processor = registry().get(name);
            if (processor != null && processor.consumesItem(seasoning)) {
                return true;
            }
        }
        return false;
    }
}
