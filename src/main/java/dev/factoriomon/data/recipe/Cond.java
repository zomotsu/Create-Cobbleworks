package dev.factoriomon.data.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.function.Predicate;

/**
 * Recipe conditions of DESIGN.md section 5: each soft dependency is "the mod is loaded and its flag in
 * {@code factoriomon-common.toml} is on"; its fallback is the exact negation, so a pair never loads both halves.
 * {@link #test} evaluates a condition list for a {@link Scenario} without a game (used by the static checks).
 */
public enum Cond {
    /** Create: New Age present and {@code useNewAge}. */
    NEW_AGE("create_new_age", "useNewAge", false),
    NO_NEW_AGE("create_new_age", "useNewAge", true),
    /** Create: Dragons Plus present and {@code useDragonsPlusFreezing}; no fallback recipe (washing always exists). */
    DRAGONS_PLUS("create_dragons_plus", "useDragonsPlusFreezing", false),
    /** Create: Dragons Plus present and {@code useDragonsPlusEnding} (0.8.0): the Dragon's Breath fan ("ending") and filling recipes. */
    DRAGONS_PLUS_ENDING("create_dragons_plus", "useDragonsPlusEnding", false),
    /**
     * The exact negation of {@link #DRAGONS_PLUS_ENDING} (0.9.0): the Ability Patch is wrapped in a Dragons Plus "ending"
     * recipe with the mod and by a superheated Mixer recipe without it. Deliberately not an {@link #opposite} pair: the pair
     * mechanism appends a suffix to the recipe id, which would rename the 0.8.0 recipes of {@link #DRAGONS_PLUS_ENDING}; the
     * two halves live in different folders ({@code ending/} and {@code mixing/}) and keep plain paths.
     */
    NO_DRAGONS_PLUS_ENDING("create_dragons_plus", "useDragonsPlusEnding", true),
    /**
     * Create: Dragons Plus present and {@code useDragonsPlusColoring} (0.9.0): "Bulk Coloring" by a fan behind liquid dye. The Red Card
     * has its Deployer recipe in every scenario; this one is an addition, not one half of a pair.
     */
    DRAGONS_PLUS_COLORING("create_dragons_plus", "useDragonsPlusColoring", false),
    /** Slice & Dice present and {@code sliceAndDiceCutting} (0.9.0): its Slicer mirrors the Saw recipes of the apricorn lids. */
    SLICE_AND_DICE("sliceanddice", "sliceAndDiceCutting", false),
    /** Brendon's Bottle Caps present and {@code bottleCapsGolden} (0.9.0): the Golden Cap on a sequenced assembly (used with {@link #NEW_AGE}). */
    BOTTLE_CAPS("brendons_bottlecaps", "bottleCapsGolden", false),
    /** Brendon's Bottle Caps present and {@code bottleCapsRemint} (0.9.0, off by default): three silver caps and a vitamin into one in a Basin. */
    BOTTLE_CAPS_REMINT("brendons_bottlecaps", "bottleCapsRemint", false),
    /**
     * Brendon's Bottle Caps present and {@code bottleCapsSilver} (final balance, off by default): the six silver caps on expensive sequenced
     * assemblies; the crafting table recipes are removed by {@code RecipeRemovals}. Without New Age the Energiser step is a precision
     * mechanism and an electron tube, so the two halves are a pair ({@link #NEW_AGE} / {@link #NO_NEW_AGE}) next to this condition.
     */
    BOTTLE_CAPS_SILVER("brendons_bottlecaps", "bottleCapsSilver", false),
    /** Cobblemon Raid Dens present and {@code raidDensLine} (1.3.0): charged raidite, the cheers and the better Wishing Pieces; see {@code RecipeRemovals}. */
    RAID_DENS("cobblemonraiddens", "raidDensLine", false),
    /** Mega Showdown present and {@code formLine} (1.3.0): plates, memories and other form items, in both held item modes. */
    FORM_LINE("mega_showdown", "formLine", false),
    /** Mega Showdown present and {@code teraShardRecycling} (0.9.0, off by default): Tera Shards of any type into one type in a Basin. */
    TERA_RECYCLING("mega_showdown", "teraShardRecycling", false),
    /** Recipes for the stone ores of Cobblemon and the meteorid ores of Mega Showdown, only with {@code evolutionStones} (0.8.0, off by default). */
    EVOLUTION_STONES(null, "evolutionStones", false),
    /** Cobblemon's PC, Healing Machine and fossil machines on Create's Mechanical Press, only with {@code createMachines} (0.8.0, off by default). */
    CREATE_MACHINES(null, "createMachines", false),
    /** Cobblemon's own crafting recipes of balls exist only when {@code disableCobblemonBallCrafting} is off. */
    COBBLEMON_CRAFTING(null, "disableCobblemonBallCrafting", true),
    /**
     * 1.1.0: our starter recipe of the plain Poké Ball on the crafting table (one ball, not Cobblemon's four), only while
     * {@code disableCobblemonBallCrafting} is on and {@code starterPokeBall} too: never next to Cobblemon's own recipe.
     */
    STARTER_BALL(null, "starterPokeBall", false),
    /** The Saw cuts raw (unwashed) apricorns into blank lids only when {@code cutRawApricorns} is on (0.3.0). */
    RAW_APRICORN_CUTTING(null, "cutRawApricorns", false),
    /**
     * Cooking in Create's machines, only when {@code recipes.cookingMode} is {@code CREATE} (0.4.0, DESIGN.md 17). No
     * fallback recipe of ours: in mode POT Cobblemon's campfire pot cooks, and {@code CobblemonPots} removes the pot's
     * recipes in mode CREATE at the same datapack load.
     */
    CREATE_COOKING(null, "cookingMode", false),
    /**
     * Cooking mode POT, the exact negation of {@link #CREATE_COOKING} (Golden Cap chain): the stage that the Apothecary Vat does in mode CREATE
     * is done by a superheated Mixer recipe in mode POT, so the Golden Cap stays obtainable whichever mode runs.
     */
    NO_CREATE_COOKING(null, "cookingMode", true),
    /**
     * Held items on Create's lines, only when {@code recipes.heldItemMode} is {@code CREATE} (0.5.0, DESIGN.md 18). No
     * fallback recipe of ours: in mode VANILLA the crafting table recipes of Cobblemon and Mega Showdown stay, and
     * {@code HeldItemRecipes} removes them in mode CREATE at the same datapack load.
     */
    HELD_CREATE(null, "heldItemMode", false),
    /**
     * Held item mode VANILLA, the exact negation of {@link #HELD_CREATE} (0.7.1): the Throat Spray is brewed in the vat in
     * cooking mode CREATE only while the mode of held items keeps it off the Mixer (there {@code mixing/held_item/throat_spray}
     * makes it), so no mode has it twice and none loses it.
     */
    HELD_VANILLA(null, "heldItemMode", true),
    /** Mega Showdown present (0.5.0): its own items, and the Cobblemon items only it makes (terrain seeds). No flag. */
    MEGA_SHOWDOWN("mega_showdown", null, false),
    /** zamega present (0.5.0 part 2): its items. It needs Mega Showdown, so a scenario has it with Mega Showdown. */
    ZAMEGA("zamega", null, false);

