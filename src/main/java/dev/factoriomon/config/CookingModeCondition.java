package dev.factoriomon.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.conditions.ICondition;

import java.util.Arrays;

/**
 * Recipe condition {@code {"type": "factoriomon:cooking_mode", "mode": "create"}}: true when
 * {@code recipes.cookingMode} of {@code factoriomon-common.toml} is that mode (DESIGN.md 17). Read at the same
 * datapack load as {@code CobblemonPots}, so a recipe of one mode and the campfire pot never load together.
 */
public record CookingModeCondition(CookingMode mode) implements ICondition {
    private static final Codec<CookingMode> MODE = Codec.STRING.comapFlatMap(
            id -> Arrays.stream(CookingMode.values()).filter(m -> m.id().equals(id)).findFirst()
                    .map(DataResult::success)
                    .orElseGet(() -> DataResult.error(() -> "Unknown factoriomon cooking mode '" + id + "', known: pot, create")),
            CookingMode::id);

    public static final MapCodec<CookingModeCondition> CODEC = MODE.fieldOf("mode")
            .xmap(CookingModeCondition::new, CookingModeCondition::mode);

    @Override
    public boolean test(IContext context) {
        return FmConfig.cookingMode() == mode;
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }

    @Override
    public String toString() {
        return "factoriomon:cooking_mode(\"" + mode.id() + "\")";
    }
}
