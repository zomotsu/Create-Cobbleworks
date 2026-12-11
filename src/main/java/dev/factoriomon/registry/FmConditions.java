package dev.factoriomon.registry;

import com.mojang.serialization.MapCodec;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.config.ConfigCondition;
import dev.factoriomon.config.CookingModeCondition;
import dev.factoriomon.config.HeldItemModeCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class FmConditions {
    private static final DeferredRegister<MapCodec<? extends ICondition>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, FactorioMon.ID);

    public static final DeferredHolder<MapCodec<? extends ICondition>, MapCodec<ConfigCondition>> CONFIG =
            REGISTER.register("config", () -> ConfigCondition.CODEC);
    public static final DeferredHolder<MapCodec<? extends ICondition>, MapCodec<CookingModeCondition>> COOKING_MODE =
            REGISTER.register("cooking_mode", () -> CookingModeCondition.CODEC);
    public static final DeferredHolder<MapCodec<? extends ICondition>, MapCodec<HeldItemModeCondition>> HELD_ITEM_MODE =
            REGISTER.register("held_item_mode", () -> HeldItemModeCondition.CODEC);

    private FmConditions() {
    }

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
    }
}
