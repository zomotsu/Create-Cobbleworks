package dev.factoriomon.registry;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.ingredient.EmptyZygardeCubeIngredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Custom recipe ingredients. They are part of the recipe format, so every player needs the same mod version. */
public final class FmIngredients {
    private static final DeferredRegister<IngredientType<?>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, FactorioMon.ID);

    public static final DeferredHolder<IngredientType<?>, IngredientType<EmptyZygardeCubeIngredient>> EMPTY_ZYGARDE_CUBE =
            REGISTER.register("empty_zygarde_cube", () -> new IngredientType<>(EmptyZygardeCubeIngredient.CODEC));

    private FmIngredients() {
    }

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
    }
}