    public final String modId;
    public final String flag;
    public final boolean negated;

    Cond(String modId, String flag, boolean negated) {
        this.modId = modId;
        this.flag = flag;
        this.negated = negated;
    }

    /** The {@code neoforge:conditions} array of one recipe. */
    public JsonArray json() {
        JsonArray list = new JsonArray();
        if (this == HELD_CREATE || this == HELD_VANILLA) {
            JsonObject o = new JsonObject();
            o.addProperty("type", "factoriomon:held_item_mode");
            o.addProperty("mode", "create");
            list.add(this == HELD_VANILLA ? not(o) : o);
            return list;
        }
        if (this == MEGA_SHOWDOWN || this == ZAMEGA) {
            list.add(modLoaded(modId));
            return list;
        }
        if (this == CREATE_COOKING || this == NO_CREATE_COOKING) {
            JsonObject o = new JsonObject();
            o.addProperty("type", "factoriomon:cooking_mode");
            o.addProperty("mode", "create");
            list.add(this == NO_CREATE_COOKING ? not(o) : o);
            return list;
        }
        if (this == STARTER_BALL) {
            list.add(config(COBBLEMON_CRAFTING.flag));
            list.add(config(flag));
            return list;
        }
        if (modId == null) {
            list.add(negated ? not(config(flag)) : config(flag));
            return list;
        }
        if (!negated) {
            list.add(modLoaded(modId));
            list.add(config(flag));
        } else {
            JsonArray both = new JsonArray();
            both.add(modLoaded(modId));
            both.add(config(flag));
            JsonObject and = new JsonObject();
            and.addProperty("type", "neoforge:and");
            and.add("values", both);
            list.add(not(and));
        }
        return list;
    }

