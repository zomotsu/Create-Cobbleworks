package dev.factoriomon.config;

import dev.factoriomon.FactorioMon;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.TranslatableEnum;

import java.util.Locale;

/**
 * What powers the Apothecary Vat (0.7.0, DESIGN.md 22.3): {@code apothecaryVat.powerSource} of the server config.
 * <ul>
 * <li>{@link #AUTO}: {@link #ENERGY} when Create: New Age is installed, else {@link #HEAT}.</li>
 * <li>{@link #ENERGY}: Forge Energy (New Age wires), tiers I..VI by the flow.</li>
 * <li>{@link #HEAT}: a Blaze Burner below: lit is tier II, superheated tier IV. No energy is taken.</li>
 * <li>{@link #EITHER}: the higher of the two; the burner's tier costs no energy.</li>
 * </ul>
 */
public enum VatPowerSource implements TranslatableEnum {
    AUTO,
    ENERGY,
    HEAT,
    EITHER;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return FactorioMon.ID + ".configuration.apothecaryVat.powerSource." + id();
    }

    /** {@link #AUTO} resolved. */
    public VatPowerSource resolve(boolean newAgeLoaded) {
        return this == AUTO ? (newAgeLoaded ? ENERGY : HEAT) : this;
    }

    /** 1.0.1: texts about the vat's power: Create: New Age is loaded and {@code recipes.useNewAge} is on (then no word of the Blaze Burner). */
    public static boolean newAgeActive() {
        return ModList.get().isLoaded("create_new_age") && FmConfig.on(FmConfig.COMMON.useNewAge);
    }

    public boolean usesEnergy() {
        return this == ENERGY || this == EITHER;
    }

    public boolean usesHeat() {
        return this == HEAT || this == EITHER;
    }

    @Override
    public Component getTranslatedName() {
        return Component.translatable(translationKey());
    }
}
