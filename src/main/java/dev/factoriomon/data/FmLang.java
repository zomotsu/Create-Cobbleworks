package dev.factoriomon.data;

import dev.factoriomon.FactorioMon;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Russian names collected during registration, written to ru_ru.json by the data run.
 * English names go to Registrate (builders' {@code lang(...)} and {@link #both}), which writes en_us.json.
 */
public final class FmLang {
    private static final Map<String, String> RU = new LinkedHashMap<>();

    private FmLang() {
    }

    public static void ru(String key, String value) {
        String old = RU.put(key, value);
        if (old != null && !old.equals(value)) {
            throw new IllegalStateException("Two Russian names for " + key + ": " + old + " / " + value);
        }
    }

    /** A key that is not a registry object name: tooltips, the creative tab, config options. */
    public static void both(String key, String en, String ru) {
        FactorioMon.REGISTRATE.addRawLang(key, en);
        ru(key, ru);
    }

    public static Map<String, String> russian() {
        return Collections.unmodifiableMap(RU);
    }
}
