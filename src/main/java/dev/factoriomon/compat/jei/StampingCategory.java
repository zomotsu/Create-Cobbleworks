package dev.factoriomon.compat.jei;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.stamp.StampingRecipe;
import dev.factoriomon.registry.FmBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;

/** «Штамповка» (0.6.0): item, the Stamp Press, the stamped blank. */
public final class StampingCategory extends AbstractRecipeCategory<RecipeHolder<StampingRecipe>> {
    public static final RecipeType<RecipeHolder<StampingRecipe>> TYPE =
            RecipeType.createRecipeHolderType(FactorioMon.id("stamping"));
    private static final int WIDTH = 116;
    private static final int HEIGHT = 36;
    private final IDrawableStatic arrow;
    private final IDrawable press;

    public StampingCategory(IGuiHelper gui) {
        super(TYPE, Component.translatable(FactorioMon.ID + ".jei.stamping.title"),
                gui.createDrawableItemStack(FmBlocks.STAMP_PRESS.asStack()), WIDTH, HEIGHT);
        this.arrow = gui.getRecipeArrow();
        this.press = gui.createDrawableItemStack(FmBlocks.STAMP_PRESS.asStack());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<StampingRecipe> holder, IFocusGroup focuses) {
        StampingRecipe r = holder.value();
        builder.addInputSlot(4, 14).setStandardSlotBackground().addIngredients(r.getIngredients().get(0));
        builder.addOutputSlot(94, 14).setOutputSlotBackground()
                .addItemStacks(r.getRollableResultsAsItemStacks());
        builder.addSlot(RecipeIngredientRole.CATALYST, 50, 0).addItemStack(FmBlocks.STAMP_PRESS.asStack());
    }

    @Override
    public void draw(RecipeHolder<StampingRecipe> recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, 45, 18);
    }
}
