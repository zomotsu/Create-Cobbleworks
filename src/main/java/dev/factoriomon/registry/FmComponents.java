package dev.factoriomon.registry;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.Coating;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FmComponents {
    private static final DeferredRegister.DataComponents REGISTER =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, FactorioMon.ID);

    /** Saved with the item and sent to clients: the wet lid colour must render and match recipes there. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Coating>> COATING =
            REGISTER.registerComponentType("coating", b -> b.persistent(Coating.CODEC).networkSynchronized(Coating.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RADAR_FE =
            REGISTER.registerComponentType("radar_fe", b -> b.persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

    private FmComponents() {
    }

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
    }
}