    /** The other half of a pair, or {@code null}. */
    public Cond opposite() {
        return switch (this) {
            case NEW_AGE -> NO_NEW_AGE;
            case NO_NEW_AGE -> NEW_AGE;
            default -> null;
        };
    }

    /** Suffix of the recipe id of a pair half: {@code with_new_age}, {@code no_new_age}, … */
    public String suffix() {
        return switch (this) {
            case NEW_AGE -> "with_new_age";
            case NO_NEW_AGE -> "no_new_age";
            case DRAGONS_PLUS -> "with_dragons_plus";
            case DRAGONS_PLUS_ENDING -> "with_dragons_plus_ending";
            case NO_DRAGONS_PLUS_ENDING -> "no_dragons_plus_ending";
            case DRAGONS_PLUS_COLORING -> "with_dragons_plus_coloring";
            case SLICE_AND_DICE -> "slice_and_dice";
            case BOTTLE_CAPS -> "bottle_caps";
            case BOTTLE_CAPS_REMINT -> "bottle_caps_remint";
            case BOTTLE_CAPS_SILVER -> "bottle_caps_silver";
            case RAID_DENS -> "raid_dens";
            case FORM_LINE -> "form_line";
            case TERA_RECYCLING -> "tera_recycling";
            case EVOLUTION_STONES -> "evolution_stones";
            case CREATE_MACHINES -> "create_machines";
            case COBBLEMON_CRAFTING -> "cobblemon_crafting";
            case STARTER_BALL -> "starter_ball";
            case RAW_APRICORN_CUTTING -> "raw_apricorns";
            case CREATE_COOKING -> "create_cooking";
            case NO_CREATE_COOKING -> "no_create_cooking";
            case HELD_CREATE -> "held_create";
            case HELD_VANILLA -> "held_vanilla";
            case MEGA_SHOWDOWN -> "with_mega_showdown";
            case ZAMEGA -> "with_zamega";
        };
    }

    public boolean test(Scenario s) {
        boolean on = switch (this) {
            case NEW_AGE, NO_NEW_AGE -> s.newAge();
            case DRAGONS_PLUS -> s.dragonsPlus();
            case DRAGONS_PLUS_ENDING, NO_DRAGONS_PLUS_ENDING -> s.dragonsPlusEnding();
            case DRAGONS_PLUS_COLORING -> s.dragonsPlusColoring();
            case SLICE_AND_DICE -> s.sliceAndDice();
            case BOTTLE_CAPS -> s.bottleCaps();
            case BOTTLE_CAPS_REMINT -> s.bottleCapsRemint();
            case BOTTLE_CAPS_SILVER -> s.bottleCapsSilver();
            case RAID_DENS -> s.raidDens();
            case TERA_RECYCLING -> s.teraRecycling();
            case EVOLUTION_STONES -> s.evolutionStones();
            case CREATE_MACHINES -> s.createMachines();
            case COBBLEMON_CRAFTING -> s.disableCobblemonCrafting();
            case STARTER_BALL -> s.disableCobblemonCrafting() && s.starterBall();
            case RAW_APRICORN_CUTTING -> s.cutRawApricorns();
            case CREATE_COOKING, NO_CREATE_COOKING -> s.createCooking();
            case HELD_CREATE, HELD_VANILLA -> s.heldItemCreate();
            case MEGA_SHOWDOWN, FORM_LINE -> s.megaShowdown(); // nothing of ours needs a form item, so the flag needs no scenario
            case ZAMEGA -> s.zamega();
        };
        return negated != on;
    }

