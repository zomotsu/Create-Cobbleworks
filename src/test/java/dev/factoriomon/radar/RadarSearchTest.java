package dev.factoriomon.radar;

import com.google.gson.JsonParseException;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class RadarSearchTest {
    @Test
    void namesAreFoundInBothLanguages() {
        assertEquals(0, RadarSearch.rank("пикачу", "Пикачу", "Pikachu"));
        assertEquals(1, RadarSearch.rank("PIKA", "Пикачу", "Pikachu"));
        assertEquals(2, RadarSearch.rank("chu", "Пикачу", "Pikachu"));
        assertEquals(0, RadarSearch.rank("ho oh", "Ho-Oh"));
        assertEquals(0, RadarSearch.rank("mr mime", "Mr. Mime"));
        assertEquals(1, RadarSearch.rank("Елек", "Ёлектрик"));
        assertEquals(-1, RadarSearch.rank("mew", "Pikachu"));
        assertEquals(-1, RadarSearch.rank(" -", "Ho-Oh"));
    }

    @Test
    void savedListIsRead() {
        assertEquals(List.of("cobblemon:eevee"), RadarSearch.read("[\"cobblemon:eevee\", null]"));
        assertEquals(List.of(), RadarSearch.read(""));
        assertThrows(JsonParseException.class, () -> RadarSearch.read("{broken"));
    }

    /** The own list works while the list of Notifier is switched off, and does not switch that one on. */
    @Test
    void ownListJoinsTheFilter() {
        assertEquals(31, RadarSearch.mask(31, Set.of()));
        assertEquals(63, RadarSearch.mask(31, Set.of("a")));
        assertEquals(Set.of("a"), RadarSearch.species(31, Set.of("n"), Set.of("a")));
        assertEquals(Set.of("a", "n"), RadarSearch.species(63, Set.of("n"), Set.of("a")));
        var many = IntStream.range(0, RadarSearch.LIMIT).boxed().collect(Collectors.toCollection(HashSet::new));
        var all = RadarSearch.species(32, many, Set.of(-1));
        assertEquals(RadarSearch.LIMIT, all.size());
        assertTrue(all.contains(-1), "the own list is never cut");
    }
}
