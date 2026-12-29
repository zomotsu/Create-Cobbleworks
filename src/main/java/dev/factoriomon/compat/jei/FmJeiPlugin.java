package dev.factoriomon.compat.jei;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.Ball;
import dev.factoriomon.content.Coating;
import dev.factoriomon.cooking.CobblemonPots;
import dev.factoriomon.cooking.CookingView;
import dev.factoriomon.content.WetBallLidItem;
import dev.factoriomon.data.FmTexts;
import dev.factoriomon.helditems.HeldItemRecipes;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmComponents;
import dev.factoriomon.registry.FmCreativeTab;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmItems;
import dev.factoriomon.registry.FmRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import com.simibubi.create.AllBlocks;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.vanilla.IJeiBrewingRecipe;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmokingRecipe;
import dev.factoriomon.content.FanFiring;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI: subtypes of the wet lid by {@code factoriomon:coating}, the «Калибровка» category, info pages
 * (DESIGN.md 3.6), the Encased Fan as a catalyst of campfire cooking (wet lids, 0.3.0), and the cooking mode of
 * 0.4.0: the caramel's info page and the list hidden by mode (DESIGN.md 17); the Apothecary Vat (0.7.0, hidden in mode POT).
 */
@JeiPlugin
public final class FmJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = FactorioMon.id("jei");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(FmItems.WET_BALL_LID.get(), new ISubtypeInterpreter<>() {
            @Override
            public @Nullable Object getSubtypeData(ItemStack stack, UidContext context) {
                return stack.get(FmComponents.COATING.get());
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                Coating coating = stack.get(FmComponents.COATING.get());
                return coating == null ? "" : BuiltInRegistries.ITEM.getKey(coating.base()) + "/" + coating.coat().id;
            }
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new CalibratingCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new StampingCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new ApothecaryBrewingCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level != null) {
            registration.addRecipes(CalibratingCategory.TYPE, level.getRecipeManager().getAllRecipesFor(FmRecipes.CALIBRATING.get()));
            registration.addRecipes(StampingCategory.TYPE, level.getRecipeManager().getAllRecipesFor(FmRecipes.STAMPING.get()));
            registration.addRecipes(ApothecaryBrewingCategory.TYPE, level.getRecipeManager().getAllRecipesFor(FmRecipes.APOTHECARY_BREWING.get()));
            addFanTabs(registration, level);
        }
        CookingView view = view();

        info(registration, FmBlocks.BALL_CALIBRATOR.asStack(), FmTexts.INFO_CALIBRATOR);
        info(registration, FmItems.PRECISION_CALIBRATION_DIE.asStack(), FmTexts.INFO_DIE);
        info(registration, FmBlocks.STAMP_PRESS.asStack(), FmTexts.INFO_STAMP_PRESS);
        info(registration, FmBlocks.POKE_DYNAMO.asStack(), FmTexts.INFO_POKE_DYNAMO);
        info(registration, FmBlocks.POKE_TREADMILL.asStack(), FmTexts.INFO_POKE_TREADMILL);
        info(registration, FmBlocks.POKE_HEARTH.asStack(), FmTexts.INFO_POKE_HEARTH);
        info(registration, FmBlocks.POKE_SPRING.asStack(), FmTexts.INFO_POKE_SPRING);
        info(registration, FmBlocks.POKE_FREEZER.asStack(), FmTexts.INFO_POKE_FREEZER);
        info(registration, FmBlocks.POKE_GENERATOR.asStack(), FmTexts.INFO_POKE_GENERATOR);
        info(registration, FmItems.RADAR.asStack(), FmTexts.INFO_POKEMON_RADAR);
        if (view.showCreateCooking()) { // 0.7.1: not a trace of the vat in mode POT, not even an info page
            info(registration, FmBlocks.APOTHECARY_VAT.asStack(),
                    dev.factoriomon.config.VatPowerSource.newAgeActive() ? FmTexts.INFO_APOTHECARY_VAT : FmTexts.INFO_APOTHECARY_VAT_BURNER);
        }
        info(registration, FmItems.BAKED_APRICORN.asStack(), FmTexts.INFO_BAKED_APRICORN);
        // 0.5.0: windmills and ancient balls (they shatter above their window; the elite Origin only waits)
        List<ItemStack> windy = new ArrayList<>();
        windy.add(FmBlocks.BALL_CALIBRATOR.asStack());
        for (Ball ball : Ball.values()) {
            if (ball.ancient && !ball.elite) {
                windy.add(FmItems.UNCALIBRATED.get(ball).asStack());
            }
        }
        registration.addIngredientInfo(windy, VanillaTypes.ITEM_STACK, Component.translatable(FmTexts.INFO_WIND));
        registration.addIngredientInfo(List.of(FmItems.STAMPED_BLANKS.get(FmItems.Tier.COPPER).asStack(),
                FmItems.BALL_BASES.get(FmItems.Tier.COPPER).asStack(),
                FmItems.UNSOLDERED_COPPER_CORE.asStack(), FmItems.MECHANISMS.get(FmItems.Tier.COPPER).asStack()),
                VanillaTypes.ITEM_STACK, Component.translatable(FmTexts.INFO_COPPER_LINE));
        FmFluids.BOILED_ENAMEL.getBucket().ifPresent(b -> info(registration, new ItemStack(b), FmTexts.INFO_ENAMEL));
        registration.addIngredientInfo(new FluidStack((net.minecraft.world.level.material.Fluid) FmFluids.BOILED_ENAMEL.getSource(), 1000), NeoForgeTypes.FLUID_STACK,
                Component.translatable(FmTexts.INFO_ENAMEL));
        List<ItemStack> casings = List.of(FmItems.DEFORMED_COPPER_CASING.asStack(), FmItems.DEFORMED_IRON_CASING.asStack(),
                FmItems.DEFORMED_BRASS_CASING.asStack(), FmItems.SPLINTERED_ANCIENT_CASING.asStack());
        registration.addIngredientInfo(casings, VanillaTypes.ITEM_STACK, Component.translatable(FmTexts.INFO_SCRAP_LOOP));
        List<ItemStack> wetLids = new ArrayList<>();
        for (Coating coating : FmCreativeTab.knownWetLids()) {
            wetLids.add(WetBallLidItem.withCoating(FmItems.WET_BALL_LID.get(), coating, 1));
        }
        registration.addIngredientInfo(wetLids, VanillaTypes.ITEM_STACK, Component.translatable(FmTexts.INFO_WET_LID));
        // 0.4.0, cooking mode CREATE
        if (view.showCreateCooking()) {
            FmFluids.APRICORN_CARAMEL.getBucket().ifPresent(b -> info(registration, new ItemStack(b), FmTexts.INFO_CARAMEL));
            registration.addIngredientInfo(caramel(), NeoForgeTypes.FLUID_STACK, Component.translatable(FmTexts.INFO_CARAMEL));
        }
    }

    /**
     * What the server's recipes say about cooking, on the client that is joining. Without a level (JEI started in the
     * main menu) there is no server yet and nothing of ours is hidden by mode.
     */
    private static CookingView view() {
        var level = Minecraft.getInstance().level;
        return level == null ? new CookingView(true, true, true) : CookingView.of(level.getRecipeManager());
    }

    /**
     * Cooking mode (DESIGN.md 17), read from the recipes the server sent, not from this client's config: in mode CREATE
     * the seven campfire pots disappear from the list (Cobblemon's pot category is empty then, and JEI does not show an
     * empty category); in mode POT the caramel, its bucket and the unfinished XL candy, which nothing makes there.
     * JEI builds a new runtime on every join, so a server of the other mode gets the right list.
     */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        var recipes = level.getRecipeManager();
        CookingView view = CookingView.of(recipes);
        var ingredients = runtime.getIngredientManager();
        // Items kept only for old worlds (none since 0.6.0: the Stamp Press brought the stamped copper blank back)
        List<ItemStack> legacy = new ArrayList<>();
        FmItems.legacy().forEach(entry -> legacy.add(entry.asStack()));
        if (!legacy.isEmpty()) {
            ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, legacy);
        }
        if (!view.showPots()) {
            List<ItemStack> pots = new ArrayList<>();
            for (String id : CobblemonPots.POT_ITEMS) {
                BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).ifPresent(item -> pots.add(new ItemStack(item)));
            }
            ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, pots);
        }
        if (view.createLoaded() && !view.brewingLoaded()) {
            hideCobblemonBrewing(runtime);
        }
        if (!view.showCreateCooking()) {
            List<ItemStack> items = new ArrayList<>();
            items.add(FmItems.UNFINISHED_EXP_CANDY.asStack());
            items.add(FmBlocks.APOTHECARY_VAT.asStack()); // 0.7.0: the vat has recipes only in mode CREATE
            FmFluids.APRICORN_CARAMEL.getBucket().ifPresent(b -> items.add(new ItemStack(b)));
            ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, items);
            ingredients.removeIngredientsAtRuntime(NeoForgeTypes.FLUID_STACK, List.of(caramel()));
        }
        // 1.3.0: only the raid line makes and uses it
        if (recipes.getRecipes().stream().noneMatch(r -> r.id().getPath().startsWith("raid_dens/") && r.id().getNamespace().equals("factoriomon"))) {
            ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, List.of(FmItems.CHARGED_RAIDITE.asStack()));
        }
        // 0.5.0: the power core, the weather rock blanks, the mega core and the transitional items exist only for held item mode CREATE
        if (!HeldItemRecipes.createModeLoaded(recipes)) {
            List<ItemStack> items = new ArrayList<>();
            FmItems.heldItemMode().forEach(entry -> items.add(entry.asStack()));
            ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, items);
        }
    }

    /**
     * 0.7.1, belt and braces: in mode CREATE the server has already removed Cobblemon's brewing stand recipes, so the
     * vanilla brewing category holds none of them. Should one arrive anyway (a datapack, another mod's sync), it is hidden
     * here; vanilla potion recipes are of other classes and are never touched.
     */
    private static void hideCobblemonBrewing(IJeiRuntime runtime) {
        var manager = runtime.getRecipeManager();
        List<IJeiBrewingRecipe> own = manager.createRecipeLookup(RecipeTypes.BREWING).includeHidden().get()
                .filter(r -> r.getClass().getName().startsWith("com.cobblemon.")).toList();
        if (!own.isEmpty()) {
            manager.hideRecipes(RecipeTypes.BREWING, own);
        }
    }

    /**
     * 1.0.2: Create's own fan tabs list only smoking and blasting recipes, so wet lids (fired by campfire recipes, FanFiring)
     * showed only the campfire tab. Each campfire recipe of a wet lid or the weather rock blank is shown in "Fan Smoking" and
     * "Fan Blasting" as a copy of the recipe type that tab expects; the copies live only in JEI. Skipped when Create's tab is absent.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addFanTabs(IRecipeRegistration registration, net.minecraft.world.level.Level level) {
        var smoking = registration.getJeiHelpers().getRecipeType(ResourceLocation.fromNamespaceAndPath("create", "fan_smoking"),
                (Class) RecipeHolder.class);
        var blasting = registration.getJeiHelpers().getRecipeType(ResourceLocation.fromNamespaceAndPath("create", "fan_blasting"),
                (Class) RecipeHolder.class);
        List<RecipeHolder<?>> smokingList = new ArrayList<>();
        List<RecipeHolder<?>> blastingList = new ArrayList<>();
        for (var holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CAMPFIRE_COOKING)) {
            var recipe = holder.value();
            if (recipe.getIngredients().isEmpty() || java.util.Arrays.stream(recipe.getIngredients().get(0).getItems())
                    .noneMatch(FanFiring::firedByCampfireRecipes)) {
                continue;
            }
            var result = recipe.getResultItem(level.registryAccess());
            var id = holder.id().withPrefix("fan/");
            smokingList.add(new RecipeHolder<>(id.withSuffix("_smoking"), new SmokingRecipe(recipe.getGroup(), recipe.category(),
                    recipe.getIngredients().get(0), result, recipe.getExperience(), recipe.getCookingTime())));
            blastingList.add(new RecipeHolder<>(id.withSuffix("_blasting"), new BlastingRecipe(recipe.getGroup(), recipe.category(),
                    recipe.getIngredients().get(0), result, recipe.getExperience(), recipe.getCookingTime())));
        }
        smoking.ifPresent(type -> registration.addRecipes((mezz.jei.api.recipe.RecipeType) type, smokingList));
        blasting.ifPresent(type -> registration.addRecipes((mezz.jei.api.recipe.RecipeType) type, blastingList));
    }

    private static FluidStack caramel() {
        return new FluidStack((net.minecraft.world.level.material.Fluid) FmFluids.APRICORN_CARAMEL.getSource(), 1000);
    }

    private static void info(IRecipeRegistration registration, ItemStack stack, String key) {
        registration.addIngredientInfo(stack, VanillaTypes.ITEM_STACK, Component.translatable(key));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(FmBlocks.BALL_CALIBRATOR.asStack(), CalibratingCategory.TYPE);
        registration.addRecipeCatalyst(FmBlocks.STAMP_PRESS.asStack(), StampingCategory.TYPE);
        if (view().showCreateCooking()) {
            registration.addRecipeCatalyst(FmBlocks.APOTHECARY_VAT.asStack(), ApothecaryBrewingCategory.TYPE);
        }
        // 0.3.0: wet lids are fired by campfire recipes, and Create's fans fire them too (FanFiringMixin).
        registration.addRecipeCatalyst(AllBlocks.ENCASED_FAN.asStack(), RecipeTypes.CAMPFIRE_COOKING);
    }
}
