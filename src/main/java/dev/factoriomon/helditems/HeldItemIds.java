package dev.factoriomon.helditems;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Held item mode CREATE (0.5.0, DESIGN.md 18) by ids only: no game class, so the tag data run, the reload listener
 * {@link HeldItemRecipes} and the unit tests read the same lists.
 */
public final class HeldItemIds {
    /** Mega Showdown, whose items are optional entries of the tags and whose recipes need it loaded. */
    public static final String MEGA_SHOWDOWN = "mega_showdown";

    /**
     * The 97 items of {@code factoriomon:create_mode/held_items}: every result of the 98 held item and Zygarde Cube
     * recipes of the pack's datapack {@code CobbleCreateNewEra.zip} except Bright Powder (Cobblemon smelts it, there is
     * no crafting recipe to replace). The Dubious Disc is in the tag so that its crafting table recipe goes; Cobblemon's
     * own {@code create:haunting} of the Upgrade stays and is its recipe in mode CREATE. Mega Showdown entries are
     * optional ({@code "required": false}).
     */
    public static final List<String> HELD_ITEMS = List.of(
            "cobblemon:ability_shield", "cobblemon:air_balloon", "cobblemon:assault_vest", "cobblemon:binding_band",
            "cobblemon:black_belt", "cobblemon:blunder_policy", "cobblemon:cell_battery", "cobblemon:charcoal_stick",
            "cobblemon:choice_band", "cobblemon:choice_scarf", "cobblemon:choice_specs", "cobblemon:cleanse_tag",
            "cobblemon:clear_amulet", "cobblemon:covert_cloak", "cobblemon:damp_rock", "cobblemon:destiny_knot",
            "cobblemon:dragon_fang", "cobblemon:dubious_disc", "cobblemon:eject_pack", "cobblemon:electirizer",
            "cobblemon:electric_seed", "cobblemon:eviolite", "cobblemon:exp_share", "cobblemon:expert_belt",
            "cobblemon:flame_orb", "cobblemon:focus_band", "cobblemon:focus_sash", "cobblemon:galarica_cuff",
            "cobblemon:galarica_wreath", "cobblemon:grassy_seed", "cobblemon:hard_stone", "cobblemon:heat_rock",
            "cobblemon:heavy_duty_boots", "cobblemon:icy_rock", "cobblemon:kings_rock", "cobblemon:life_orb",
            "cobblemon:light_clay", "cobblemon:link_cable", "cobblemon:loaded_dice", "cobblemon:luminous_moss",
            "cobblemon:magmarizer", "cobblemon:magnet", "cobblemon:metal_alloy", "cobblemon:metal_coat",
            "cobblemon:metronome", "cobblemon:miracle_seed", "cobblemon:misty_seed", "cobblemon:muscle_band",
            "cobblemon:mystic_water", "cobblemon:never_melt_ice", "cobblemon:poison_barb", "cobblemon:power_anklet",
            "cobblemon:power_band", "cobblemon:power_belt", "cobblemon:power_bracer", "cobblemon:power_lens",
            "cobblemon:power_weight", "cobblemon:protective_pads", "cobblemon:protector", "cobblemon:psychic_seed",
            "cobblemon:punching_glove", "cobblemon:reaper_cloth", "cobblemon:red_card", "cobblemon:ring_target",
            "cobblemon:rocky_helmet", "cobblemon:room_service", "cobblemon:sachet", "cobblemon:safety_goggles",
            "cobblemon:scope_lens", "cobblemon:sharp_beak", "cobblemon:shell_bell", "cobblemon:silk_scarf",
            "cobblemon:silver_powder", "cobblemon:smooth_rock", "cobblemon:soft_sand", "cobblemon:soothe_bell",
            "cobblemon:spell_tag", "cobblemon:terrain_extender", "cobblemon:throat_spray", "cobblemon:toxic_orb",
            "cobblemon:twisted_spoon", "cobblemon:upgrade", "cobblemon:utility_umbrella", "cobblemon:weakness_policy",
            "cobblemon:wide_lens", "cobblemon:zoom_lens",
            "mega_showdown:adamant_orb", "mega_showdown:adrenaline_orb", "mega_showdown:booster_energy",
            "mega_showdown:burn_drive", "mega_showdown:chill_drive", "mega_showdown:douse_drive",
            "mega_showdown:griseous_orb", "mega_showdown:lustrous_orb", "mega_showdown:shock_drive",
            "mega_showdown:soul_dew", "mega_showdown:zygarde_cube");

    /** In the tag, but made in mode CREATE by another mod's kept recipe (Cobblemon's haunting of the Upgrade). */
    public static final Set<String> MADE_BY_OTHER_MODS = Set.of("cobblemon:dubious_disc");

    /**
     * {@code factoriomon:create_mode/held_item_exchange_inputs}: a recipe all of whose ingredients are in this tag is
     * an exchange and stays (the pack's three ATM recipes orb ← crystal, core, globe).
     */
    public static final List<String> EXCHANGE_INPUTS = List.of(
            "mega_showdown:adamant_crystal", "mega_showdown:griseous_core", "mega_showdown:lustrous_globe");

