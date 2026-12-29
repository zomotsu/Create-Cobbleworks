package dev.factoriomon.registry;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.Ball;
import dev.factoriomon.content.LidColor;
import dev.factoriomon.content.UncalibratedBallItem;
import dev.factoriomon.content.WetBallLidItem;
import dev.factoriomon.data.FmLang;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** All items of DESIGN.md section 2.2 except buckets (see {@link FmFluids}). Order here is the creative tab order. */
public final class FmItems {
    private static final CreateRegistrate R = FactorioMon.REGISTRATE;
    private static final List<ItemEntry<? extends Item>> ORDER = new ArrayList<>();
    /** Darkens Cobblemon's Ability Patch: the dormant one is the same patch, still asleep. */
    private static final int DORMANT_TINT = 0xFF93A0AC;
    /** Reddens Cobblemon's Hard Stone for the heated blank of a weather rock. */
    private static final int HEATED_TINT = 0xFFF09070;

    public static final ItemEntry<dev.factoriomon.content.PokemonRadarItem> RADAR =
            item("pokemon_radar", dev.factoriomon.content.PokemonRadarItem::new, "Pokémon Radar", "Радар покемонов");
    public static final ItemEntry<SequencedAssemblyItem> UNFINISHED_RADAR =
            item("unfinished_radar", SequencedAssemblyItem::new, "Incomplete Pokémon Radar", "Незавершённый радар покемонов");

    /** Metal tiers of blanks, bases, mechanisms and scrap. */
    public enum Tier {
        COPPER("copper", "Copper", "Медный", "Медная"),
        IRON("iron", "Iron", "Железный", "Железная"),
        // Registry ids stay "brass"; the modern line is named after New Age's overcharged gold it is made of
        // (blank, base, mechanism, scrap). The ancient brass mechanism is made of brass sheet and keeps "Brass".
        BRASS("brass", "Brass", "Латунный", "Латунная", "Overcharged", "Заряженный", "Заряженная"),
        STURDY("sturdy", "Sturdy", "Прочный", "Прочная");

        public final String id;
        public final String en;
        public final String ruMasc;
        public final String ruFem;
        /** Name of the modern line: stamped blank, ball base, mechanism and deformed casing. */
        public final String lineEn;
        public final String lineRuMasc;
        public final String lineRuFem;

        Tier(String id, String en, String ruMasc, String ruFem) {
            this(id, en, ruMasc, ruFem, en, ruMasc, ruFem);
        }

        Tier(String id, String en, String ruMasc, String ruFem, String lineEn, String lineRuMasc, String lineRuFem) {
            this.id = id;
            this.en = en;
            this.ruMasc = ruMasc;
            this.ruFem = ruFem;
            this.lineEn = lineEn;
            this.lineRuMasc = lineRuMasc;
            this.lineRuFem = lineRuFem;
        }

        String lowerFem() {
            return lineRuFem.toLowerCase(Locale.ROOT);
        }

        String lowerMasc() {
            return ruMasc.toLowerCase(Locale.ROOT);
        }
    }

    // Tooling
    public static final ItemEntry<Item> BALL_STAMP = simple("ball_stamp", "Ball Stamp", "Штамп основы шара");
    public static final ItemEntry<Item> PRECISION_CALIBRATION_DIE =
            simple("precision_calibration_die", "Precision Calibration Die", "Прецизионная оснастка");

    // Stamped blanks, ball bases, mechanisms
    public static final Map<Tier, ItemEntry<Item>> STAMPED_BLANKS = new EnumMap<>(Tier.class);
    public static final Map<Tier, ItemEntry<Item>> BALL_BASES = new EnumMap<>(Tier.class);
    public static final Map<Tier, ItemEntry<Item>> MECHANISMS = new EnumMap<>(Tier.class);
    public static final Map<Tier, ItemEntry<Item>> ANCIENT_MECHANISMS = new EnumMap<>(Tier.class);
    /** 0.5.0: the dry core of the copper mechanism (Mixer), soldered with lava and quenched with water in its assembly. */
    public static final ItemEntry<Item> UNSOLDERED_COPPER_CORE;

