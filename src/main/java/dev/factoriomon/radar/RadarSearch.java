package dev.factoriomon.radar;

import com.google.gson.Gson;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/** The player's own Pokémon on the map: how a typed name finds a species, and how the list joins the filter. */
public final class RadarSearch {
    /** As many species as the server reads from one packet. */
    public static final int LIMIT = 512;

    /** Letters and digits only, so "mr mime" finds Mr. Mime and "ho oh" finds Ho-Oh. */
    public static String plain(String name) {
        var out = new StringBuilder();
        name.toLowerCase(Locale.ROOT).replace('ё', 'е').codePoints().filter(Character::isLetterOrDigit).forEach(out::appendCodePoint);
        return out.toString();
    }

    /** 0 the whole name, 1 its beginning, 2 a part of it, -1 no match. The best of all names counts. */
    public static int rank(String query, String... names) {
        String q = plain(query);
        int best = -1;
        if (q.isEmpty()) return best;
        for (String name : names) {
            String n = plain(name);
            int rank = n.equals(q) ? 0 : n.startsWith(q) ? 1 : n.contains(q) ? 2 : -1;
            if (rank >= 0 && (best < 0 || rank < best)) best = rank;
        }
        return best;
    }

    /** Mask with the player's list switched on when there is one. */
    public static int mask(int mask, Set<?> own) {
        return own.isEmpty() ? mask : mask | 32;
    }

    /** The own list comes first. The list of Notifier joins only while it is switched on there. */
    public static <T> Set<T> species(int mask, Set<T> notifier, Set<T> own) {
        Set<T> all = new LinkedHashSet<>(own);
        if ((mask & 32) != 0) all.addAll(notifier);
        if (all.size() <= LIMIT) return all;
        return new HashSet<>(all.stream().limit(LIMIT).toList());
    }

    /** The names in the saved file. Broken JSON throws, empty places are left out. */
    public static List<String> read(String json) {
        String[] names = new Gson().fromJson(json, String[].class);
        return names == null ? List.of() : Arrays.stream(names).filter(Objects::nonNull).toList();
    }

    private RadarSearch() {
    }
}
