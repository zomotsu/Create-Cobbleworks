package dev.factoriomon.test;

import com.mojang.serialization.MapCodec;
import dev.factoriomon.config.FmConfig;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * Recipe condition {@code factoriomon_test:load_probe}, always true. Remembers which FactorioMon configs were loaded
 * the first time the recipes were loaded: the test recipe {@code config_on} carries it next to
 * {@code factoriomon:config}. Read by {@code FmGameTests.configLoadOrder} to confirm that recipe flags must live in
 * the common config (DESIGN.md 6 and 11.4). Before stage 4 this lived in the mod itself.
 */
public final class ConfigLoadProbe implements ICondition {
    static final ConfigLoadProbe INSTANCE = new ConfigLoadProbe();
    static final MapCodec<ConfigLoadProbe> CODEC = MapCodec.unit(INSTANCE);

    private static volatile boolean checked;
    private static volatile boolean commonLoaded;
    private static volatile boolean serverLoaded;

    private ConfigLoadProbe() {
    }

    @Override
    public boolean test(IContext context) {
        if (!checked) {
            synchronized (ConfigLoadProbe.class) {
                if (!checked) {
                    commonLoaded = FmConfig.COMMON_SPEC.isLoaded();
                    serverLoaded = FmConfig.SERVER_SPEC.isLoaded();
                    checked = true;
                }
            }
        }
        return true;
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }

    public static boolean checked() {
        return checked;
    }

    public static boolean commonLoadedAtFirstCheck() {
        return commonLoaded;
    }

    public static boolean serverLoadedAtFirstCheck() {
        return serverLoaded;
    }
}
