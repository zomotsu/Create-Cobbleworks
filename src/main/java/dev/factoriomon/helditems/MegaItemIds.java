package dev.factoriomon.helditems;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Mega items of held item mode CREATE (0.5.0, part 2, PLAN_0_5_0_MEGA.md) by ids only, like {@link HeldItemIds}: the tag
 * data run, the reload listener, the recipe matrix and the unit tests read the same lists. All 162 ids (110 mega items and 52 gimmick items, 0.6.2) are optional
 * entries of {@code factoriomon:create_mode/mega_items}: Mega Showdown and zamega are optional mods.
 */
public final class MegaItemIds {
    public static final String MEGA_SHOWDOWN = "mega_showdown";
    public static final String ZAMEGA = "zamega";

    /** A mega stone of the shared line (carrier, two gems, a diamond); {@code enhancer} is the item of the fourth step. */
    public record Stone(String id, String carrier, String gem1, String gem2, String enhancer) {
        public String full() {
            return MEGA_SHOWDOWN + ":" + id;
        }
    }

    private static Stone stone(String id, String carrier, String gem1, String gem2) {
        return new Stone(id, carrier, gem1, gem2, "minecraft:diamond");
    }

    private static Stone legend(String id, String carrier, String gem1, String gem2, String enhancer) {
        return new Stone(id, carrier, gem1, gem2, enhancer);
    }

