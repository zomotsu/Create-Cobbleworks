package dev.factoriomon.data.recipe;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Cost table of the scrap loop (DESIGN.md 4.3). A failed calibration turns one uncalibrated ball, and with it one
 * mechanism, into a casing; the casing gives back part of the metal of that mechanism, counted in nuggets with every
 * mechanism it contains (an iron mechanism contains a copper one, a brass one an iron one).
 * <ul>
 * <li>Crushing Wheels: {@link #CRUSHING} of every metal, rounded down to nuggets, plus apricorn crumb.</li>
 * <li>Furnace and Blast Furnace: {@link #SMELTING} of the largest metal, rounded down to whole ingots. NeoForge's
 * furnace keeps the result count, but a stack of nuggets (58 of 64) would nearly fill the output slot and stop the
 * furnace until someone empties it; with ingots ten casings run in a row.</li>
 * </ul>
 * Parts that are not metal (polished rose quartz, tumblestone, the andesite shaft) are not returned.
 */
public final class ScrapCost {
    public static final double CRUSHING = 0.70;
    public static final double SMELTING = 0.65;
    public static final int NUGGETS_PER_INGOT = 9;

    public enum Metal {
        COPPER("minecraft:copper_ingot", "create:copper_nugget"),
        IRON("minecraft:iron_ingot", "minecraft:iron_nugget"),
        GOLD("minecraft:gold_ingot", "minecraft:gold_nugget"),
        BRASS("create:brass_ingot", "create:brass_nugget");

        public final String ingot;
        public final String nugget;

        Metal(String ingot, String nugget) {
            this.ingot = ingot;
            this.nugget = nugget;
        }
    }

    /** Metal of one mechanism in nuggets. */
    public static Map<Metal, Integer> mechanism(BallLines.Mechanism m, boolean newAge) {
        Map<Metal, Integer> cost = new EnumMap<>(Metal.class);
        switch (m) {
            // copper ingot blank + weathered copper block (9 ingots); the shaft is andesite alloy
            case COPPER -> add(cost, Metal.COPPER, 9 + 81);
            // iron sheet blank + brass ingot + copper mechanism
            case IRON -> {
                add(cost, Metal.IRON, 9);
                add(cost, Metal.BRASS, 9);
                mechanism(BallLines.Mechanism.COPPER, newAge).forEach((k, v) -> add(cost, k, v));
            }
            // New Age: overcharged golden sheet blank + overcharged gold; without: brass sheet blank + golden sheet
            case BRASS -> {
                if (newAge) {
                    add(cost, Metal.GOLD, 9 + 9);
                } else {
                    add(cost, Metal.BRASS, 9);
                    add(cost, Metal.GOLD, 9);
                }
                mechanism(BallLines.Mechanism.IRON, newAge).forEach((k, v) -> add(cost, k, v));
            }
            // sturdy sheet (no metal) + brass mechanism
            case STURDY -> mechanism(BallLines.Mechanism.BRASS, newAge).forEach((k, v) -> add(cost, k, v));
            // copper sheet; tumblestone is not metal
            case COPPER_ANCIENT -> add(cost, Metal.COPPER, 9);
            case IRON_ANCIENT -> {
                add(cost, Metal.IRON, 9);
                mechanism(BallLines.Mechanism.COPPER_ANCIENT, newAge).forEach((k, v) -> add(cost, k, v));
            }
            case BRASS_ANCIENT -> {
                add(cost, Metal.BRASS, 9);
                mechanism(BallLines.Mechanism.IRON_ANCIENT, newAge).forEach((k, v) -> add(cost, k, v));
            }
            case STURDY_ANCIENT -> mechanism(BallLines.Mechanism.BRASS_ANCIENT, newAge).forEach((k, v) -> add(cost, k, v));
        }
        return cost;
    }

    /** Nuggets back from crushing: {@code floor(nuggets × 0.70)} per metal. */
    public static Map<Metal, Integer> crushed(Map<Metal, Integer> cost) {
        Map<Metal, Integer> back = new EnumMap<>(Metal.class);
        cost.forEach((metal, n) -> {
            int r = (int) Math.floor(n * CRUSHING + 1e-9);
            if (r > 0) {
                back.put(metal, r);
            }
        });
        return back;
    }

    /** The largest metal of a cost table. */
    public static Metal mainMetal(Map<Metal, Integer> cost) {
        return cost.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }

    /** Ingots of the main metal back from a furnace: {@code floor(nuggets × 0.65 / 9)}. */
    public static int smeltedIngots(Map<Metal, Integer> cost) {
        return (int) Math.floor(cost.get(mainMetal(cost)) * SMELTING / NUGGETS_PER_INGOT + 1e-9);
    }

    /** Ingots and nuggets for an amount of nuggets: {@code [ingot id, count]} pairs, ingots first. */
    public static List<Object[]> asStacks(Metal metal, int nuggets) {
        List<Object[]> stacks = new ArrayList<>();
        int ingots = nuggets / NUGGETS_PER_INGOT;
        int rest = nuggets % NUGGETS_PER_INGOT;
        if (ingots > 0) {
            stacks.add(new Object[]{metal.ingot, ingots});
        }
        if (rest > 0) {
            stacks.add(new Object[]{metal.nugget, rest});
        }
        return stacks;
    }

    private static void add(Map<Metal, Integer> cost, Metal metal, int nuggets) {
        cost.merge(metal, nuggets, Integer::sum);
    }

    private ScrapCost() {
    }
}
