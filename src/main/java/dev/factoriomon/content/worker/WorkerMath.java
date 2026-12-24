package dev.factoriomon.content.worker;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Rules of the Pokémon at work (PLAN_110): what a Pokémon is worth and which block gets it. No game classes. */
public final class WorkerMath {
    public static final int RPM = 32;
    /** 1.3.0: the one runner of a treadmill, which takes a whole side of the Pasture, against a worker of the dynamo. */
    public static final double RUNNER_STRENGTH = 1.5;

    /**
     * After 1.3.0: a worker of the dynamo. Of the 159 species that fit both blocks, 153 gave no more here than on a treadmill;
     * at 1.25 a full crew of one species comes close to four runners (482 SU x 1.1 against 583 each, mean of final evolutions at level 100).
     */
    public static final double DYNAMO_STRENGTH = 1.25;

    /** What a block needs its Pokémon for, with the types that can do it. */
    public enum Job {
        /** Poké Dynamo: turns a shaft; judged by Attack. */
        TURNING(Stat.ATTACK, Map.of("fighting", 1.0, "ground", 1.0, "rock", 0.75, "steel", 0.75)),
        /** Poké Hearth: heats what stands on it. The rest is judged by Special Attack. */
        HEATING(Stat.SPECIAL_ATTACK, Map.of("fire", 1.0)),
        /** Poké Spring: fills a tank with water. */
        WATERING(Stat.SPECIAL_ATTACK, Map.of("water", 1.0)),
        /** Poké Freezer: turns water into ice. */
        FREEZING(Stat.SPECIAL_ATTACK, Map.of("ice", 1.0)),
        /** Poké Generator: makes Forge Energy. */
        CHARGING(Stat.SPECIAL_ATTACK, Map.of("electric", 1.0)),
        /** Poké Treadmill (1.2.0): turns a shaft by running; every type can, if it walks and fits. Judged by Speed. */
        RUNNING(Stat.SPEED, Map.of());

        private final Stat stat;
        /** Empty: every type. */
        private final Map<String, Double> types;

        Job(Stat stat, Map<String, Double> types) {
            this.stat = stat;
            this.types = types;
        }

        public Stat stat() {
            return stat;
        }

        /** What the same skill is worth in this job. */
        public double strength() {
            return this == RUNNING ? RUNNER_STRENGTH : this == TURNING ? DYNAMO_STRENGTH : 1.0;
        }

        /** Its power is a stress capacity. */
        public boolean isKinetic() {
            return this == TURNING || this == RUNNING;
        }