    static {
        for (Tier t : Tier.values()) {
            String id = "stamped_" + t.id + "_blank", en = "Stamped " + t.lineEn + " Blank";
            String ru = "Штампованная " + t.lowerFem() + " заготовка";
            // 0.6.0: every blank comes from the Stamp Press (the copper one goes to a Saw, the others to a Press)
            STAMPED_BLANKS.put(t, simple(id, en, ru));
        }
        for (Tier t : Tier.values()) {
            BALL_BASES.put(t, simple(t.id + "_ball_base", t.lineEn + " Ball Base", t.lineRuFem + " основа шара"));
        }
        UNSOLDERED_COPPER_CORE = simple("unsoldered_copper_core", "Unsoldered Copper Core", "Неспаянное медное ядро");
        for (Tier t : Tier.values()) {
            MECHANISMS.put(t, simple(t.id + "_ball_mechanism", t.lineEn + " Ball Mechanism", t.lineRuMasc + " механизм шара"));
        }
        for (Tier t : Tier.values()) {
            ANCIENT_MECHANISMS.put(t, simple(t.id + "_ancient_ball_mechanism", t.en + " Ancient Ball Mechanism",
                    t.ruMasc + " древний механизм шара"));
        }
    }

    // Shared transitional items of the mechanism assemblies (the recipe lives in Create's component)
    public static final ItemEntry<SequencedAssemblyItem> UNFINISHED_MECHANISM =
            item("unfinished_mechanism", SequencedAssemblyItem::new, "Incomplete Ball Mechanism", "Незавершённый механизм шара");
    public static final ItemEntry<SequencedAssemblyItem> UNFINISHED_ANCIENT_MECHANISM =
            item("unfinished_ancient_mechanism", SequencedAssemblyItem::new, "Incomplete Ancient Ball Mechanism",
                    "Незавершённый древний механизм шара");

    // Base lids
    public static final ItemEntry<Item> BLANK_BALL_LID = simple("blank_ball_lid", "Blank Ball Lid", "Пустая крышка шара");
    public static final ItemEntry<WetBallLidItem> WET_BALL_LID = add(R.item("wet_ball_lid", WetBallLidItem::new)
            .lang("Wet Ball Lid")
            .color(() -> () -> (stack, layer) -> layer == 0 ? WetBallLidItem.tint(stack) : 0xFFFFFFFF)
            .register(), "Сырая крышка шара");
    public static final ItemEntry<Item> APRICORN_BALL_LID = simple("apricorn_ball_lid", "Wooden Ball Lid", "Деревянная крышка шара");

    // Coloured lids, fired on a campfire or by a fan (0.3.0): modern (from a blank lid) and ancient "coated" (from a wooden lid)
    public static final Map<LidColor, ItemEntry<Item>> LIDS = new EnumMap<>(LidColor.class);
    public static final Map<LidColor, ItemEntry<Item>> COATED_LIDS = new EnumMap<>(LidColor.class);

    static {
        for (LidColor c : LidColor.values()) {
            LIDS.put(c, simple(c.id + "_ball_lid", c.en + " Ball Lid", c.ruFem + " крышка шара"));
        }
        for (LidColor c : LidColor.values()) {
            COATED_LIDS.put(c, simple("coated_" + c.id + "_ball_lid", "Coated " + c.en + " Ball Lid", c.ruFem + " древняя крышка"));
        }
    }

    // Special lids: fan (Dive, Net, Lure, Dusk, Moon, Dream), heated basin, mechanical crafter
    public static final Map<Ball, ItemEntry<Item>> SPECIAL_LIDS = new LinkedHashMap<>();

