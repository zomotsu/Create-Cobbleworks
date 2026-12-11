package dev.factoriomon.config;

import dev.factoriomon.FactorioMon;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.TranslatableEnum;

import java.util.Locale;

/**
 * Who makes Cobblemon's and Mega Showdown's held items (DESIGN.md 18): {@code recipes.heldItemMode} of
 * {@code factoriomon-common.toml}. The two modes never work together.
 * <ul>
 * <li>{@link #VANILLA}: the crafting table and the other mods' own recipes as they are; FactorioMon adds no held item
 * recipe and removes nothing. The default for a public release.</li>
 * <li>{@link #CREATE}: the crafting, smithing and brewing stand recipes of the 97 items of the tag
 * {@code factoriomon:create_mode/held_items} are removed when datapacks load ({@code HeldItemRecipes}), and Create's
 * lines take their place (recipe condition {@code factoriomon:held_item_mode}).</li>
 * </ul>
 */
public enum HeldItemMode implements TranslatableEnum {
    VANILLA,
    CREATE;

    /** The value in JSON ({@code "mode": "create"}). */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return FactorioMon.ID + ".configuration.recipes.heldItemMode." + id();
    }

    @Override
    public Component getTranslatedName() {
        return Component.translatable(translationKey());
    }
}
