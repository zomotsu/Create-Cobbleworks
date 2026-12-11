package dev.factoriomon.compat.jei;

import com.simibubi.create.AllBlocks;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.calibrator.CalibratingRecipe;
import dev.factoriomon.content.calibrator.CalibrationMath;
import dev.factoriomon.content.calibrator.CalibratorBlockEntity;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;

import static dev.factoriomon.compat.jei.CalibratingLayout.*;

/**
 * «Калибровка» (DESIGN.md 3.6): input, balls out with the 0–3 lever range, scrap at L = 0, the RPM bar with the
 * window and the exact window, stress and the three levers. Numbers come from the server config the client has.
 * Coordinates are in {@link CalibratingLayout}: one fixed row per text line, so lines cannot overlap.
 */
public final class CalibratingCategory extends AbstractRecipeCategory<RecipeHolder<CalibratingRecipe>> {
    public static final RecipeType<RecipeHolder<CalibratingRecipe>> TYPE =
            RecipeType.createRecipeHolderType(FactorioMon.id("calibrating"));
    private final IDrawableStatic arrow;

    public CalibratingCategory(IGuiHelper gui) {
        super(TYPE, Component.translatable(key("title")), gui.createDrawableItemStack(FmBlocks.BALL_CALIBRATOR.asStack()), WIDTH, HEIGHT);
        this.arrow = gui.getRecipeArrow();
    }

    static String key(String path) {
        return FactorioMon.ID + ".jei.calibrating." + path;
    }