    static {
        for (Ball b : List.of(Ball.DIVE, Ball.NET, Ball.LURE, Ball.DUSK, Ball.MOON, Ball.DREAM,
                Ball.HEAVY, Ball.LUXURY, Ball.ANCIENT_HEAVY, Ball.ANCIENT_LEADEN, Ball.ANCIENT_GIGATON,
                Ball.MASTER, Ball.BEAST, Ball.ANCIENT_ORIGIN)) {
            SPECIAL_LIDS.put(b, simple(b.cobblemonId + "_lid", b.nameEn + " Lid", "Крышка " + genitive(b.nameRu)));
        }
    }

    // Uncalibrated balls: transitional item and result of each ball's sequenced assembly
    public static final Map<Ball, ItemEntry<UncalibratedBallItem>> UNCALIBRATED = new EnumMap<>(Ball.class);

    static {
        for (Ball b : Ball.values()) {
            var builder = R.item(b.unfinishedId(), UncalibratedBallItem::new)
                    .lang(b.uncalibratedNameEn())
                    .tag(FmTags.CALIBRATABLE);
            if (b.ancient) {
                builder.tag(FmTags.ANCIENT_BALLS);
            }
            if (b.elite) {
                builder.tag(FmTags.ELITE_BALLS);
            }
            UNCALIBRATED.put(b, add(builder.register(), b.uncalibratedNameRu()));
        }
    }

    // Scrap
    public static final ItemEntry<Item> DEFORMED_COPPER_CASING = casing("deformed_copper_casing", "Deformed Copper Casing",
            "Деформированный медный корпус");
    public static final ItemEntry<Item> DEFORMED_IRON_CASING = casing("deformed_iron_casing", "Deformed Iron Casing",
            "Деформированный железный корпус");
    public static final ItemEntry<Item> DEFORMED_BRASS_CASING = casing("deformed_brass_casing", "Deformed Overcharged Casing",
            "Деформированный заряженный корпус");
    public static final ItemEntry<Item> SPLINTERED_ANCIENT_CASING = casing("splintered_ancient_casing", "Splintered Ancient Casing",
            "Расколотый древний корпус");

    // Raw materials
    public static final ItemEntry<Item> APRICORN_CRUMB = simple("apricorn_crumb", "Apricorn Crumb", "Крошка априкорна");
    public static final ItemEntry<Item> ELITE_ALLOY = simple("elite_alloy", "Elite Alloy", "Элитный сплав");
    public static final ItemEntry<Item> TUMBLESTONE_DUST = simple("tumblestone_dust", "Tumblestone Dust", "Пыль кувыркамня");
    public static final ItemEntry<Item> SKY_TUMBLESTONE_DUST = simple("sky_tumblestone_dust", "Sky Tumblestone Dust",
            "Пыль небесного кувыркамня");

