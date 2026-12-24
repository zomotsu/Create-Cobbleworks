package dev.factoriomon.registry;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.LidColor;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;

import java.util.EnumMap;
import java.util.Map;

/** Tags of DESIGN.md section 2.6. Contents are written by the data run (see {@code FmDataGen}). */
public final class FmTags {
    // Items
    public static final TagKey<Item> WASHED_APRICORNS = item("washed_apricorns");
    /** Sulfur from any mod: {@code #c:dusts/sulfur} and Burnt's {@code burnt_additions:sulphur}, which has no common tag. */
    public static final TagKey<Item> SULFUR = item("sulfur");
    public static final TagKey<Item> HYDROPHOBIC_AGENTS = item("hydrophobic_agents");
    /** Everything the Calibrator accepts: the 48 uncalibrated balls. */
    public static final TagKey<Item> CALIBRATABLE = item("calibratable");
    /** Uncalibrated Master, Beast, Dream and Ancient Origin: scrap is always 0. */
    public static final TagKey<Item> ELITE_BALLS = item("elite_balls");
    /** The 16 uncalibrated ancient balls. */
    public static final TagKey<Item> ANCIENT_BALLS = item("ancient_balls");
    public static final TagKey<Item> DEFORMED_CASINGS = item("deformed_casings");
    /** 0.5.0 (DESIGN.md 18): held items whose crafting table recipes are removed in held item mode CREATE. */
    public static final TagKey<Item> HELD_ITEMS = item("create_mode/held_items");
    /** 0.5.0 part 2 (PLAN_0_5_0_MEGA.md): 162 items: the 110 mega stones, accessories and zamega items, and the 52 gimmick items (0.6.2); same rule as held items. */
    public static final TagKey<Item> MEGA_ITEMS = item("create_mode/mega_items");
    /** 1.3.0: form items with a crafting table recipe in Mega Showdown; same rule as held items. */
    public static final TagKey<Item> FORM_ITEMS = item("create_mode/form_items");
    /** 1.3.0: the items of the form line; same rule, but only while {@code recipes.formLine} is on. */
    public static final TagKey<Item> FORM_LINE = item("create_mode/form_line");
    /** 0.5.0: a recipe made only of these (the pack's orb exchanges) stays in held item mode CREATE. */
    public static final TagKey<Item> HELD_ITEM_EXCHANGE_INPUTS = item("create_mode/held_item_exchange_inputs");

    /** 0.8.0: the five Cobblemon machines pressed on Create when {@code createMachines} is on; their crafting table recipes go. */
    public static final TagKey<Item> MACHINES = item("create_mode/machines");

    /** Final balance: what the Max Revive on the Mixer takes besides its Revives: the Vivichoke or the Heal Powder. */
    public static final TagKey<Item> MAX_REVIVE_HERBS = item("max_revive_herbs");

    /** 0.9.0 (phase 5): the six silver caps of Brendon's Bottle Caps, all optional entries. */
    public static final TagKey<Item> SILVER_CAPS = item("compat/silver_caps");
    /** 0.9.0 (phase 5): the eighteen typed Tera Shards of Mega Showdown (not the Stellar one), all optional entries. */
    public static final TagKey<Item> TERA_SHARDS = item("compat/tera_shards");

    /** 0.9.0 (PLAN_090 3.2): what the Mixer mashes into organic slurry: berries, apricorns, mint leaves, big root, medicinal leek. */
    public static final TagKey<Item> SLURRY_ORGANICS = item("slurry_organics");

    /**
     * {@code create_dragons_plus:not_applicable_for_coloring}: items its "Bulk Coloring" (a fan behind liquid dye) must leave alone. We add
     * our lids, balls and apricorns to it, all optional entries, so the tag reads the same without our items or without that mod.
     */
    public static final TagKey<Item> DP_NOT_APPLICABLE_FOR_COLORING = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("create_dragons_plus", "not_applicable_for_coloring"));

    public static final TagKey<Item> C_SULFUR_DUSTS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "dusts/sulfur"));
    public static final TagKey<Item> COBBLEMON_APRICORNS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("cobblemon", "apricorns"));

    // Fluids
    /** {@code factoriomon:enamel/<colour>}: the apricorn sap of that colour; a tag, so packs can add their own juices. */
    public static final Map<LidColor, TagKey<Fluid>> ENAMEL = new EnumMap<>(LidColor.class);
    /** {@code factoriomon:apricorn_saps}: every {@code enamel/<colour>} tag; "any apricorn sap" for Boiled Enamel. */
    public static final TagKey<Fluid> APRICORN_SAPS = TagKey.create(Registries.FLUID, FactorioMon.id("apricorn_saps"));

    /** 0.9.0: {@code factoriomon:organic_slurry}, the fluid the Restoration Tank takes. */
    public static final TagKey<Fluid> ORGANIC_SLURRY = TagKey.create(Registries.FLUID, FactorioMon.id("organic_slurry"));
    /** {@code sliceanddice:fertilizer}: fluids its Sprinkler spreads as bone meal; ours is added optionally. */
    public static final TagKey<Fluid> SLICE_AND_DICE_FERTILIZER = TagKey.create(Registries.FLUID,
            ResourceLocation.fromNamespaceAndPath("sliceanddice", "fertilizer"));

    static {
        for (LidColor color : LidColor.values()) {
            ENAMEL.put(color, TagKey.create(Registries.FLUID, FactorioMon.id("enamel/" + color.id)));
        }
    }

    private FmTags() {
    }

    private static TagKey<Item> item(String path) {
        return TagKey.create(Registries.ITEM, FactorioMon.id(path));
    }
}
