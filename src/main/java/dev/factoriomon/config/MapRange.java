package dev.factoriomon.config;

import dev.factoriomon.FactorioMon;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.TranslatableEnum;

import java.util.Locale;

/** How much of the render distance the map of the Pokémon Radar shows. */
public enum MapRange implements TranslatableEnum {
    QUARTER(25), HALF(50), MOST(75), FULL(100);

    private final int percent;

    MapRange(int percent) { this.percent = percent; }

    public int chunks(int renderDistance) {
        return Math.clamp((renderDistance * percent + 99) / 100, 2, 32);
    }

    @Override
    public Component getTranslatedName() {
        return Component.translatable(FactorioMon.ID + ".configuration.radarMapRange." + name().toLowerCase(Locale.ROOT));
    }
}