    /**
     * The 81 classic and Legends Z-A stones of Mega Showdown (pack recipe pattern of 3x3). Same carrier and first gem would
     * make two sequenced assemblies clash, so Mawilite takes Fairy first and Scolipite a spider eye (Beedrillite and
     * Scolipite had identical inputs in Mega Showdown and in the pack's datapack).
     */
    public static final List<Stone> CLASSIC = List.of(
            stone("abomasite", "cobblemon:never_melt_ice", "cobblemon:grass_gem", "cobblemon:ice_gem"),
            stone("absolite", "cobblemon:black_glasses", "cobblemon:dark_gem", "cobblemon:dark_gem"),
            stone("absolite_z", "cobblemon:reaper_cloth", "cobblemon:dark_gem", "cobblemon:ghost_gem"),
            stone("aerodactylite", "minecraft:pointed_dripstone", "cobblemon:rock_gem", "cobblemon:flying_gem"),
            stone("aggronite", "cobblemon:iron_ball", "cobblemon:steel_gem", "cobblemon:steel_gem"),
            stone("alakazite", "cobblemon:twisted_spoon", "cobblemon:psychic_gem", "cobblemon:psychic_gem"),
            stone("altarianite", "cobblemon:dragon_scale", "cobblemon:dragon_gem", "cobblemon:fairy_gem"),
            stone("ampharosite", "cobblemon:magnet", "cobblemon:electric_gem", "cobblemon:dragon_gem"),
            stone("audinite", "cobblemon:soothe_bell", "cobblemon:normal_gem", "cobblemon:fairy_gem"),
            stone("banettite", "cobblemon:dusk_stone", "cobblemon:ghost_gem", "cobblemon:ghost_gem"),
            stone("barbaracite", "minecraft:sea_pickle", "cobblemon:rock_gem", "cobblemon:fighting_gem"),
            stone("baxcalibrite", "minecraft:diamond_sword", "cobblemon:dragon_gem", "cobblemon:ice_gem"),
            stone("beedrillite", "cobblemon:poison_barb", "cobblemon:bug_gem", "cobblemon:poison_gem"),
            stone("blastoisinite", "cobblemon:mystic_water", "cobblemon:water_gem", "cobblemon:water_gem"),
            stone("blazikenite", "cobblemon:focus_band", "cobblemon:fire_gem", "cobblemon:fighting_gem"),
            stone("cameruptite", "cobblemon:flame_orb", "cobblemon:fire_gem", "cobblemon:ground_gem"),
            stone("chandelurite", "minecraft:gold_ingot", "cobblemon:ghost_gem", "cobblemon:fire_gem"),
            stone("charizardite_x", "cobblemon:dragon_fang", "cobblemon:fire_gem", "cobblemon:dragon_gem"),
            stone("charizardite_y", "cobblemon:charcoal_stick", "cobblemon:fire_gem", "cobblemon:flying_gem"),
            stone("chesnaughtite", "minecraft:shield", "cobblemon:grass_gem", "cobblemon:fighting_gem"),
            stone("chimechite", "minecraft:bell", "cobblemon:psychic_gem", "cobblemon:steel_gem"),
            stone("clefablite", "cobblemon:fairy_feather", "cobblemon:fairy_gem", "cobblemon:flying_gem"),
            stone("crabominite", "cobblemon:protective_pads", "cobblemon:fighting_gem", "cobblemon:ice_gem"),
            stone("delphoxite", "minecraft:blaze_rod", "cobblemon:fire_gem", "cobblemon:psychic_gem"),
            stone("dragalgite", "cobblemon:black_sludge", "cobblemon:poison_gem", "cobblemon:dragon_gem"),
            stone("dragoninite", "minecraft:heart_of_the_sea", "cobblemon:dragon_gem", "cobblemon:flying_gem"),
            stone("drampanite", "minecraft:wind_charge", "cobblemon:normal_gem", "cobblemon:dragon_gem"),
            stone("eelektrossite", "cobblemon:cell_battery", "cobblemon:electric_gem", "cobblemon:electric_gem"),
            stone("emboarite", "minecraft:fire_charge", "cobblemon:fire_gem", "cobblemon:fighting_gem"),
            stone("excadrite", "cobblemon:rocky_helmet", "cobblemon:ground_gem", "cobblemon:steel_gem"),
            stone("falinksite", "minecraft:golden_helmet", "cobblemon:fighting_gem", "cobblemon:fighting_gem"),
            stone("feraligite", "cobblemon:razor_fang", "cobblemon:water_gem", "cobblemon:dragon_gem"),
            stone("floettite", "cobblemon:shiny_stone", "cobblemon:fairy_gem", "cobblemon:fairy_gem"),
            stone("froslassite", "cobblemon:dawn_stone", "cobblemon:ice_gem", "cobblemon:ghost_gem"),
            stone("galladite", "cobblemon:focus_sash", "cobblemon:psychic_gem", "cobblemon:fighting_gem"),
            stone("garchompite", "cobblemon:muscle_band", "cobblemon:dragon_gem", "cobblemon:ground_gem"),
            stone("garchompite_z", "cobblemon:razor_claw", "cobblemon:dragon_gem", "cobblemon:dragon_gem"),
            stone("gardevoirite", "cobblemon:light_clay", "cobblemon:psychic_gem", "cobblemon:fairy_gem"),
            stone("gengarite", "cobblemon:spell_tag", "cobblemon:ghost_gem", "cobblemon:poison_gem"),
            stone("glalitite", "cobblemon:ice_stone", "cobblemon:ice_gem", "cobblemon:ice_gem"),
            stone("glimmoranite", "minecraft:amethyst_shard", "cobblemon:rock_gem", "cobblemon:poison_gem"),
            stone("golisopite", "cobblemon:protector", "cobblemon:bug_gem", "cobblemon:steel_gem"),
            stone("golurkite", "minecraft:heart_of_the_sea", "cobblemon:ground_gem", "cobblemon:ghost_gem"),
            stone("greninjite", "minecraft:ender_pearl", "cobblemon:water_gem", "cobblemon:dark_gem"),
            stone("gyaradosite", "cobblemon:deep_sea_scale", "cobblemon:water_gem", "cobblemon:dark_gem"),
            stone("hawluchanite", "cobblemon:muscle_band", "cobblemon:fighting_gem", "cobblemon:flying_gem"),
            stone("heracronite", "cobblemon:power_bracer", "cobblemon:bug_gem", "cobblemon:fighting_gem"),
            stone("houndoominite", "cobblemon:heat_rock", "cobblemon:dark_gem", "cobblemon:fire_gem"),
            stone("kangaskhanite", "cobblemon:silk_scarf", "cobblemon:normal_gem", "cobblemon:normal_gem"),
            stone("lopunnite", "cobblemon:life_orb", "cobblemon:normal_gem", "cobblemon:fighting_gem"),
            stone("lucarionite", "cobblemon:black_belt", "cobblemon:fighting_gem", "cobblemon:steel_gem"),
            stone("lucarionite_z", "cobblemon:scope_lens", "cobblemon:fighting_gem", "cobblemon:steel_gem"),
            stone("malamarite", "minecraft:clock", "cobblemon:dark_gem", "cobblemon:psychic_gem"),
            stone("manectite", "cobblemon:thunder_stone", "cobblemon:electric_gem", "cobblemon:electric_gem"),
            stone("mawilite", "cobblemon:iron_ball", "cobblemon:fairy_gem", "cobblemon:steel_gem"),
            stone("medichamite", "cobblemon:expert_belt", "cobblemon:fighting_gem", "cobblemon:psychic_gem"),
            stone("meganiumite", "cobblemon:miracle_seed", "cobblemon:grass_gem", "cobblemon:fairy_gem"),
            stone("meowsticite", "cobblemon:terrain_extender", "cobblemon:psychic_gem", "cobblemon:psychic_gem"),
            stone("metagrossite", "cobblemon:upgrade", "cobblemon:steel_gem", "cobblemon:psychic_gem"),
            stone("pidgeotite", "cobblemon:sharp_beak", "cobblemon:normal_gem", "cobblemon:flying_gem"),
            stone("pinsirite", "cobblemon:quick_claw", "cobblemon:bug_gem", "cobblemon:flying_gem"),
            stone("pyroarite", "cobblemon:kings_rock", "cobblemon:fire_gem", "cobblemon:normal_gem"),
            stone("raichunite_x", "cobblemon:choice_band", "cobblemon:electric_gem", "cobblemon:electric_gem"),
            stone("raichunite_y", "cobblemon:choice_specs", "cobblemon:electric_gem", "cobblemon:electric_gem"),
            stone("sablenite", "minecraft:emerald", "cobblemon:dark_gem", "cobblemon:ghost_gem"),
            stone("salamencite", "cobblemon:dragon_fang", "cobblemon:dragon_gem", "cobblemon:flying_gem"),
            stone("sceptilite", "cobblemon:grassy_seed", "cobblemon:dragon_gem", "cobblemon:grass_gem"),
            stone("scizorite", "cobblemon:metal_coat", "cobblemon:bug_gem", "cobblemon:steel_gem"),
            stone("scolipite", "minecraft:spider_eye", "cobblemon:bug_gem", "cobblemon:poison_gem"),
            stone("scovillainite", "minecraft:blaze_powder", "cobblemon:grass_gem", "cobblemon:fire_gem"),
            stone("scraftinite", "cobblemon:shed_shell", "cobblemon:dark_gem", "cobblemon:fighting_gem"),
            stone("sharpedonite", "cobblemon:deep_sea_tooth", "cobblemon:water_gem", "cobblemon:dark_gem"),
            stone("skarmorite", "cobblemon:relic_coin_pouch", "cobblemon:steel_gem", "cobblemon:flying_gem"),
            stone("slowbronite", "minecraft:nautilus_shell", "cobblemon:water_gem", "cobblemon:psychic_gem"),
            stone("staraptite", "cobblemon:choice_scarf", "cobblemon:fighting_gem", "cobblemon:flying_gem"),
            stone("starminite", "cobblemon:water_stone", "cobblemon:water_gem", "cobblemon:psychic_gem"),
            stone("steelixite", "cobblemon:metal_powder", "cobblemon:steel_gem", "cobblemon:ground_gem"),
            stone("swampertite", "cobblemon:damp_rock", "cobblemon:water_gem", "cobblemon:ground_gem"),
            stone("tyranitarite", "cobblemon:smooth_rock", "cobblemon:rock_gem", "cobblemon:dark_gem"),
            stone("venusaurite", "minecraft:spore_blossom", "cobblemon:grass_gem", "cobblemon:poison_gem"),
            stone("victreebelite", "cobblemon:big_root", "cobblemon:grass_gem", "cobblemon:poison_gem"));

