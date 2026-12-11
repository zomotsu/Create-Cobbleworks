package dev.factoriomon.compat.jei;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 0.7.1: the tier and the time of the vat's JEI page share one line. Checked on the generated lang files with the widths of
 * Minecraft's default font (digits and most letters 5 px + 1 of spacing, I 3+1, space 3+1, dot 1+1, brackets 3+1, × 5+1), at the
 * largest tier (III) and the longest brew (600 ticks, 30.0 s): the two captions never touch, in either language.
 */
class ApothecaryBrewingCaptionTest {
    private static final Path LANG = Path.of("src/generated/resources/assets/factoriomon/lang");

    private static JsonObject lang(String file) throws IOException {
        return JsonParser.parseString(Files.readString(LANG.resolve(file), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /** Widths of the default font, one pixel of spacing included. */
    static int width(String text) {
        int w = 0;
        for (char c : text.toCharArray()) {
            w += switch (c) {
                case ' ', 'I', '(', ')', 'l', 'i', '!', '|', ',', ':' -> 4;
                case '.', '\'' -> 2;
                default -> 6;
            };
        }
        return w;
    }

    @Test
    void tierAndTimeNeverRunIntoEachOther() throws IOException {
        for (String file : new String[]{"en_us.json", "ru_ru.json"}) {
            JsonObject lang = lang(file);
            String tier = lang.get("factoriomon.jei.apothecary_brewing.tier").getAsString();
            String time = lang.get("factoriomon.jei.apothecary_brewing.time").getAsString();
            assertTrue(tier.contains("%s") && time.contains("%s"), file);
            assertFalse(time.contains("tier I") || time.contains("ступени I"), file + ": the time repeats the tier: " + time);
            assertFalse(tier.contains("+"), file + ": no plus sign after the tier: " + tier);
            String left = String.format(Locale.ROOT, tier.replace("%s", "%1$s"), "III");
            String right = String.format(Locale.ROOT, time.replace("%s", "%1$s"), "30.0");
            int total = width(left) + ApothecaryBrewingCategory.CAPTION_GAP + width(right) + 2;
            assertTrue(total <= ApothecaryBrewingCategory.WIDTH, file + ": '" + left + "' + '" + right + "' needs " + total
                    + " px of " + ApothecaryBrewingCategory.WIDTH);
        }
    }

    @Test
    void theCaptionsReadAsTheUserAsked() throws IOException {
        assertEquals("Мин. ступень %s", lang("ru_ru.json").get("factoriomon.jei.apothecary_brewing.tier").getAsString());
        assertEquals("%s с (×1)", lang("ru_ru.json").get("factoriomon.jei.apothecary_brewing.time").getAsString());
        assertEquals("Min. tier %s", lang("en_us.json").get("factoriomon.jei.apothecary_brewing.tier").getAsString());
        assertEquals("%s s (×1)", lang("en_us.json").get("factoriomon.jei.apothecary_brewing.time").getAsString());
    }
}