    /**
     * Which optional mods are present with their flags on, the Cobblemon crafting flag, the raw apricorn flag, the
     * cooking mode (CREATE or POT), the held item mode (CREATE or VANILLA) and Mega Showdown (0.5.0). The
     * {@code factoriomon} flags and mod presence are folded together: "mod present but flag off" behaves as "mod
     * missing".
     */
    public record Scenario(boolean newAge, boolean dragonsPlus, boolean disableCobblemonCrafting, boolean cutRawApricorns,
                           boolean createCooking, boolean heldItemCreate, boolean megaShowdown, boolean zamega,
                           boolean dragonsPlusEnding, boolean evolutionStones, boolean createMachines,
                           boolean dragonsPlusColoring, boolean sliceAndDice, boolean bottleCaps, boolean bottleCapsRemint,
                           boolean teraRecycling, boolean bottleCapsSilver, boolean starterBall, boolean raidDens) {
        /** Without a word on the raid line (1.3.0): off. */
        public Scenario(boolean newAge, boolean dragonsPlus, boolean disableCobblemonCrafting, boolean cutRawApricorns,
                        boolean createCooking, boolean heldItemCreate, boolean megaShowdown, boolean zamega,
                        boolean dragonsPlusEnding, boolean evolutionStones, boolean createMachines,
                        boolean dragonsPlusColoring, boolean sliceAndDice, boolean bottleCaps, boolean bottleCapsRemint,
                        boolean teraRecycling, boolean bottleCapsSilver, boolean starterBall) {
            this(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown,
                    zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps,
                    bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, false);
        }

        /** Without a word on the starter Poké Ball (1.1.0): on, its default. */
        public Scenario(boolean newAge, boolean dragonsPlus, boolean disableCobblemonCrafting, boolean cutRawApricorns,
                        boolean createCooking, boolean heldItemCreate, boolean megaShowdown, boolean zamega,
                        boolean dragonsPlusEnding, boolean evolutionStones, boolean createMachines,
                        boolean dragonsPlusColoring, boolean sliceAndDice, boolean bottleCaps, boolean bottleCapsRemint,
                        boolean teraRecycling, boolean bottleCapsSilver) {
            this(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown,
                    zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps,
                    bottleCapsRemint, teraRecycling, bottleCapsSilver, true);
        }

        /** Without a word on the silver caps flag (final balance): off. */
        public Scenario(boolean newAge, boolean dragonsPlus, boolean disableCobblemonCrafting, boolean cutRawApricorns,
                        boolean createCooking, boolean heldItemCreate, boolean megaShowdown, boolean zamega,
                        boolean dragonsPlusEnding, boolean evolutionStones, boolean createMachines,
                        boolean dragonsPlusColoring, boolean sliceAndDice, boolean bottleCaps, boolean bottleCapsRemint,
                        boolean teraRecycling) {
            this(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown,
                    zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps,
                    bottleCapsRemint, teraRecycling, false);
        }

        /** Without a word on the four compatibility flags of phase 5 (0.9.0): off. */
        public Scenario(boolean newAge, boolean dragonsPlus, boolean disableCobblemonCrafting, boolean cutRawApricorns,
                        boolean createCooking, boolean heldItemCreate, boolean megaShowdown, boolean zamega,
                        boolean dragonsPlusEnding, boolean evolutionStones, boolean createMachines,
                        boolean dragonsPlusColoring) {
            this(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown,
                    zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, false, false, false, false);
        }

        /** Without a word on the coloring flag (0.9.0): it follows {@code dragonsPlus}. */
        public Scenario(boolean newAge, boolean dragonsPlus, boolean disableCobblemonCrafting, boolean cutRawApricorns,
                        boolean createCooking, boolean heldItemCreate, boolean megaShowdown, boolean zamega,
                        boolean dragonsPlusEnding, boolean evolutionStones, boolean createMachines) {
            this(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown,
                    zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlus);
        }

        /** Without a word on the ending flag (0.8.0): it follows {@code dragonsPlus}; the stones and machines are off. */
        public Scenario(boolean newAge, boolean dragonsPlus, boolean disableCobblemonCrafting, boolean cutRawApricorns,
                        boolean createCooking, boolean heldItemCreate, boolean megaShowdown, boolean zamega) {
            this(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown,
                    zamega, dragonsPlus, false, false);
        }

        /** Without a word on the stones and machines (off). */
        public Scenario(boolean newAge, boolean dragonsPlus, boolean disableCobblemonCrafting, boolean cutRawApricorns,
                        boolean createCooking, boolean heldItemCreate, boolean megaShowdown, boolean zamega,
                        boolean dragonsPlusEnding) {
            this(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown,
                    zamega, dragonsPlusEnding, false, false);
        }

        /** Without a word on zamega: it is there with Mega Showdown (the static scenarios; zamega needs Mega Showdown). */
        public Scenario(boolean newAge, boolean dragonsPlus, boolean disableCobblemonCrafting, boolean cutRawApricorns,
                        boolean createCooking, boolean heldItemCreate, boolean megaShowdown) {
            this(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown,
                    megaShowdown);
        }

        public static final Scenario NO_MODS = new Scenario(false, false, true, true, false, false, false);
        public static final Scenario ALL_MODS = new Scenario(true, true, true, true, false, false, true);

        /**
         * All 2048 combinations (0.9.0: the Dragons Plus coloring flag doubled the 1024 of 0.8.0): the 8 of the three optional mods (New Age, Dragons Plus, Mega Showdown), each with both
         * values of the four recipe switches, and, each on its own, the Dragons Plus ending flag (0.8.0: with the mod
         * present, freezing and ending are independent), the evolution stone flag, the Create machines flag and the
         * Dragons Plus coloring flag (0.9.0). The raid line (1.3.0) goes along with the raw apricorn flag: nothing links the two.
         */
        public static List<Scenario> all() {
            List<Scenario> list = new java.util.ArrayList<>();
            for (int i = 0; i < 4096; i++) {
                boolean mega = (i & 64) != 0;
                list.add(new Scenario((i & 1) != 0, (i & 2) != 0, (i & 4) != 0, (i & 8) != 0, (i & 16) != 0,
                        (i & 32) != 0, mega, mega, (i & 128) != 0, (i & 256) != 0, (i & 512) != 0, (i & 1024) != 0, false, (i & 2048) != 0, false, false).withRaidDens((i & 8) != 0));
            }
            return list;
        }

        /**
         * The independent compatibility flags (0.9.0, phase 5): the 16 combinations of Slice & Dice, the Bottle Caps remint, the silver caps and Tera
         * recycling, each on the scenario with no optional mod and on the one with all of them.
         */
        public static List<Scenario> compat() {
            List<Scenario> list = new java.util.ArrayList<>();
            for (Scenario base : List.of(NO_MODS, ALL_MODS)) {
                for (int i = 0; i < 16; i++) {
                    list.add(base.withSliceAndDice((i & 1) != 0).withBottleCapsRemint((i & 2) != 0).withTeraRecycling((i & 4) != 0)
                            .withBottleCapsSilver((i & 8) != 0).withBottleCaps(base.newAge()));
                }
            }
            return list;
        }

        public Scenario withCreateCooking(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, on, heldItemCreate, megaShowdown, zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps, bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, raidDens);
        }