    /**
     * Grid tiers of the 82 Mechanical Crafter stones (0.5.0 rebalance): I 3x3 for early and modest megas, III 5x5 for the
     * pseudo-legendaries, the Charizard pair and the strongest megas, II 4x4 for the rest and Tatsugirinite.
     */
    public static final Set<String> TIER_SMALL = Set.of("abomasite", "altarianite", "ampharosite", "audinite", "banettite",
            "beedrillite", "cameruptite", "chimechite", "clefablite", "drampanite", "falinksite", "froslassite", "glalitite",
            "lopunnite", "malamarite", "manectite", "medichamite", "meowsticite", "pidgeotite", "pinsirite", "pyroarite",
            "raichunite_x", "raichunite_y", "sablenite", "scolipite", "sharpedonite", "slowbronite", "starminite", "steelixite",
            "victreebelite");
    public static final Set<String> TIER_LARGE = Set.of("absolite_z", "baxcalibrite", "blazikenite", "charizardite_x",
            "charizardite_y", "dragoninite", "floettite", "garchompite", "garchompite_z", "gengarite", "gyaradosite",
            "kangaskhanite", "lucarionite", "lucarionite_z", "metagrossite", "salamencite", "tyranitarite");

    /** Grid tier (1, 2 or 3) of a classic stone or Tatsugirinite by its path. */
    public static int tier(String id) {
        return TIER_SMALL.contains(id) ? 1 : TIER_LARGE.contains(id) ? 3 : 2;
    }

