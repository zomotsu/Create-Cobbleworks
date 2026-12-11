package dev.factoriomon.config;

import dev.factoriomon.FactorioMon;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.TranslatableEnum;

import java.util.Locale;

/**
 * Who cooks Cobblemon's sweets and medicines (DESIGN.md 17): {@code recipes.cookingMode} of
 * {@code factoriomon-common.toml}. The two modes never work together.
 * <ul>
 * <li>{@link #POT}: Cobblemon's campfire pot as it is; FactorioMon adds no cooking recipe and touches no Cobblemon
 * data. The default for a public release.</li>
 * <li>{@link #CREATE}: the campfire pot is switched off (its 117 cooking recipes and its 7 crafting recipes are
 * removed when datapacks load, {@code CobblemonPots}) and 30 rebalanced recipes of Create's Mixer, Compactor and
 * sequenced assembly take its place (recipe condition {@code factoriomon:cooking_mode}).</li>
 * </ul>
 */
public enum CookingMode implements TranslatableEnum {
    POT,
    CREATE;

    /** The value in JSON ({@code "mode": "create"}). */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return FactorioMon.ID + ".configuration.recipes.cookingMode." + id();
    }

    @Override
    public Component getTranslatedName() {
        return Component.translatable(translationKey());
    }
}
