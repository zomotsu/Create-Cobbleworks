package dev.factoriomon.config;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.slf4j.Logger;

/**
 * Recipe condition {@code {"type": "factoriomon:config", "flag": "useNewAge"}}: true when the named flag of
 * {@code factoriomon-common.toml} is on. Combine with {@code neoforge:not} for the fallback half of a recipe pair.
 * An unknown flag is a load error of that recipe.
 */
public record ConfigCondition(String flag) implements ICondition {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final MapCodec<ConfigCondition> CODEC = com.mojang.serialization.Codec.STRING
            .validate(name -> FmConfig.COMMON.flags().containsKey(name)
                    ? DataResult.success(name)
                    : DataResult.error(() -> "Unknown factoriomon config flag '" + name + "', known: " + FmConfig.COMMON.flags().keySet()))
            .fieldOf("flag")
            .xmap(ConfigCondition::new, ConfigCondition::flag);

    @Override
    public boolean test(IContext context) {
        ModConfigSpec.BooleanValue value = FmConfig.COMMON.flags().get(flag);
        if (!FmConfig.COMMON_SPEC.isLoaded()) {
            LOGGER.warn("factoriomon-common.toml is not loaded yet; recipe condition '{}' uses its default {}", flag, value.getDefault());
            return value.getDefault();
        }
        return value.get();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }

    @Override
    public String toString() {
        return "factoriomon:config(\"" + flag + "\")";
    }
}