    /** Tatsugirinite on the Mechanical Crafter (tier II): Dragon Scale, Water and Dragon gems, as a classic stone. */
    public static final Stone TATSUGIRINITE_STONE = new Stone("tatsugirinite", "cobblemon:dragon_scale", "cobblemon:water_gem",
            "cobblemon:dragon_gem", "minecraft:diamond");

    /** Diancite, Latiasite, Latiosite, Mewtwonite X and Y: the 5x5 stones of the pack, with the rare enhancer. */
    public static final List<Stone> LEGENDARY = List.of(
            legend("diancite", "cobblemon:hard_stone", "cobblemon:rock_gem", "cobblemon:fairy_gem", "cobblemon:clear_amulet"),
            legend("latiasite", "cobblemon:power_band", "cobblemon:dragon_gem", "cobblemon:psychic_gem", "mega_showdown:soul_dew"),
            legend("latiosite", "cobblemon:power_lens", "cobblemon:dragon_gem", "cobblemon:psychic_gem", "mega_showdown:soul_dew"),
            legend("mewtwonite_x", "cobblemon:punching_glove", "cobblemon:psychic_gem", "cobblemon:fighting_gem", "cobblemon:life_orb"),
            legend("mewtwonite_y", "cobblemon:wise_glasses", "cobblemon:psychic_gem", "cobblemon:psychic_gem", "cobblemon:life_orb"));

    /** Zamega stones with a start item, netherite and a diamond (assemblies); Tatsugirinite is on the Mechanical Crafter. */
    public static final List<String[]> ZAMEGA_STONES = List.of(
            new String[]{"darkranite", "minecraft:ender_eye"},
            new String[]{"heatranite", "cobblemon:magmarizer"},
            new String[]{"magearnite", "cobblemon:mental_herb"},
            new String[]{"zeraorite", "cobblemon:electirizer"});
    public static final String TATSUGIRINITE = "tatsugirinite";
    public static final String ZYGARDITE = "zygardite";

    /** The 17 accessories and the Omni Ring (all {@code mega_showdown:}). */
    public static final List<String> ACCESSORIES = List.of(
            "mega_showdown:archie_anchor", "mega_showdown:brendan_mega_cuff", "mega_showdown:diantha_mega_charm", "mega_showdown:korrina_glove", "mega_showdown:lisia_mega_tiara", "mega_showdown:lysandre_ring", "mega_showdown:maxie_glasses", "mega_showdown:may_bracelet", "mega_showdown:mega_bracelet", "mega_showdown:mega_bracelet_black", "mega_showdown:mega_bracelet_blue", "mega_showdown:mega_bracelet_green", "mega_showdown:mega_bracelet_pink", "mega_showdown:mega_bracelet_red", "mega_showdown:mega_bracelet_yellow", "mega_showdown:mega_ring", "mega_showdown:zinnia_mega_anklet", "mega_showdown:omni_ring");

    /** The 110 mega items of the tag (the 52 gimmick items follow in {@link #TAGGED}): 86 Mega Showdown stones, 18 accessories (with the Omni Ring), 5 zamega stones, Zygardite. */
    public static final List<String> ALL = all();