    private static CalibrationMath.Settings settings() {
        return FmConfig.calibrator();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CalibratingRecipe> holder, IFocusGroup focuses) {
        CalibratingRecipe r = holder.value();
        CalibrationMath.Settings s = settings();
        int low = r.yieldAt(0, s);
        int high = r.yieldAt(CalibrationMath.LEVERS, s);

        builder.addInputSlot(INPUT_X, SLOT_ROW).setStandardSlotBackground().addIngredients(r.ingredient());

        ItemStack shown = r.result();
        shown.setCount(low);
        builder.addOutputSlot(OUTPUT_X, SLOT_ROW).setOutputSlotBackground().addItemStack(shown)
                .addRichTooltipCallback((view, tooltip) -> {
                    tooltip.add(Component.translatable(key("yield"), low, high).withStyle(ChatFormatting.AQUA));
                    if (!r.dupe()) {
                        tooltip.add(Component.translatable(key("no_dupe")).withStyle(ChatFormatting.GOLD));
                    }
                    for (int l = 0; l <= CalibrationMath.LEVERS; l++) {
                        int n = r.yieldAt(l, s);
                        tooltip.add(Component.translatable(key("yield_at"), l, n).withStyle(ChatFormatting.GRAY));
                    }
                });

        if (!r.scrap().isEmpty()) {
            builder.addOutputSlot(SCRAP_X, SLOT_ROW).setOutputSlotBackground().addItemStack(r.scrap())
                    .addRichTooltipCallback((view, tooltip) -> scrapTooltip(r, tooltip));
        }

        // Levers: the die and boiled enamel are real ingredients (their «uses» lead here), the exact window is shown
        // with Create's Rotation Speed Controller.
        builder.addSlot(RecipeIngredientRole.CATALYST, DIE_X, LEVER_ROW).setStandardSlotBackground()
                .addItemStack(FmItems.PRECISION_CALIBRATION_DIE.asStack())
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(key("lever.die")).withStyle(ChatFormatting.GREEN)));
        // A full 16×16 fluid slot like Create's: the renderer's capacity is the amount itself (with the tank's 1000 mB
        // as capacity, 10 mB per ball drew a strip under one pixel high). JEI adds name and amount to the tooltip.
        int perBall = Math.max(1, s.enamelPerBall());
        builder.addSlot(RecipeIngredientRole.CATALYST, ENAMEL_X, LEVER_ROW).setStandardSlotBackground()
                .setFluidRenderer(perBall, false, FLUID_W, FLUID_H)
                .addIngredient(NeoForgeTypes.FLUID_STACK, new FluidStack(CalibratorBlockEntity.enamel(), perBall))
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable(key("lever.enamel"), s.enamelPerBall()).withStyle(ChatFormatting.GREEN)));
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, CONTROLLER_X, LEVER_ROW).setStandardSlotBackground()
                .addItemStack(AllBlocks.ROTATION_SPEED_CONTROLLER.asStack())
                .addRichTooltipCallback((view, tooltip) -> {
                    CalibrationMath.Window w = r.window().resolve(s);
                    tooltip.clear();
                    tooltip.add(Component.translatable(key("lever.exact"), w.exactMin(), w.exactMax()).withStyle(ChatFormatting.GREEN));
                });
        FmFluids.BOILED_ENAMEL.getBucket().ifPresent(bucket ->
                builder.addInvisibleIngredients(RecipeIngredientRole.CATALYST).addItemStack(new ItemStack(bucket)));
    }

    private static void scrapTooltip(CalibratingRecipe r, ITooltipBuilder tooltip) {
        CalibrationMath.Settings s = settings();
        double base = r.scrapChanceAt(0, s, ItemStack.EMPTY);
        tooltip.add(Component.translatable(key("scrap"), CalibratorBlockEntity.percent(base)).withStyle(ChatFormatting.GOLD));
        for (int l = 1; l <= r.zeroScrapLevers(); l++) {
            double c = r.scrapChanceAt(l, s, ItemStack.EMPTY);
            tooltip.add(Component.translatable(key("scrap_at"), l, CalibratorBlockEntity.percent(c)).withStyle(ChatFormatting.GRAY));
        }
        if (!r.elite()) {
            tooltip.add(Component.translatable(key("zero_scrap"), r.zeroScrapLevers()).withStyle(ChatFormatting.GREEN));
        }
        if (r.overspeed() == CalibratingRecipe.OverspeedMode.DESTROY) {
            tooltip.add(Component.translatable(key("overspeed_destroy")).withStyle(ChatFormatting.RED));
        }
    }

    @Override
    public void draw(RecipeHolder<CalibratingRecipe> holder, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        CalibratingRecipe r = holder.value();
        CalibrationMath.Settings s = settings();
        CalibrationMath.Window w = r.window().resolve(s);
        Font font = Minecraft.getInstance().font;
        arrow.draw(g, ARROW_X, ARROW_Y);

        line(g, font, Component.translatable(key("window"), CalibratorBlockEntity.windowName(r.window()), w.min(), w.max()),
                ROW_WINDOW, 0xFF404040);
        if (w.hasExact()) {
            line(g, font, Component.translatable(key("exact"), w.exactMin(), w.exactMax()), ROW_EXACT, 0xFF2E7D32);
        }
        double base = r.scrapChanceAt(0, s, ItemStack.EMPTY);
        line(g, font, Component.translatable(key("scrap_short"), CalibratorBlockEntity.percent(base)), ROW_SCRAP,
                base > 0 ? 0xFFB06000 : 0xFF2E7D32);
        line(g, font, Component.translatable(key("stress"), format(s.stressImpact(w.heavy()))), ROW_STRESS, 0xFF404040);
        line(g, font, Component.translatable(key("time"), format(r.ticks(s, ItemStack.EMPTY) / 20.0)), ROW_TIME, 0xFF404040);
        boolean destroy = r.overspeed() == CalibratingRecipe.OverspeedMode.DESTROY;
        line(g, font, Component.translatable(key(destroy ? "overspeed_short" : "overspeed_reject_short")), ROW_OVERSPEED,
                destroy ? 0xFFC62828 : 0xFF707070);

        // RPM bar 0..256: grey, window, exact window, overspeed zone (red if it destroys).
        g.fill(BAR_X - 1, BAR_Y - 1, BAR_X + BAR_W + 1, BAR_Y + BAR_H + 1, 0xFF303030);
        g.fill(BAR_X, BAR_Y, BAR_X + BAR_W, BAR_Y + BAR_H, 0xFF8B8B8B);
        g.fill(x(w.min()), BAR_Y, x(w.max()), BAR_Y + BAR_H, 0xFF4CAF50);
        if (w.hasExact()) {
            g.fill(x(w.exactMin()), BAR_Y, Math.max(x(w.exactMax()), x(w.exactMin()) + 1), BAR_Y + BAR_H, 0xFFB9F6CA);
        }
        if (w.max() < 256) {
            g.fill(x(w.max()), BAR_Y, BAR_X + BAR_W, BAR_Y + BAR_H,
                    r.overspeed() == CalibratingRecipe.OverspeedMode.DESTROY ? 0xFFC62828 : 0xFFB08A3E);
        }
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<CalibratingRecipe> holder, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (mouseY >= BAR_Y - 2 && mouseY <= BAR_Y + BAR_H + 2 && mouseX >= BAR_X && mouseX <= BAR_X + BAR_W) {
            CalibratingRecipe r = holder.value();
            CalibrationMath.Window w = r.window().resolve(settings());
            int rpm = (int) Math.round((mouseX - BAR_X) / BAR_W * 256);
            tooltip.add(Component.translatable(key("bar"), rpm));
            tooltip.add(Component.translatable(key("window"), CalibratorBlockEntity.windowName(r.window()), w.min(), w.max())
                    .withStyle(ChatFormatting.GREEN));
            if (w.hasExact()) {
                tooltip.add(Component.translatable(key("exact"), w.exactMin(), w.exactMax()).withStyle(ChatFormatting.AQUA));
            }
            tooltip.add(Component.translatable(key("below")).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable(r.overspeed() == CalibratingRecipe.OverspeedMode.DESTROY ? key("overspeed_destroy")
                    : key("overspeed_reject")).withStyle(ChatFormatting.GRAY));
        }
    }

    /** One text line in its own row; scaled down to {@link CalibratingLayout#TEXT_W} if it is wider. */
    private static void line(GuiGraphics g, Font font, Component text, int row, int color) {
        int y = rowY(row);
        float k = fitScale(font.width(text));
        if (k >= 1f) {
            g.drawString(font, text, TEXT_X, y, color, false);
            return;
        }
        g.pose().pushPose();
        g.pose().translate(TEXT_X, y + FONT_HEIGHT * (1 - k) / 2f, 0);
        g.pose().scale(k, k, 1f);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private static int x(int rpm) {
        return BAR_X + Math.round(Math.max(0, Math.min(256, rpm)) / 256f * BAR_W);
    }

    private static String format(double value) {
        return Math.abs(value - Math.round(value)) < 1e-6 ? String.valueOf(Math.round(value)) : String.format(java.util.Locale.ROOT, "%.1f", value);
    }

}