        /** How many Pokémon work at one such block. */
        public int places(Settings settings) {
            return this == RUNNING ? 1 : settings.maxPerDynamo();
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Stat {
        ATTACK, SPECIAL_ATTACK, SPEED
    }

    public enum Heat {
        NONE, PASSIVE, HEATED, SUPERHEATED
    }

    /** Settings of the workers, server config section {@code workers}. */
    public record Settings(boolean enabled, double suPerLevel, int maxPerDynamo, double hungryMultiplier, double teamworkMultiplier,
                           int berryMinutes, double favouriteMultiplier, int heatPower, int superheatPower, double waterPower, int icePower,
                           double energyPower, boolean workWhenOwnerOffline, boolean visible, double treadmillMaxWidth,
                           boolean hearthNeedsBurner) {
        public static final Settings DEFAULTS = new Settings(true, 4.0, 4, 0.5, 1.1, 5, 1.5, 800, 1600, 20, 4000, 20, true, true, 1.75, true);
    }

    /**
     * {@code name} is the translation key of the species; {@code taste} the favourite flavour of its nature, empty for a
     * neutral one; {@code skills} are type x stat for the jobs it can do.
     */
    public record Candidate(UUID id, String name, int level, String taste, Map<Job, Double> skills) {
        public int power(Job job, Settings settings) {
            return (int) Math.round(settings.suPerLevel() * level * skills.getOrDefault(job, 0.0) * job.strength());
        }
    }

    private WorkerMath() {
    }

    /** The best of the Pokémon's types; 0 means it cannot do this job. */
    public static double typeFactor(Job job, Collection<String> types) {
        if (job.types.isEmpty()) {
            return types.isEmpty() ? 0.0 : 1.0; // none: fainted
        }
        return types.stream().mapToDouble(type -> job.types.getOrDefault(type, 0.0)).max().orElse(0.0);
    }

    /** Base stat of the job: 40 and less give 0.75, 130 and more 1.25. */
    public static double statFactor(int base) {
        return Math.clamp(0.75 + (base - 40) / 180.0, 0.75, 1.25);
    }

    public static double factor(Job job, Collection<String> types, int baseStat) {
        return typeFactor(job, types) * statFactor(baseStat);
    }

    /**
     * Crews of all the working blocks around one Pasture, in their order: each takes the strongest Pokémon for its job
     * that are still free. Every block computes the same on its own, so no Pokémon works twice, not even a Fire and
     * Fighting one between a dynamo and a hearth. The treadmills, where everybody can run, choose last and take nobody away.
     */
    public static List<List<Candidate>> assign(List<Job> sites, Collection<Candidate> pastured, Settings settings) {
        List<Candidate> free = new ArrayList<>(pastured);
        List<List<Candidate>> crews = new ArrayList<>(Collections.nCopies(sites.size(), List.of()));
        List<Integer> order = new ArrayList<>();
        for (int site = 0; site < sites.size(); site++) {
            order.add(site);
        }
        order.sort(Comparator.comparing(site -> sites.get(site) == Job.RUNNING)); // stable
        for (int site : order) {
            Job job = sites.get(site);
            List<Candidate> crew = free.stream()
                    .filter(c -> c.power(job, settings) > 0)
                    .sorted(Comparator.comparingInt((Candidate c) -> c.power(job, settings)).reversed().thenComparing(Candidate::id))
                    .limit(job.places(settings))
                    .toList();
            free.removeAll(crew);
            crews.set(site, crew);
        }
        return crews;
    }

    public static boolean isFull(List<Candidate> crew, Settings settings) {
        return !crew.isEmpty() && crew.size() == settings.maxPerDynamo();
    }

    /** A full crew (at least two) of one species pulls together. */
    public static boolean teamwork(List<Candidate> crew, Settings settings) {
        return crew.size() >= 2 && isFull(crew, settings) && crew.stream().map(Candidate::name).distinct().count() == 1;
    }

    public static int total(List<Candidate> crew, Job job, boolean fed, Settings settings) {
        int sum = crew.stream().mapToInt(c -> c.power(job, settings)).sum();
        return (int) Math.round(sum * (teamwork(crew, settings) ? settings.teamworkMultiplier() : 1.0)
                * (fed ? 1.0 : settings.hungryMultiplier()));
    }

    public static Heat heat(int power, Settings settings) {
        if (power <= 0) {
            return Heat.NONE;
        }
        // Thresholds the wrong way round: superheating never comes before heating
        return power < settings.heatPower() ? Heat.PASSIVE
                : power < Math.max(settings.heatPower(), settings.superheatPower()) ? Heat.HEATED : Heat.SUPERHEATED;
    }

    /** Heat of a hearth: without the full heat of a Blaze Burner set in (1.3.0) it never superheats. */
    public static Heat heat(int power, boolean fullHeat, Settings settings) {
        Heat heat = heat(power, settings);
        return heat == Heat.SUPERHEATED && !fullHeat ? Heat.HEATED : heat;
    }

    /** Millibuckets of water per tick. */
    public static double waterPerTick(int power, Settings settings) {
        return power / settings.waterPower();
    }

    /** Blocks of ice per tick. */
    public static double icePerTick(int power, Settings settings) {
        return power / (settings.icePower() * 20.0);
    }

    /** Forge Energy per tick. */
    public static double energyPerTick(int power, Settings settings) {
        return power / settings.energyPower();
    }

    // Berries

    /** The leading tastes of a berry: its strongest one or two. A berry that tastes of everything is nobody's favourite. */
    public static Set<String> leadingTastes(Map<String, Integer> flavours) {
        int max = flavours.isEmpty() ? 0 : Collections.max(flavours.values());
        Set<String> leading = flavours.entrySet().stream().filter(e -> max > 0 && e.getValue() == max).map(Map.Entry::getKey)
                .collect(Collectors.toSet());
        return leading.size() <= 2 ? leading : Set.of();
    }

    /** Share of the crew whose nature likes one of these tastes, 0 to 1. */
    public static double liking(List<Candidate> crew, Set<String> tastes) {
        return crew.isEmpty() ? 0 : crew.stream().filter(c -> tastes.contains(c.taste())).count() / (double) crew.size();
    }

    /** Worker-ticks in one berry: it feeds one Pokémon for that long, longer the more of the crew like it. */
    public static int berryTicks(double liking, Settings settings) {
        return (int) Math.round(settings.berryMinutes() * 60 * 20 * (1 + (settings.favouriteMultiplier() - 1) * liking));
    }
}