        public Scenario withHeldItemCreate(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, on, megaShowdown, zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps, bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, raidDens);
        }

        public Scenario withMegaShowdown(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, on, on, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps, bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, raidDens);
        }

        public Scenario withZamega(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown, on, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps, bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, raidDens);
        }

        public Scenario withDragonsPlusEnding(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown, zamega, on, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps, bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, raidDens);
        }

        public Scenario withEvolutionStones(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown, zamega, dragonsPlusEnding, on, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps, bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, raidDens);
        }

        public Scenario withCreateMachines(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown, zamega, dragonsPlusEnding, evolutionStones, on, dragonsPlusColoring, sliceAndDice, bottleCaps, bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, raidDens);
        }

        public Scenario withDragonsPlusColoring(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown, zamega, dragonsPlusEnding, evolutionStones, createMachines, on, sliceAndDice, bottleCaps, bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, raidDens);
        }

        public Scenario withSliceAndDice(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown, zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, on, bottleCaps, bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, raidDens);
        }

        public Scenario withBottleCaps(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown, zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, on, bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, raidDens);
        }

        public Scenario withBottleCapsRemint(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown, zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps, on, teraRecycling, bottleCapsSilver, starterBall, raidDens);
        }

        public Scenario withBottleCapsSilver(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown, zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps, bottleCapsRemint, teraRecycling, on, starterBall);
        }

        public Scenario withRaidDens(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown, zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps, bottleCapsRemint, teraRecycling, bottleCapsSilver, starterBall, on);
        }

        public Scenario withTeraRecycling(boolean on) {
            return new Scenario(newAge, dragonsPlus, disableCobblemonCrafting, cutRawApricorns, createCooking, heldItemCreate, megaShowdown, zamega, dragonsPlusEnding, evolutionStones, createMachines, dragonsPlusColoring, sliceAndDice, bottleCaps, bottleCapsRemint, on, bottleCapsSilver, starterBall, raidDens);
        }

        public Predicate<List<Cond>> active() {
            return conds -> conds.stream().allMatch(c -> c.test(this));
        }
    }

    private static JsonObject modLoaded(String modId) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "neoforge:mod_loaded");
        o.addProperty("modid", modId);
        return o;
    }

    private static JsonObject config(String flag) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "factoriomon:config");
        o.addProperty("flag", flag);
        return o;
    }

    private static JsonObject not(JsonObject value) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "neoforge:not");
        o.add("value", value);
        return o;
    }
}
