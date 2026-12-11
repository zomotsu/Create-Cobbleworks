package dev.factoriomon.content.stamp;

import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import dev.factoriomon.registry.FmRecipes;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * «Штамповка» (0.6.0): one item in, one out, done only by the Stamp Press. A {@link PressingRecipe} so the press code of
 * Create runs it, but of its own type: a Mechanical Press never finds it, and the Stamp Press finds nothing else.
 */
public class StampingRecipe extends PressingRecipe {
    public StampingRecipe(ProcessingRecipeParams params) {
        super(params);
    }

    @Override
    public RecipeType<?> getType() {
        return FmRecipes.STAMPING.get();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FmRecipes.STAMPING_SERIALIZER.get();
    }
}