    private static List<String> all() {
        List<String> ids = new ArrayList<>();
        CLASSIC.forEach(s -> ids.add(s.full()));
        LEGENDARY.forEach(s -> ids.add(s.full()));
        ids.addAll(ACCESSORIES);
        ZAMEGA_STONES.forEach(s -> ids.add(ZAMEGA + ":" + s[0]));
        ids.add(ZAMEGA + ":" + TATSUGIRINITE);
        ids.add(ZAMEGA + ":" + ZYGARDITE);
        return List.copyOf(ids);
    }

    // 0.6.2: the other gimmick items of Mega Showdown that had only a crafting table recipe: 15 Z-Rings, 35 Z-Crystals, the
    // Tera Orb and the Dynamax Band. They are in the same tag as the mega items (the listener removes their table recipes).

    public static final String SPARKLING_LIGHT = MEGA_SHOWDOWN + ":sparkling_stone_light";
    public static final String SPARKLING_DARK = MEGA_SHOWDOWN + ":sparkling_stone_dark";
    public static final String TERA_ORB = MEGA_SHOWDOWN + ":tera_orb";
    public static final String DYNAMAX_BAND = MEGA_SHOWDOWN + ":dynamax_band";

    /**
     * A Z-Ring: its sparkling stone, two apricorns (as in the table recipe, or the two colours of the Rocket ring) and an
     * optional extra part that keeps the grids of the named rings apart (they would otherwise equal a plain ring's grid).
     */
    public record ZRing(String id, String stone, String apricorn1, String apricorn2, String extra) {
        public String full() {
            return MEGA_SHOWDOWN + ":" + id;
        }
    }

    private static ZRing ring(String id, String stone, String apricorn, String extra) {
        return new ZRing(id, stone, "cobblemon:" + apricorn + "_apricorn", "cobblemon:" + apricorn + "_apricorn", extra);
    }

    public static final List<ZRing> Z_RINGS = List.of(
            ring("z_ring", SPARKLING_LIGHT, "white", null),
            ring("z_ring_black", SPARKLING_LIGHT, "black", null),
            ring("z_ring_blue", SPARKLING_LIGHT, "blue", null),
            ring("z_ring_green", SPARKLING_LIGHT, "green", null),
            ring("z_ring_pink", SPARKLING_LIGHT, "pink", null),
            ring("z_ring_red", SPARKLING_LIGHT, "red", null),
            ring("z_ring_yellow", SPARKLING_LIGHT, "yellow", null),
            ring("z_power_ring", SPARKLING_DARK, "black", null),
            ring("nanu_z_power_ring", SPARKLING_DARK, "black", "minecraft:gold_ingot"),
            ring("gladion_z_power_ring", SPARKLING_DARK, "red", null),
            ring("hapu_z_power_ring", SPARKLING_DARK, "yellow", "minecraft:leather"),
            ring("hapus_z_ring", SPARKLING_LIGHT, "yellow", "minecraft:leather"),
            ring("olivia_z_power_ring", SPARKLING_DARK, "pink", "#c:nuggets/iron"),
            ring("olivias_z_ring", SPARKLING_LIGHT, "pink", "minecraft:amethyst_shard"),
            new ZRing("rocket_z_power_ring", SPARKLING_DARK, "cobblemon:red_apricorn", "cobblemon:blue_apricorn", null));

    /** A Z-Crystal: Mega Showdown's own 3x3 grid (the corners are free) as pattern and key/item pairs. */
    public record ZCrystal(String id, String[] pattern, String[] keys) {
        public String full() {
            return MEGA_SHOWDOWN + ":" + id;
        }
    }

    private static ZCrystal z(String id, String[] pattern, String... keys) {
        return new ZCrystal(id, pattern, keys);
    }

