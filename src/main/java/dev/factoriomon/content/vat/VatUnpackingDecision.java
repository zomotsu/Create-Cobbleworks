package dev.factoriomon.content.vat;

import java.util.List;
import java.util.function.BiPredicate;

/**
 * Whether the Apothecary Vat may take a Create package (0.9.0, PLAN_090 6.1), without Minecraft. A package is taken only if, with what
 * the vat already holds, every item fits an ingredient of <b>one and the same</b> recipe: the whole of it (k copies) or a part of it
 * (the rest comes in another package). A package of two recipes, or with an item no recipe takes, is refused and stays at the packager:
 * otherwise the vat would hold a mixture it can never brew, and nothing can pull the inputs out again.
 */
public final class VatUnpackingDecision {
    private VatUnpackingDecision() {
    }

    /**
     * @param recipes  ingredients of each vat recipe
     * @param existing what the vat holds
     * @param incoming what the package holds
     * @param fits     whether an ingredient takes an item
     */
    public static <I, T> boolean accepts(List<? extends List<I>> recipes, List<T> existing, List<T> incoming, BiPredicate<I, T> fits) {
        if (incoming.isEmpty()) {
            return false;
        }
        for (List<I> recipe : recipes) {
            if (allFit(recipe, existing, fits) && allFit(recipe, incoming, fits)) {
                return true;
            }
        }
        return false;
    }

    private static <I, T> boolean allFit(List<I> recipe, List<T> items, BiPredicate<I, T> fits) {
        for (T item : items) {
            boolean one = false;
            for (I ingredient : recipe) {
                if (fits.test(ingredient, item)) {
                    one = true;
                    break;
                }
            }
            if (!one) {
                return false;
            }
        }
        return true;
    }
}
