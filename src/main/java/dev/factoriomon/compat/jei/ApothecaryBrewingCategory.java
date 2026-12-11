package dev.factoriomon.compat.jei;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.vat.ApothecaryBrewingRecipe;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity;
import dev.factoriomon.registry.FmBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;
import java.util.Locale;

/**
 * «Аптечный чан» (0.7.0): up to nine inputs, water, the vat, up to four results; the lowest tier and the base time.
 * 0.7.1: the two captions share the bottom line without a fixed offset: the tier is drawn at the left edge, the time ends at
 * the right edge (measured with the font), and if a translation is ever too long for both the tier is shortened with an
 * ellipsis instead of running into the time.
 */
public final class ApothecaryBrewingCategory extends AbstractRecipeCategory<RecipeHolder<ApothecaryBrewingRecipe>> {
    public static final RecipeType<RecipeHolder<ApothecaryBrewingRecipe>> TYPE =
            RecipeType.createRecipeHolderType(FactorioMon.id("apothecary_brewing"));
    public static final int WIDTH = 160;
    /** Least empty pixels between the tier and the time. */
    public static final int CAPTION_GAP = 6;
    private static final int HEIGHT = 68;
    private final IDrawableStatic arrow;

    public ApothecaryBrewingCategory(IGuiHelper gui) {
        super(TYPE, Component.translatable(FactorioMon.ID + ".jei.apothecary_brewing.title"),
                gui.createDrawableItemStack(FmBlocks.APOTHECARY_VAT.asStack()), WIDTH, HEIGHT);
        this.arrow = gui.getRecipeArrow();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<ApothecaryBrewingRecipe> holder, IFocusGroup focuses) {
        ApothecaryBrewingRecipe r = holder.value();
        IRecipeSlotBuilder firstInput = null;
        for (int i = 0; i < r.ingredientList().size(); i++) {
            IRecipeSlotBuilder slot = builder.addInputSlot(1 + (i % 3) * 18, 1 + (i / 3) * 18).setStandardSlotBackground()
                    .addIngredients(r.ingredientList().get(i));
            if (i == 0) {
                firstInput = slot;
            }
        }
        // 1.0.0: a recipe with "copy_base" makes the item of its first input: the output cycles with the input and shows the same item
        boolean copyBase = r.seasoning() != null && r.seasoning().copyBase();
        List<ItemStack> baseItems = copyBase ? List.of(r.ingredientList().get(0).getItems()) : List.of();
        if (r.water() > 0) {
            builder.addInputSlot(62, 37).setStandardSlotBackground()
                    .setFluidRenderer(r.water(), false, 16, 16)
                    .addIngredient(NeoForgeTypes.FLUID_STACK, new FluidStack(Fluids.WATER, r.water()));
        }
        List<ItemStack> results = r.results();
        if (results.size() == 1) {
            // one result: the big 26x26 output frame (its slot at 113,10 puts the frame at 108..134)
            IRecipeSlotBuilder out = builder.addOutputSlot(113, 10).setOutputSlotBackground();
            if (copyBase && !baseItems.isEmpty()) {
                out.addItemStacks(baseItems);
                builder.createFocusLink(firstInput, out);
            } else {
                out.addItemStack(results.get(0));
            }
        } else {
            // 0.9.0: several results use standard 18x18 slots with a 20 px step, so the frames never overlap:
            // columns at x 117 and 137 (right edge 155 of 160), rows centred on the arrow line (y 27)
            int rows = (results.size() + 1) / 2;
            int top = 27 - (rows * 20 - 2) / 2;
            for (int i = 0; i < results.size(); i++) {
                builder.addOutputSlot(117 + (i % 2) * 20, top + (i / 2) * 20).setStandardSlotBackground().addItemStack(results.get(i));
            }
        }
        builder.addSlot(RecipeIngredientRole.CATALYST, 62, 3).addItemStack(FmBlocks.APOTHECARY_VAT.asStack());
    }

    /** "Seasoning: ride boosts": the processors by their names in the language file, cut with an ellipsis if they do not fit the page. */
    public static String seasoningCaption(List<String> processors, net.minecraft.client.gui.Font font) {
        String names = String.join(", ", processors.stream()
                .map(n -> Component.translatable(FactorioMon.ID + ".vat.seasoning." + n).getString()).toList());
        String text = Component.translatable(FactorioMon.ID + ".jei.apothecary_brewing.seasoning", names).getString();
        return font.width(text) <= WIDTH - 2 ? text : font.plainSubstrByWidth(text, WIDTH - 2 - font.width("…")) + "…";
    }

    @Override
    public void draw(RecipeHolder<ApothecaryBrewingRecipe> holder, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, 84, 19);
        ApothecaryBrewingRecipe r = holder.value();
        var font = Minecraft.getInstance().font;
        Component tier = Component.translatable(FactorioMon.ID + ".jei.apothecary_brewing.tier",
                ApothecaryVatBlockEntity.roman(r.minTier()));
        Component time = Component.translatable(FactorioMon.ID + ".jei.apothecary_brewing.time",
                String.format(Locale.ROOT, "%.1f", r.processingTime() / 20.0));
        if (r.seasoning() != null) {
            // a seasoned recipe: the inputs after the first are seasonings (up to three), named by what they add to the result (1.0.0)
            graphics.drawString(font, seasoningCaption(r.seasoning().processors(), font), 1, 42, 0xFF404040, false);
        }
        int timeWidth = font.width(time);
        int tierRoom = WIDTH - 2 - timeWidth - CAPTION_GAP;
        String tierText = font.width(tier) <= tierRoom ? tier.getString()
                : font.plainSubstrByWidth(tier.getString(), Math.max(0, tierRoom - font.width("…"))) + "…";
        graphics.drawString(font, tierText, 1, HEIGHT - 9, 0xFF404040, false);
        graphics.drawString(font, time, WIDTH - timeWidth - 1, HEIGHT - 9, 0xFF404040, false);
    }
}
