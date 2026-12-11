package dev.factoriomon.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.conditions.ICondition;

import java.util.Arrays;

/**
 * Recipe condition {@code {"type": "factoriomon:held_item_mode", "mode": "create"}}: true when
 * {@code recipes.heldItemMode} of {@code factoriomon-common.toml} is that mode (DESIGN.md 18). Read at the same
 * datapack load as {@code HeldItemRecipes}, so our held item lines and the crafting table recipes they replace never
 * load together.
 */
public record HeldItemModeCondition(HeldItemMode mode) implements ICondition {
    private static final Codec<HeldItemMode> MODE = Codec.STRING.comapFlatMap(
            id -> Arrays.stream(HeldItemMode.values()).filter(m -> m.id().equals(id)).findFirst()
                    .map(DataResult::success)
                    .orElseGet(() -> DataResult.error(() -> "Unknown factoriomon held item mode '" + id + "', known: vanilla, create")),
            HeldItemMode::id);

    public static final MapCodec<HeldItemModeCondition> CODEC = MODE.fieldOf("mode")
            .xmap(HeldItemModeCondition::new, HeldItemModeCondition::mode);

    @Override
    public boolean test(IContext context) {
        return FmConfig.heldItemMode() == mode;
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }

    @Override
    public String toString() {
        return "factoriomon:held_item_mode(\"" + mode.id() + "\")";
    }
}
