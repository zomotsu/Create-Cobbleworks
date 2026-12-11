package dev.factoriomon.test;

import com.mojang.serialization.MapCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The development-only test mod {@code factoriomon_test}: game tests, their recipes and the config probe. Lives in
 * {@code src/gametest}, which never goes into the FactorioMon jar ({@code verifyReleaseJar} in build.gradle checks it).
 */
@Mod(FmTestMod.ID)
public final class FmTestMod {
    public static final String ID = "factoriomon_test";

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, ID);

    static {
        CONDITIONS.register("load_probe", () -> ConfigLoadProbe.CODEC);
    }

    public FmTestMod(IEventBus modBus) {
        CONDITIONS.register(modBus);
    }
}
