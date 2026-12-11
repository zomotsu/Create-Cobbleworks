package dev.factoriomon.content;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import dev.factoriomon.registry.FmItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Firing of wet lids (0.3.0). The only recipes are {@code minecraft:campfire_cooking}: a campfire or a soul campfire
 * fires a wet lid, while a furnace, a blast furnace or a smoker never take one (they have no recipe for it). Create's
 * fans do not know campfire recipes, so {@code FanFiringMixin} lets the lava fan (blasting) and the fire or campfire
 * fan (smoking) fire a wet lid through the same recipes. Anything else goes on to Create unchanged; a wet lid without a
 * campfire recipe (hydrophobic or luminescent enamel) still burns in a lava fan, as before.
 * <p>
 * 0.5.0: the weather rock blank of held item mode CREATE (DESIGN.md 18) is heated the same way, by its campfire
 * recipe on a campfire or in a fire or lava fan; without that recipe (mode VANILLA) it goes on to Create unchanged.
 */
public final class FanFiring {
    private FanFiring() {
    }

    /** Whether fans fire this item by campfire recipes: wet lids and the weather rock blank. */
    public static boolean firedByCampfireRecipes(ItemStack stack) {
        return stack.is(FmItems.WET_BALL_LID.get()) || stack.is(FmItems.WEATHER_ROCK_BLANK.get());
    }

    /** The campfire recipe of a wet lid or a weather rock blank, if this stack is one and has one. */
    public static Optional<RecipeHolder<CampfireCookingRecipe>> recipe(ItemStack stack, Level level) {
        if (stack.isEmpty() || !firedByCampfireRecipes(stack)) {
            return Optional.empty();
        }
        return level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SingleRecipeInput(stack), level)
                .filter(AllRecipeTypes.CAN_BE_AUTOMATED);
    }

    /** The fired stack, the same count as the input, or empty when this is not a wet lid with a campfire recipe. */
    public static Optional<List<ItemStack>> fire(ItemStack stack, Level level) {
        return recipe(stack, level).map(holder -> RecipeApplier.applyRecipeOn(level, stack, holder.value(), false));
    }
}
