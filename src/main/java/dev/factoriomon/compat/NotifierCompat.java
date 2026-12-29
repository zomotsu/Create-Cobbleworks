package dev.factoriomon.compat;

import dev.factoriomon.radar.RadarRules;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.Set;

/** Optional client settings of the radar. Without Notifier, or with one before 1.10.0, the defaults of the radar apply. */
public final class NotifierCompat {
    private static final Class<?> API = find();

    private static Class<?> find() {
        try {
            // Not initialized here: its client config is read only when a map opens.
            return Class.forName("io.github.zomotsu.ultimatenotifier.RadarMapSettings", false, NotifierCompat.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError absent) {
            return null;
        }
    }

    /** Whether the player can choose who is on the map. */
    public static boolean configurable() {
        return API != null;
    }

    public record Filter(int mask, Set<ResourceLocation> species) {
        static final Filter DEFAULT = new Filter(RadarRules.DEFAULT_MASK, Set.of());
    }

    public static Filter filter() {
        if (API == null) return Filter.DEFAULT;
        try {
            int mask = (Integer) API.getMethod("mask").invoke(null);
            Set<ResourceLocation> ids = new HashSet<>();
            for (Object id : (Set<?>) API.getMethod("species").invoke(null)) {
                if (id instanceof ResourceLocation key && ids.size() < 512) ids.add(key);
            }
            return new Filter(mask, Set.copyOf(ids));
        } catch (ReflectiveOperationException | LinkageError | ClassCastException unavailable) {
            return Filter.DEFAULT;
        }
    }

    public static int outlineColor(ResourceLocation species, Set<String> labels) {
        if (API != null) {
            try {
                return (Integer) API.getMethod("outlineColor", ResourceLocation.class, Set.class).invoke(null, species, labels);
            } catch (ReflectiveOperationException | LinkageError | ClassCastException unavailable) {
                // Fall through to the radar's own colours.
            }
        }
        return RadarRules.color(species.getPath(), labels);
    }

    private NotifierCompat() {
    }
}