    /** Recipe serializers whose recipes of a tagged result are removed in mode CREATE. */
    public static final Set<String> REMOVED_TYPES = Set.of("minecraft:crafting_shaped", "minecraft:crafting_shapeless",
            "minecraft:smithing_transform", "cobblemon:brewing_stand");


    /**
     * 0.6.2: the crafting table recipes of Mega Showdown (recipe id in the namespace `mega_showdown` or `zamega`) that stay on
     * the table in mode CREATE on purpose, item id to the reason. The game test {@code everyGimmickCraftIsEitherCreateOrKept}
     * fails for any other table recipe of these mods, so an item that nobody has classified cannot slip by.
     */
    public static final Map<String, String> KEPT_ON_TABLE = kept();

    private static Map<String, String> kept() {
        Map<String, String> m = new LinkedHashMap<>();
        keep(m, "form item (Arceus plate): decided to stay on the table (0.6.2)", prefixed("mega_showdown:", "_plate", List.of("draco","dread","earth","fist","flame","icicle","insect","iron","meadow","mind","pixie","sky","splash","spooky","stone","toxic","zap")));
        keep(m, "form item (Silvally memory): decided to stay on the table (0.6.2)", prefixed("mega_showdown:", "_memory", List.of("bug","dark","dragon","electric","fairy","fighting","fire","flying","ghost","grass","ground","ice","poison","psychic","rock","steel","water")));
        keep(m, "form item (Ogerpon mask or Arceus legend plate): decided to stay on the table (0.6.2)",
                "mega_showdown:cornerstone_mask", "mega_showdown:hearthflame_mask", "mega_showdown:wellspring_mask", "mega_showdown:legend_plate");
        keep(m, "form or fusion item (orbs, swords, meteorite, flower, glass, core, bottle, splicers, reins): stays on the table (0.6.2)",
                "mega_showdown:blue_orb", "mega_showdown:red_orb", "mega_showdown:rusted_sword", "mega_showdown:rusted_shield",
                "mega_showdown:deoxys_meteorite", "mega_showdown:gracidea_flower", "mega_showdown:reveal_glass",
                "mega_showdown:star_core", "mega_showdown:prison_bottle", "mega_showdown:dna_splicer",
                "mega_showdown:n_lunarizer", "mega_showdown:n_solarizer", "mega_showdown:reins_of_unity");
        keep(m, "Rotom appliance or catalogue: form item, stays on the table (0.6.2)", "mega_showdown:rotom_catalogue",
                "mega_showdown:rotom_fan", "mega_showdown:rotom_fridge", "mega_showdown:rotom_mow", "mega_showdown:rotom_oven",
                "mega_showdown:rotom_washing_machine");
        keep(m, "cosmetic or trainer item: stays on the table (0.6.2)", "mega_showdown:ash_cap", "mega_showdown:pika_case",
                "mega_showdown:likos_pendant", "mega_showdown:dynamax_candy", "mega_showdown:pink_nectar",
                "mega_showdown:purple_nectar", "mega_showdown:red_nectar", "mega_showdown:yellow_nectar",
                "cobblemon:ability_patch");
        keep(m, "Tera Pouch (cosmetic bag): decided to stay on the table (0.6.2)", prefixed("mega_showdown:tera_pouch_", "", List.of("black","blue","brown","cyan","gray","green","light_blue","light_gray","lime","magenta","orange","pink","purple","red","white","yellow")));
        keep(m, "exchange or path of ATM or Mega Showdown (crystal, core, globe, cell, dormant crystal): stays", "mega_showdown:dormant_crystal",
                "mega_showdown:adamant_crystal", "mega_showdown:griseous_core", "mega_showdown:lustrous_globe",
                "mega_showdown:zygarde_cell", "mega_showdown:zygarde_core");
        keep(m, "packing (1 to 9 or 9 to 1) or block of Mega Showdown, not a gimmick item: stays on the table",
                "mega_showdown:keystone", "mega_showdown:keystone_block", "mega_showdown:mega_meteorid_brick",
                "mega_showdown:chiseled_mega_meteorid_block", "mega_showdown:chiseled_mega_meteorid_brick",
                "mega_showdown:polished_mega_meteorid_block", "mega_showdown:pedestal", "mega_showdown:power_spot",
                "mega_showdown:reassembly_unit");
        return Map.copyOf(m);
    }

    private static void keep(Map<String, String> m, String reason, String... ids) {
        for (String id : ids) {
            if (m.put(id, reason) != null) {
                throw new IllegalStateException("kept twice: " + id);
            }
        }
    }

    private static String[] prefixed(String prefix, String suffix, List<String> names) {
        return names.stream().map(n -> prefix + n + suffix).toArray(String[]::new);
    }

    private HeldItemIds() {
    }

    public static boolean optional(String id) {
        return id.startsWith(MEGA_SHOWDOWN + ":");
    }

    /**
     * Whether the listener removes a recipe of this serializer whose result is (or is not) in the held item tag and whose
     * ingredients are (or are not) all exchange inputs.
     */
    public static boolean removed(String serializer, boolean resultInTag, boolean onlyExchangeInputs) {
        return resultInTag && REMOVED_TYPES.contains(serializer) && !onlyExchangeInputs;
    }
}
