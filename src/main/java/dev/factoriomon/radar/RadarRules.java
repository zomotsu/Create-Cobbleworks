package dev.factoriomon.radar;

import java.util.Set;

/** Bits of a mask: 1 legendary, 2 mythical, 4 Ultra Beast, 8 Paradox, 16 shiny, 32 the player's own list. */
public final class RadarRules {
    /** Who is on the map without Notifier: every rare kind and shiny Pokémon. */
    public static final int DEFAULT_MASK = 31;
    /** The kinds "Who can appear here?" knows. */
    public static final int RARE = 15;

    // Match Notifier's legendary exceptions even when the data pack only labels these species paradox.
    private static final Set<String> LEGENDARY_PARADOX = Set.of("koraidon", "miraidon", "walkingwake", "gougingfire",
            "ragingbolt", "ironleaves", "ironboulder", "ironcrown");

    static boolean matches(int mask, String species, Set<String> labels, boolean shiny, boolean listed) {
        return matches(mask, rarity(species, labels, shiny), listed);
    }

    static boolean matches(int mask, int rarity, boolean listed) {
        return (mask & rarity) != 0 || (mask & 32) != 0 && listed;
    }

    static int rarity(String species, Set<String> labels, boolean shiny) {
        int flags = shiny ? 16 : 0;
        if (labels.contains("legendary") || LEGENDARY_PARADOX.contains(species)) flags |= 1;
        if (labels.contains("mythical")) flags |= 2;
        if (labels.contains("ultra_beast")) flags |= 4;
        if (labels.contains("paradox")) flags |= 8;
        return flags;
    }

    /** Outline without Notifier; the same colours as its defaults. */
    public static int color(String species, Set<String> labels) {
        int kind = rarity(species, labels, false);
        if ((kind & 2) != 0) return 0xff55ff;
        if ((kind & 1) != 0) return 0xffaa00;
        if ((kind & 4) != 0) return 0x55ffff;
        return (kind & 8) != 0 ? 0x55ff55 : 0xffff55;
    }

    static boolean inRange(int chunks, int requested, int serverLimit, boolean tracked, boolean loaded) {
        return loaded && tracked && chunks <= Math.min(Math.max(2, requested), serverLimit);
    }

    private RadarRules() {
    }
}
