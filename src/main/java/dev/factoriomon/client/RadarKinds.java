package dev.factoriomon.client;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import dev.factoriomon.radar.RadarRules;
import dev.factoriomon.radar.RadarSearch;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The rare kinds the player asks about in "Who can appear here?". The map itself still shows all of them. What is
 * switched off is kept in config/factoriomon-radar-skipped.json.
 */
final class RadarKinds {
    /** In the order of the bits in {@link RadarRules}. */
    static final List<String> NAMES = List.of("legendary", "mythical", "ultra", "paradox");
    private static int skipped = -1;

    private static Path file() { return FMLPaths.CONFIGDIR.get().resolve("factoriomon-radar-skipped.json"); }

    static int mask() { return RadarRules.RARE & ~skipped(); }

    static void toggle(int bit) {
        skipped = skipped() ^ bit;
        List<String> names = new ArrayList<>();
        for (int i = 0; i < NAMES.size(); i++) if ((skipped & 1 << i) != 0) names.add(NAMES.get(i));
        try {
            Files.writeString(file(), new Gson().toJson(names));
        } catch (IOException e) {
            LogUtils.getLogger().warn("The switches of the radar are not saved", e);
        }
    }

    private static int skipped() {
        if (skipped >= 0) return skipped;
        skipped = 0;
        if (Files.exists(file())) {
            try {
                for (String name : RadarSearch.read(Files.readString(file()))) {
                    int i = NAMES.indexOf(name);
                    if (i >= 0) skipped |= 1 << i;
                }
            } catch (IOException | JsonParseException e) {
                LogUtils.getLogger().warn("{} cannot be read, the radar asks about every kind", file(), e);
            }
        }
        return skipped;
    }

    private RadarKinds() {
    }
}
