package dev.factoriomon.registry;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.calibrator.CalibratingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FmRecipes {
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, FactorioMon.ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, FactorioMon.ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<CalibratingRecipe>> CALIBRATING =
            TYPES.register("calibrating", () -> RecipeType.simple(FactorioMon.id("calibrating")));
    public static final DeferredHolder<RecipeSerializer<?>, CalibratingRecipe.Serializer> CALIBRATING_SERIALIZER =
            SERIALIZERS.register("calibrating", CalibratingRecipe.Serializer::new);

    /** 0.6.0: the Stamp Press. */
    public static final DeferredHolder<RecipeType<?>, RecipeType<dev.factoriomon.content.stamp.StampingRecipe>> STAMPING =
            TYPES.register("stamping", () -> RecipeType.simple(FactorioMon.id("stamping")));
    public static final DeferredHolder<RecipeSerializer<?>, com.simibubi.create.content.processing.recipe.StandardProcessingRecipe.Serializer<dev.factoriomon.content.stamp.StampingRecipe>> STAMPING_SERIALIZER =
            SERIALIZERS.register("stamping", () -> new com.simibubi.create.content.processing.recipe.StandardProcessingRecipe.Serializer<>(dev.factoriomon.content.stamp.StampingRecipe::new));

    /** 0.7.0: the Apothecary Vat. */
    public static final DeferredHolder<RecipeType<?>, RecipeType<dev.factoriomon.content.vat.ApothecaryBrewingRecipe>> APOTHECARY_BREWING =
            TYPES.register("apothecary_brewing", () -> RecipeType.simple(FactorioMon.id("apothecary_brewing")));
    public static final DeferredHolder<RecipeSerializer<?>, dev.factoriomon.content.vat.ApothecaryBrewingRecipe.Serializer> APOTHECARY_BREWING_SERIALIZER =
            SERIALIZERS.register("apothecary_brewing", dev.factoriomon.content.vat.ApothecaryBrewingRecipe.Serializer::new);

    private FmRecipes() {
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        SERIALIZERS.register(modBus);
    }
}
