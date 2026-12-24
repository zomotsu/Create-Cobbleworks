package dev.factoriomon.helditems;

import java.util.ArrayList;
import java.util.List;

/**
 * Form items of Mega Showdown (1.3.0) by ids only, like {@link HeldItemIds}: the tag data run, the reload listener, the
 * recipe matrix and the tests read the same lists.
 */
public final class FormItemIds {
    private static final String MS = HeldItemIds.MEGA_SHOWDOWN + ":";

    /** Arceus' plates: plate, type of its gem, the booster of that type. */
    public static final List<String[]> PLATES = List.of(
            new String[]{"flame", "fire", "charcoal_stick"}, new String[]{"splash", "water", "mystic_water"},
            new String[]{"zap", "electric", "magnet"}, new String[]{"meadow", "grass", "miracle_seed"},
            new String[]{"icicle", "ice", "never_melt_ice"}, new String[]{"fist", "fighting", "black_belt"},
            new String[]{"toxic", "poison", "poison_barb"}, new String[]{"earth", "ground", "soft_sand"},
            new String[]{"sky", "flying", "sharp_beak"}, new String[]{"mind", "psychic", "twisted_spoon"},
            new String[]{"insect", "bug", "silver_powder"}, new String[]{"stone", "rock", "hard_stone"},
            new String[]{"spooky", "ghost", "spell_tag"}, new String[]{"draco", "dragon", "dragon_fang"},
            new String[]{"dread", "dark", "black_glasses"}, new String[]{"iron", "steel", "metal_coat"},
            new String[]{"pixie", "fairy", "fairy_feather"});

    /**
     * The 47 items of the form line ({@code recipes.formLine}), in both held item modes: Mega Showdown 1.4 has no recipe and no
     * loot for them. Another mod's or a pack's crafting table recipe for them goes in mode CREATE.
     */
    public static final List<String> LINE = line();

    /**
     * What Mega Showdown makes at the crafting table and is used in play: mode CREATE takes these recipes away and has a Create
     * recipe for each. Not here, but in {@link HeldItemIds#KEPT_ON_TABLE}: caps, pouches, building blocks and packing.
     */
    public static final List<String> FROM_TABLE = ids("dna_splicer", "n_lunarizer", "n_solarizer", "reins_of_unity",
            "rotom_fan", "rotom_fridge", "rotom_mow", "rotom_oven", "rotom_washing_machine", "rotom_catalogue",
            "pink_nectar", "purple_nectar", "red_nectar", "yellow_nectar", "dynamax_candy", "power_spot", "reassembly_unit");

    private FormItemIds() {
    }

    private static List<String> line() {
        List<String> all = new ArrayList<>();
        PLATES.forEach(p -> all.add(MS + p[0] + "_plate"));
        all.add(MS + "legend_plate");
        PLATES.forEach(p -> all.add(MS + p[1] + "_memory"));
        all.addAll(ids("adamant_crystal", "lustrous_globe", "griseous_core", "red_orb", "blue_orb", "rusted_sword", "rusted_shield",
                "hearthflame_mask", "wellspring_mask", "cornerstone_mask", "reveal_glass", "prison_bottle"));
        return List.copyOf(all);
    }

    private static List<String> ids(String... paths) {
        return java.util.Arrays.stream(paths).map(p -> MS + p).toList();
    }
}
