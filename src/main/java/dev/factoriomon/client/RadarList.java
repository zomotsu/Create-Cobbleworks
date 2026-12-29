package dev.factoriomon.client;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import dev.factoriomon.radar.RadarSearch;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The Pokémon the player added on the map. Kept on the client, in config/factoriomon-radar.json. */
final class RadarList {
    static final int LIMIT = 256;
    private static LinkedHashSet<ResourceLocation> ids;

    private static Path file() { return FMLPaths.CONFIGDIR.get().resolve("factoriomon-radar.json"); }

    static Set<ResourceLocation> all() {
        if (ids == null) ids = read(file());
        return ids;
    }

    /** Adds the species, or takes it off the list. False when the list is full. */
    static boolean toggle(ResourceLocation id) {
        if (!all().remove(id)) {
            if (ids.size() >= LIMIT) return false;
            ids.add(id);
        }
        try {
            write(file(), ids);
        } catch (IOException e) {
            LogUtils.getLogger().warn("The Pokémon of the radar are not saved", e);
        }
        return true;
    }

    private static LinkedHashSet<ResourceLocation> read(Path file) {
        var out = new LinkedHashSet<ResourceLocation>();
        if (!Files.exists(file)) return out;
        try {
            for (String name : RadarSearch.read(Files.readString(file))) {
                var id = ResourceLocation.tryParse(name);
                if (id != null && out.size() < LIMIT) out.add(id);
            }
        } catch (IOException | JsonParseException e) {
            LogUtils.getLogger().warn("{} cannot be read, the radar starts with an empty list", file, e);
        }
        return out;
    }

    private static void write(Path file, Collection<ResourceLocation> ids) throws IOException {
        List<String> names = new ArrayList<>();
        for (var id : ids) names.add(id.toString());
        Files.writeString(file, new Gson().toJson(names));
    }

    private RadarList() {
    }
}
