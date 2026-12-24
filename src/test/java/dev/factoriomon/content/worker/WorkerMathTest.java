package dev.factoriomon.content.worker;

import dev.factoriomon.content.worker.WorkerMath.Candidate;
import dev.factoriomon.content.worker.WorkerMath.Heat;
import dev.factoriomon.content.worker.WorkerMath.Job;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkerMathTest {
    private static final WorkerMath.Settings S = WorkerMath.Settings.DEFAULTS;

    private static final List<Job> FOUR = Collections.nCopies(4, Job.TURNING);

    private static final Map<Job, Double> TURNS = Map.of(Job.TURNING, 1.0);

    private static int stress(int level, List<String> types, int attack) {
        return new Candidate(new UUID(0, 0), "x", level, "", Map.of(Job.TURNING, WorkerMath.factor(Job.TURNING, types, attack))).power(Job.TURNING, S);
    }

    private static List<Candidate> crew(String... names) {
        List<Candidate> crew = new ArrayList<>();
        for (String name : names) {
            crew.add(new Candidate(new UUID(1, crew.size()), name, 50, "", TURNS)); // 250 SU each
        }
        return crew;
    }

    @Test
    void hungerAndTeamwork() {
        assertEquals(1000, WorkerMath.total(crew("a", "a", "a", "b"), Job.TURNING, true, S));
        assertEquals(500, WorkerMath.total(crew("a", "a", "a", "b"), Job.TURNING, false, S));
        assertEquals(1100, WorkerMath.total(crew("a", "a", "a", "a"), Job.TURNING, true, S));
        assertEquals(550, WorkerMath.total(crew("a", "a", "a", "a"), Job.TURNING, false, S));
        assertEquals(750, WorkerMath.total(crew("a", "a", "a"), Job.TURNING, true, S)); // not a full crew
        assertEquals(0, WorkerMath.total(List.of(), Job.TURNING, true, S));
        WorkerMath.Settings solo = new WorkerMath.Settings(true, 4, 1, 0.5, 1.1, 5, 1.5, 800, 1600, 20, 4000, 20, true, true, 1.75, true);
        assertEquals(250, WorkerMath.total(crew("a"), Job.TURNING, true, solo)); // one Pokémon is not a team
    }

    @Test
    void valuesOfThePlan() {
        assertEquals(122, stress(25, List.of("fighting"), 80));    // Machop
        assertEquals(313, stress(50, List.of("fighting"), 130));  // Machamp
        assertEquals(625, stress(100, List.of("fighting"), 130));
        assertEquals(417, stress(100, List.of("ground"), 55));    // Diglett
    }

    @Test
    void bestTypeCountsAndOthersDoNotWork() {
        assertEquals(500, stress(100, List.of("steel", "ground"), 85)); // Steelix
        assertEquals(1.0, WorkerMath.typeFactor(Job.TURNING, List.of("rock", "ground")));
        assertEquals(0.75, WorkerMath.typeFactor(Job.TURNING, List.of("rock")));
        assertEquals(0, stress(100, List.of("fire", "flying"), 200));
    }

    @Test
    void attackIsClamped() {
        assertEquals(0.75, WorkerMath.statFactor(5));
        assertEquals(0.75, WorkerMath.statFactor(40));
        assertEquals(1.25, WorkerMath.statFactor(130));
        assertEquals(1.25, WorkerMath.statFactor(190));
    }

    @Test
    void dynamosNeverShareAWorker() {
        List<Candidate> all = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            all.add(new Candidate(new UUID(0, i), "p" + i, 50, "", Map.of(Job.TURNING, i < 5 ? 1.0 : 0.5)));
        }
        all.add(new Candidate(new UUID(0, 99), "lazy", 50, "", Map.of()));
        HashSet<UUID> seen = new HashSet<>();
        int[] sizes = new int[4];
        for (int d = 0; d < 4; d++) {
            Collections.rotate(all, 3); // the order in the Pasture must not matter
            for (Candidate c : WorkerMath.assign(FOUR, all, S).get(d)) {
                assertTrue(seen.add(c.id()));
                sizes[d]++;
            }
        }
        assertEquals(List.of(4, 4, 2, 0), List.of(sizes[0], sizes[1], sizes[2], sizes[3]));
        assertTrue(WorkerMath.assign(FOUR, all, S).getFirst().stream().allMatch(c -> c.power(Job.TURNING, S) == 250));
    }

    @Test
    void oneWorkerForTwoJobs() {
        Candidate blaziken = new Candidate(new UUID(0, 1), "blaziken", 50, "", Map.of(Job.TURNING, 1.2, Job.HEATING, 1.1));
        Candidate machop = new Candidate(new UUID(0, 2), "machop", 20, "", TURNS);
        List<List<Candidate>> crews = WorkerMath.assign(List.of(Job.HEATING, Job.TURNING), List.of(machop, blaziken), S);
        assertEquals(List.of(List.of(blaziken), List.of(machop)), crews);
        assertEquals(List.of(), WorkerMath.assign(List.of(Job.TURNING, Job.HEATING), List.of(machop, blaziken), S).get(1));
    }

    @Test
    void heatLevels() {
        assertEquals(List.of(Heat.NONE, Heat.PASSIVE, Heat.PASSIVE, Heat.HEATED, Heat.HEATED, Heat.SUPERHEATED),
                List.of(0, 1, 799, 800, 1599, 1600).stream().map(p -> WorkerMath.heat(p, S)).toList());
        WorkerMath.Settings crossed = new WorkerMath.Settings(true, 4, 4, 0.5, 1.1, 5, 1.5, 1000, 500, 20, 4000, 20, true, true, 1.75, true);
        assertEquals(Heat.PASSIVE, WorkerMath.heat(700, crossed));
        assertEquals(List.of(Heat.NONE, Heat.PASSIVE, Heat.HEATED, Heat.HEATED),
                List.of(0, 799, 800, 1600).stream().map(p -> WorkerMath.heat(p, false, S)).toList()); // no Blaze Burner
        assertEquals(Heat.SUPERHEATED, WorkerMath.heat(1600, true, S));
    }

    @Test
    void energy() {
        assertEquals(44.0, WorkerMath.energyPerTick(880, S));
        assertEquals(0.0, WorkerMath.energyPerTick(0, S));
        assertEquals(1.0, WorkerMath.typeFactor(Job.CHARGING, List.of("steel", "electric")));
        assertEquals(0.0, WorkerMath.typeFactor(Job.CHARGING, List.of("fire", "water")));
    }

    @Test
    void tastes() {
        assertEquals(Set.of("spicy"), WorkerMath.leadingTastes(Map.of("spicy", 10, "dry", 5)));
        assertEquals(Set.of("spicy", "sweet"), WorkerMath.leadingTastes(Map.of("spicy", 30, "sweet", 30, "dry", 10)));
        assertEquals(Set.of(), WorkerMath.leadingTastes(Map.of("spicy", 10, "sweet", 10, "dry", 10)));
        assertEquals(Set.of(), WorkerMath.leadingTastes(Map.of("spicy", 0)));
        assertEquals(Set.of(), WorkerMath.leadingTastes(Map.of()));
        List<Candidate> crew = List.of(new Candidate(new UUID(0, 1), "a", 50, "spicy", TURNS), new Candidate(new UUID(0, 2), "a", 50, "", TURNS));
        assertEquals(0.5, WorkerMath.liking(crew, Set.of("spicy")));
        assertEquals(6000, WorkerMath.berryTicks(0, S));
        assertEquals(7500, WorkerMath.berryTicks(0.5, S));
        assertEquals(9000, WorkerMath.berryTicks(1, S));
    }

    @Test
    void waterAndIce() {
        assertEquals(40, WorkerMath.waterPerTick(800, S));
        assertEquals(0.01, WorkerMath.icePerTick(800, S), 1e-9); // one in five seconds
        assertEquals(1.0, WorkerMath.typeFactor(Job.WATERING, List.of("water", "ice")));
        assertEquals(1.0, WorkerMath.typeFactor(Job.FREEZING, List.of("water", "ice")));
        assertEquals(0, WorkerMath.typeFactor(Job.FREEZING, List.of("water")));
    }

    private static Candidate runner(int id, String name, int level, List<String> types, int attack, int speed) {
        Map<Job, Double> skills = new java.util.EnumMap<>(Job.class);
        skills.put(Job.RUNNING, WorkerMath.factor(Job.RUNNING, types, speed));
        double turning = WorkerMath.factor(Job.TURNING, types, attack);
        if (turning > 0) {
            skills.put(Job.TURNING, turning);
        }
        return new Candidate(new UUID(0, id), name, level, "", skills);
    }

    @Test
    void everyTypeRunsAndSpeedCounts() {
        assertEquals(1.0, WorkerMath.typeFactor(Job.RUNNING, List.of("electric")));
        assertEquals(1.0, WorkerMath.typeFactor(Job.RUNNING, List.of("grass", "poison")));
        assertEquals(0.0, WorkerMath.typeFactor(Job.RUNNING, List.of())); // fainted
        assertEquals(750, runner(1, "jolteon", 100, List.of("electric"), 65, 130).power(Job.RUNNING, S));
        assertEquals(450, runner(2, "snorlax", 100, List.of("normal"), 110, 30).power(Job.RUNNING, S));
    }

    @Test
    void theTreadmillTakesOneAndChoosesLast() {
        Candidate jolteon = runner(1, "jolteon", 50, List.of("electric"), 65, 130);
        Candidate machamp = runner(2, "machamp", 90, List.of("fighting"), 130, 55);
        Candidate rattata = runner(3, "rattata", 10, List.of("normal"), 56, 72);
        List<List<Candidate>> crews = WorkerMath.assign(List.of(Job.RUNNING, Job.TURNING), List.of(rattata, machamp, jolteon), S);
        assertEquals(List.of(List.of(jolteon), List.of(machamp)), crews);
        // The strongest first when nobody else needs it, and two treadmills never share
        crews = WorkerMath.assign(List.of(Job.RUNNING, Job.RUNNING), List.of(rattata, machamp, jolteon), S);
        assertEquals(List.of(List.of(machamp), List.of(jolteon)), crews);
    }
}