    /** The 18 basic and 17 unique Z-Crystals with the grids of Mega Showdown 1.4 (the unique ones take a crystal of the chain). */
    public static final List<ZCrystal> Z_CRYSTALS = List.of(
            z("buginium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:bug_gem", "l", "mega_showdown:blank_z"),
            z("darkinium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:dark_gem", "l", "mega_showdown:blank_z"),
            z("dragonium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:dragon_gem", "l", "mega_showdown:blank_z"),
            z("electrium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:electric_gem", "l", "mega_showdown:blank_z"),
            z("fairium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:fairy_gem", "l", "mega_showdown:blank_z"),
            z("fightinium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:fighting_gem", "l", "mega_showdown:blank_z"),
            z("firium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:fire_gem", "l", "mega_showdown:blank_z"),
            z("flyinium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:flying_gem", "l", "mega_showdown:blank_z"),
            z("ghostium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:ghost_gem", "l", "mega_showdown:blank_z"),
            z("grassium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:grass_gem", "l", "mega_showdown:blank_z"),
            z("groundium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:ground_gem", "l", "mega_showdown:blank_z"),
            z("icium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:ice_gem", "l", "mega_showdown:blank_z"),
            z("normalium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:normal_gem", "l", "mega_showdown:blank_z"),
            z("poisonium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:poison_gem", "l", "mega_showdown:blank_z"),
            z("psychium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:psychic_gem", "l", "mega_showdown:blank_z"),
            z("rockium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:rock_gem", "l", "mega_showdown:blank_z"),
            z("steelium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:steel_gem", "l", "mega_showdown:blank_z"),
            z("aloraichium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:psychic_gem", "l", "mega_showdown:electrium_z"),
            z("decidium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:ghost_gem", "l", "mega_showdown:grassium_z"),
            z("eevium_z", new String[]{" a ", "dlb", " c "}, "a", "cobblemon:water_stone", "b", "cobblemon:thunder_stone", "c", "cobblemon:leaf_stone", "d", "cobblemon:fire_stone", "l", "mega_showdown:normalium_z"),
            z("incinium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:dark_gem", "l", "mega_showdown:firium_z"),
            z("kommonium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:fighting_gem", "l", "mega_showdown:dragonium_z"),
            z("lunalium_z", new String[]{" f ", "ala", " f "}, "a", "cobblemon:moon_stone", "f", "cobblemon:ghost_gem", "l", "mega_showdown:psychium_z"),
            z("lycanium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:hard_stone", "l", "mega_showdown:rockium_z"),
            z("marshadium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:fighting_gem", "l", "mega_showdown:ghostium_z"),
            z("mewnium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:psychic_seed", "l", "mega_showdown:psychium_z"),
            z("mimikium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:ghost_gem", "l", "mega_showdown:fairium_z"),
            z("pikanium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:thunder_stone", "l", "mega_showdown:electrium_z"),
            z("pikashunium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:light_ball", "l", "mega_showdown:electrium_z"),
            z("primarium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:fairy_gem", "l", "mega_showdown:waterium_z"),
            z("snorlium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:iron_ball", "l", "mega_showdown:normalium_z"),
            z("solganium_z", new String[]{" f ", "ala", " f "}, "a", "cobblemon:sun_stone", "f", "cobblemon:steel_gem", "l", "mega_showdown:psychium_z"),
            z("tapunium_z", new String[]{" a ", "dlb", " c "}, "a", "cobblemon:grass_gem", "b", "cobblemon:psychic_gem", "c", "cobblemon:water_gem", "d", "cobblemon:electric_gem", "l", "mega_showdown:fairium_z"),
            z("ultranecrozium_z", new String[]{" c ", "lcd", " c "}, "c", "cobblemon:dragon_gem", "d", "mega_showdown:lunalium_z", "l", "mega_showdown:solganium_z"),
            z("waterium_z", new String[]{" f ", "flf", " f "}, "f", "cobblemon:water_gem", "l", "mega_showdown:blank_z")
    );

    /** The 52 items of 0.6.2: Z-Rings, Z-Crystals, the Tera Orb and the Dynamax Band. */
    public static final List<String> GIMMICK = gimmick();

    /** Everything in the tag {@code mega_items}: the 110 mega items, then the 52 gimmick items. */
    public static final List<String> TAGGED = tagged();

    private static List<String> gimmick() {
        List<String> ids = new ArrayList<>();
        Z_RINGS.forEach(r -> ids.add(r.full()));
        Z_CRYSTALS.forEach(c -> ids.add(c.full()));
        ids.add(TERA_ORB);
        ids.add(DYNAMAX_BAND);
        return List.copyOf(ids);
    }

    private static List<String> tagged() {
        List<String> ids = new ArrayList<>(ALL);
        ids.addAll(GIMMICK);
        return List.copyOf(ids);
    }

    private MegaItemIds() {
    }
}