    /** 0.6.0: an apricorn left too long in a Smoker or on a campfire. Poor food, stacks to 16. */
    public static final ItemEntry<Item> BAKED_APRICORN = add(R.item("baked_apricorn", Item::new)
            .lang("Baked Apricorn")
            .properties(p -> p.stacksTo(16).food(new net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(3).saturationModifier(0.1F)
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.HUNGER, 300), 0.35F)
                    .build()))
            .register(), "Печёный априкорн");

    // By-product of the apricorn sap (Mixer), cut into blank lids or milled into crumbs
    public static final ItemEntry<Item> WASHED_APRICORN = add(R.item("washed_apricorn", Item::new)
            .lang("Washed Apricorn")
            .tag(FmTags.WASHED_APRICORNS)
            .register(), "Мытый априкорн");

    /**
     * Transitional item of the Exp. Candy XL assembly (cooking mode CREATE, DESIGN.md 17). Create's own transitional
     * class (stacks to 1, progress bar); not in the creative tab, as Create's incomplete items. A separate item, so an
     * assembly taken off the belt half-way is never a finished XL.
     */
    public static final ItemEntry<SequencedAssemblyItem> UNFINISHED_EXP_CANDY = R.item("unfinished_exp_candy", SequencedAssemblyItem::new)
            .lang("Unfinished Exp. Candy XL")
            .register();

    static {
        FmLang.ru("item." + FactorioMon.ID + ".unfinished_exp_candy", "Заготовка конфеты опыта XL");
    }

    // Held item mode CREATE (0.5.0, DESIGN.md 18). Only its recipes make and use these; JEI hides them in mode VANILLA.

    /** EV items: concrete and a diamond pressed onto an iron sheet; the start of the six Power items' lines. */
    public static final ItemEntry<Item> POWER_CORE = simple("power_core", "Power Core", "Силовой сердечник");
    /** Weather rocks: Hard Stone pressed with dripstone, then treated (water, heat, ice, sandpaper) before the stone. */
    public static final ItemEntry<Item> WEATHER_ROCK_BLANK = simple("weather_rock_blank", "Weather Rock Blank",
            "Заготовка погодного камня");
    public static final ItemEntry<Item> DAMP_WEATHER_ROCK_BLANK = simple("damp_weather_rock_blank", "Damp Weather Rock Blank",
            "Отсыревшая заготовка погодного камня");
    public static final ItemEntry<Item> HEATED_WEATHER_ROCK_BLANK = add(R.item("heated_weather_rock_blank", Item::new)
            .lang("Heated Weather Rock Blank")
            .color(() -> () -> (stack, layer) -> layer == 0 ? HEATED_TINT : 0xFFFFFFFF)
            .model((ctx, prov) -> overlaid(ctx.getName(), prov, "cobblemon:item/held_items/hard_stone", "embers"))
            .register(), "Раскалённая заготовка погодного камня");
    public static final ItemEntry<Item> FROZEN_WEATHER_ROCK_BLANK = simple("frozen_weather_rock_blank", "Frozen Weather Rock Blank",
            "Промёрзшая заготовка погодного камня");
    public static final ItemEntry<Item> POLISHED_WEATHER_ROCK_BLANK = simple("polished_weather_rock_blank",
            "Polished Weather Rock Blank", "Шлифованная заготовка погодного камня");
    /** 0.5.0 rebalance: the energised base of the 18 mega accessories (assembly), finished on the Mechanical Crafter. */
    public static final ItemEntry<Item> ENERGIZED_MEGA_CORE = simple("energized_mega_core", "Energized Mega Core",
            "Заряженное мега-ядро");

    /** Transitional items of the held item lines, tier 0 and tier 2 (Create's class, not in the creative tab). */
    public static final ItemEntry<SequencedAssemblyItem> UNFINISHED_HELD_ITEM = R.item("unfinished_held_item", SequencedAssemblyItem::new)
            .lang("Unfinished Held Item")
            .register();
    public static final ItemEntry<SequencedAssemblyItem> UNFINISHED_BATTLE_ITEM = R.item("unfinished_battle_item", SequencedAssemblyItem::new)
            .lang("Unfinished Battle Item")
            .register();

    public static final ItemEntry<SequencedAssemblyItem> UNFINISHED_MEGA_STONE = R.item("unfinished_mega_stone", SequencedAssemblyItem::new)
            .lang("Unfinished Mega Stone")
            .register();
    public static final ItemEntry<SequencedAssemblyItem> UNFINISHED_MEGA_ACCESSORY = R.item("unfinished_mega_accessory", SequencedAssemblyItem::new)
            .lang("Unfinished Mega Accessory")
            .register();

    static {
        FmLang.ru("item." + FactorioMon.ID + ".unfinished_mega_stone", "Незавершённый мега-камень");
        FmLang.ru("item." + FactorioMon.ID + ".unfinished_mega_accessory", "Незавершённый мега-аксессуар");
        FmLang.ru("item." + FactorioMon.ID + ".unfinished_held_item", "Незавершённый держимый предмет");
        FmLang.ru("item." + FactorioMon.ID + ".unfinished_battle_item", "Незавершённый боевой предмет");
    }

    // 0.9.0 (PLAN_090 1.2): the two intermediates of the Ability Patch chain (cooking mode CREATE). Both show Cobblemon's own item by reference, see overlaid().

    /** A capsule after the Energiser (or the assembly): glints, the dormant patch is made of two of them. */
    public static final ItemEntry<Item> CHARGED_ABILITY_CAPSULE = add(R.item("charged_ability_capsule", Item::new)
            .lang("Charged Ability Capsule")
            .properties(p -> p.component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true))
            .model((ctx, prov) -> overlaid(ctx.getName(), prov, "cobblemon:item/ability_capsule", "charge_ability_capsule"))
            .register(), "Заряженная капсула способности");
    /** The patch before the ending: the vat makes it, the ending (or the Mixer) wraps it into the Ability Patch. */
    public static final ItemEntry<Item> DORMANT_ABILITY_PATCH = add(R.item("dormant_ability_patch", Item::new)
            .lang("Dormant Ability Patch")
            .color(() -> () -> (stack, layer) -> layer == 0 ? DORMANT_TINT : 0xFFFFFFFF)
            .model((ctx, prov) -> overlaid(ctx.getName(), prov, "cobblemon:item/ability_patch", "echo_spark"))
            .register(), "Спящий пластырь способности");

    // Golden Cap chain (Bottle Caps; four stages): the three intermediates. Each has its own texture.

    /** Stage 1, the Mechanical Crafter: six silver caps, a nether star and two netherite ingots, soldered. */
    public static final ItemEntry<Item> SOLDERED_GOLDEN_BLANK = add(R.item("soldered_golden_blank", Item::new)
            .lang("Soldered Golden Blank")
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), "item/generated")
                    .texture("layer0", net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("factoriomon", "item/soldered_golden_blank")))
            .register(), "Спаянная золотая заготовка");
    /** Stage 2, the Apothecary Vat at tier VI (the Mixer, superheated, in cooking mode POT): the blank soaked in echo and shulker shell. */
    public static final ItemEntry<Item> SATURATED_GOLDEN_BLANK = add(R.item("saturated_golden_blank", Item::new)
            .lang("Saturated Golden Blank")
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), "item/generated")
                    .texture("layer0", net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("factoriomon", "item/saturated_golden_blank")))
            .register(), "Насыщенная золотая заготовка");
    /** Stage 3, the sequenced assembly: glints; the ending (or the superheated Mixer) wakes it into the Golden Cap. */
    public static final ItemEntry<Item> DORMANT_GOLDEN_CAP = add(R.item("dormant_golden_cap", Item::new)
            .lang("Dormant Golden Cap")
            .properties(p -> p.component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true))
            .model((ctx, prov) -> prov.withExistingParent(ctx.getName(), "item/generated")
                    .texture("layer0", net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("factoriomon", "item/dormant_golden_cap")))
            .register(), "Спящая золотая крышка");

    /** 1.3.0, only with Cobblemon Raid Dens: raidite after the Energiser (or the superheated Mixer). The rim is that of the overcharged parts.
     * Without that mod its texture is missing, so the item is hidden in the creative tab and in JEI. */
    public static final ItemEntry<Item> CHARGED_RAIDITE = add(R.item("charged_raidite", Item::new)
            .lang("Charged Raidite")
            .model((ctx, prov) -> overlaid(ctx.getName(), prov, "cobblemonraiddens:item/raidite", "charge_raidite"))
            .register(), "Заряженный рейдит");

    /** Ids of every {@code factoriomon:*_ball_lid}: blank, wooden, wet, coloured, coated and special lids (0.9.0, the Dragons Plus coloring tag). */
    public static List<net.minecraft.resources.ResourceLocation> noColoringLids() {
        List<net.minecraft.resources.ResourceLocation> ids = new ArrayList<>();
        ids.add(BLANK_BALL_LID.getId());
        ids.add(WET_BALL_LID.getId());
        ids.add(APRICORN_BALL_LID.getId());
        LIDS.values().forEach(e -> ids.add(e.getId()));
        COATED_LIDS.values().forEach(e -> ids.add(e.getId()));
        SPECIAL_LIDS.values().forEach(e -> ids.add(e.getId()));
        return ids;
    }

    /** Items of held item mode CREATE, for JEI to hide when the server's recipes do not have them. */
    public static List<ItemEntry<? extends Item>> heldItemMode() {
        return List.of(POWER_CORE, WEATHER_ROCK_BLANK, DAMP_WEATHER_ROCK_BLANK, HEATED_WEATHER_ROCK_BLANK,
                FROZEN_WEATHER_ROCK_BLANK, POLISHED_WEATHER_ROCK_BLANK, UNFINISHED_HELD_ITEM, UNFINISHED_BATTLE_ITEM,
                UNFINISHED_MEGA_STONE, UNFINISHED_MEGA_ACCESSORY, ENERGIZED_MEGA_CORE);
    }

    /** Registered items no recipe makes or uses any more, kept for old worlds: never in the creative tab, always hidden in JEI. */
    public static List<ItemEntry<? extends Item>> legacy() {
        return List.of();
    }

    private FmItems() {
    }

    /** Called from the mod constructor so that the static initialiser runs before registration. */
    public static void init() {
    }

    public static List<ItemEntry<? extends Item>> inTabOrder() {
        return Collections.unmodifiableList(ORDER);
    }

    /** An item that is another mod's item in a new state: its texture by reference (never copied) under a small overlay of ours. */
    private static void overlaid(String name, com.tterrag.registrate.providers.RegistrateItemModelProvider prov, String original, String overlay) {
        var base = net.minecraft.resources.ResourceLocation.parse(original);
        // the other mod need not be there during runData
        prov.existingFileHelper.trackGenerated(base, net.minecraft.server.packs.PackType.CLIENT_RESOURCES, ".png", "textures");
        prov.withExistingParent(name, "item/generated").texture("layer0", base)
                .texture("layer1", net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("factoriomon", "item/overlay/" + overlay));
    }

    private static ItemEntry<Item> simple(String id, String en, String ru) {
        return add(R.item(id, Item::new).lang(en).register(), ru);
    }

    private static ItemEntry<Item> legacyItem(String id, String en, String ru) {
        ItemEntry<Item> entry = R.item(id, Item::new).lang(en).register();
        FmLang.ru("item." + FactorioMon.ID + "." + id, ru);
        return entry;
    }

    private static ItemEntry<Item> casing(String id, String en, String ru) {
        return add(R.item(id, Item::new).lang(en).tag(FmTags.DEFORMED_CASINGS).register(), ru);
    }

    private static <T extends Item> ItemEntry<T> item(String id, NonNullFunction<Item.Properties, T> factory, String en, String ru) {
        return add(R.item(id, factory).lang(en).register(), ru);
    }

    private static <T extends Item> ItemEntry<T> add(ItemEntry<T> entry, String ru) {
        ORDER.add(entry);
        FmLang.ru("item." + FactorioMon.ID + "." + entry.getId().getPath(), ru);
        return entry;
    }

    /** «Дайвбол» → «дайвбола», «Древний хэвибол» → «древнего хэвибола». */
    static String genitive(String ballRu) {
        String lower = ballRu.substring(0, 1).toLowerCase(Locale.ROOT) + ballRu.substring(1);
        if (lower.startsWith("древний ")) {
            return "древнего " + lower.substring("древний ".length()) + "а";
        }
        return lower + "а";
    }

}
