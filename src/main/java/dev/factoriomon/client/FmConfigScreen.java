package dev.factoriomon.client;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import dev.factoriomon.config.FmConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec.Range;
import net.neoforged.neoforge.common.ModConfigSpec.RestartType;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** The settings of Cobbleworks in the look of {@link RowsScreen}; options of mods that are not installed are grey. */
public final class FmConfigScreen extends RowsScreen {
    private static final String KEY = "factoriomon.configuration.";
    /** Icons of the first page: recipes and automation, the map of the radar, machines and Pokémon. */
    static final List<String> PAGES = List.of("factoriomon:copper_ball_mechanism", "factoriomon:pokemon_radar", "factoriomon:ball_calibrator");
    /** The item before each option or section. */
    public static final Map<String, String> ICONS = Map.<String, String>ofEntries(
            Map.entry("recipes", "minecraft:crafting_table"),
            Map.entry("recipes.disableCobblemonBallCrafting", "cobblemon:ultra_ball"),
            Map.entry("recipes.starterPokeBall", "cobblemon:poke_ball"),
            Map.entry("recipes.cutRawApricorns", "cobblemon:red_apricorn"),
            Map.entry("recipes.cookingMode", "cobblemon:potion"),
            Map.entry("recipes.heldItemMode", "cobblemon:leftovers"),
            Map.entry("recipes.createMachines", "cobblemon:pc"),
            Map.entry("recipes.evolutionStones", "cobblemon:fire_stone"),
            Map.entry("recipes.useNewAge", "factoriomon:power_core"),
            Map.entry("recipes.useDragonsPlusFreezing", "factoriomon:dive_ball_lid"),
            Map.entry("recipes.useDragonsPlusEnding", "minecraft:dragon_breath"),
            Map.entry("recipes.useDragonsPlusColoring", "cobblemon:red_card"),
            Map.entry("recipes.sliceAndDiceCutting", "factoriomon:red_ball_lid"),
            Map.entry("recipes.replaceAbilityPatchRecipe", "cobblemon:ability_patch"),
            Map.entry("recipes.teraShardRecycling", "minecraft:amethyst_shard"),
            Map.entry("recipes.formLine", "factoriomon:energized_mega_core"),
            Map.entry("recipes.bottleCapsGolden", "factoriomon:dormant_golden_cap"),
            Map.entry("recipes.bottleCapsSilver", "factoriomon:stamped_iron_blank"),
            Map.entry("recipes.bottleCapsRemint", "minecraft:iron_nugget"),
            Map.entry("recipes.raidDensLine", "minecraft:amethyst_cluster"),
            Map.entry("automation", "create:cogwheel"),
            Map.entry("automation.harvestApricorns", "cobblemon:red_apricorn"),
            Map.entry("automation.keepApricornLeaves", "cobblemon:apricorn_leaves"),
            Map.entry("automation.harvestBerries", "cobblemon:oran_berry"),
            Map.entry("automation.harvestHeartyGrains", "cobblemon:hearty_grains"),
            Map.entry("automation.harvestRevivalHerbs", "cobblemon:revival_herb"),
            Map.entry("automation.harvestTumblestone", "cobblemon:tumblestone"),
            Map.entry("automation.gildedChests", "cobblemon:gilded_chest"),
            Map.entry("automation.campfirePots", "cobblemon:campfire_pot_red"),
            Map.entry("automation.fossilMachines", "cobblemon:helix_fossil"),
            Map.entry("automation.displayCases", "cobblemon:display_case"),
            Map.entry("automation.tmMachines", "cobblemon:tm_machine"),
            Map.entry("automation.restorationTankSlurry", "factoriomon:organic_slurry_bucket"),
            Map.entry("automation.healingMachinePower", "cobblemon:healing_machine"),
            Map.entry("automation.restorationTankPower", "cobblemon:restoration_tank"),
            Map.entry("automation.healingMachineRequiresWrench", "create:wrench"),
            Map.entry("automation.cobblemonDisplaySources", "create:display_link"),
            Map.entry("hints", "minecraft:writable_book"),
            Map.entry("hints.nextStep", "factoriomon:unfinished_mechanism"),
            Map.entry("calibrator", "factoriomon:ball_calibrator"),
            Map.entry("radar", "factoriomon:pokemon_radar"),
            Map.entry("radarMapRange", "minecraft:filled_map"),
            Map.entry("radar.enabled", "factoriomon:pokemon_radar"),
            Map.entry("calibrator.stressLight", "create:cogwheel"),
            Map.entry("calibrator.stressHeavy", "create:large_cogwheel"),
            Map.entry("calibrator.timeMultiplier", "minecraft:clock"),
            Map.entry("calibrator.enamelPerBall", "factoriomon:boiled_enamel_bucket"),
            Map.entry("calibrator.copper", "cobblemon:poke_ball"),
            Map.entry("calibrator.copperFine", "cobblemon:great_ball"),
            Map.entry("calibrator.high", "cobblemon:ultra_ball"),
            Map.entry("calibrator.highOvercharged", "cobblemon:quick_ball"),
            Map.entry("calibrator.highStrict", "cobblemon:master_ball"),
            Map.entry("calibrator.low", "cobblemon:ancient_poke_ball"),
            Map.entry("scrap", "factoriomon:deformed_copper_casing"),
            Map.entry("scrap.enabled", "factoriomon:deformed_iron_casing"),
            Map.entry("scrap.multiplier", "factoriomon:deformed_brass_casing"),
            Map.entry("yield", "cobblemon:premier_ball"),
            Map.entry("yield.scale", "cobblemon:poke_ball"),
            Map.entry("yield.levers", "factoriomon:precision_calibration_die"),
            Map.entry("apothecaryVat", "factoriomon:apothecary_vat"),
            Map.entry("apothecaryVat.powerSource", "create:blaze_burner"),
            Map.entry("apothecaryVat.timeMultiplier", "minecraft:clock"),
            Map.entry("healingMachine", "cobblemon:healing_machine"),
            Map.entry("healingMachine.emergencySeconds", "minecraft:clock"),
            Map.entry("healingMachine.poweredSeconds", "minecraft:clock"),
            Map.entry("restorationTank", "cobblemon:restoration_tank"),
            Map.entry("restorationTank.slurryPerPoint", "factoriomon:organic_slurry_bucket"),
            Map.entry("restorationTank.maxSpeedup", "minecraft:clock"),
            Map.entry("workers", "factoriomon:poke_treadmill"),
            Map.entry("workers.enabled", "factoriomon:poke_dynamo"),
            Map.entry("workers.visible", "minecraft:ender_eye"),
            Map.entry("workers.workWhenOwnerOffline", "minecraft:red_bed"),
            Map.entry("workers.maxPerDynamo", "cobblemon:poke_ball"),
            Map.entry("workers.suPerLevel", "cobblemon:exp_candy_m"),
            Map.entry("workers.teamworkMultiplier", "cobblemon:destiny_knot"),
            Map.entry("workers.hungryMultiplier", "minecraft:bowl"),
            Map.entry("workers.berryMinutes", "cobblemon:oran_berry"),
            Map.entry("workers.favouriteMultiplier", "cobblemon:sitrus_berry"),
            Map.entry("workers.hearthNeedsBurner", "create:blaze_burner"),
            Map.entry("workers.heatPower", "factoriomon:poke_hearth"),
            Map.entry("workers.superheatPower", "factoriomon:poke_hearth"),
            Map.entry("workers.waterPower", "factoriomon:poke_spring"),
            Map.entry("workers.icePower", "factoriomon:poke_freezer"),
            Map.entry("workers.energyPower", "factoriomon:poke_generator"),
            Map.entry("workers.treadmillMaxWidth", "factoriomon:poke_treadmill"));

    public FmConfigScreen(Screen parent, ModConfig.Type type, ModConfig config, Component title) {
        super(parent, type, config, title);
    }

    private FmConfigScreen(Context parentContext, Screen parent, Map<String, Object> valueSpecs, String key,
                           Set<? extends UnmodifiableConfig.Entry> entries, Component title) {
        super(parentContext, parent, valueSpecs, key, entries, title);
    }

    @Override
    protected RowsScreen section(Map<String, Object> valueSpecs, String key, Set<? extends UnmodifiableConfig.Entry> entries, Component title) {
        return new FmConfigScreen(context, this, valueSpecs, key, entries, title);
    }

    /** Options that repeat (speeds of each ball, tiers, energy) share an icon. */
    public static String iconOf(String path) {
        String icon = ICONS.get(path);
        if (icon != null) {
            return icon;
        }
        String leaf = path.substring(path.lastIndexOf('.') + 1);
        return switch (leaf) {
            case "min", "max" -> "create:large_cogwheel";
            case "exactMin", "exactMax" -> "create:speedometer";
            default -> "minecraft:redstone";
        };
    }

    @Override
    protected SidePanel panel() {
        return new WorkPanel(title, Component.translatable(text("panel")));
    }

    @Override
    protected String icon(String path) {
        return iconOf(path);
    }

    @Override
    protected String heading(String path) {
        return FmConfig.HEADINGS.get(path);
    }

    private static boolean isMissing(String path) {
        String mod = FmConfig.NEEDS.get(path);
        return mod != null && !ModList.get().isLoaded(mod);
    }

    @Override
    protected Component blocked(String path) {
        return isMissing(path) ? Component.translatable(KEY + "blocked", FmConfig.modName(FmConfig.NEEDS.get(path))).withStyle(ChatFormatting.RED) : null;
    }

    private boolean isRecipe() {
        return !context.keylist().isEmpty() && context.keylist().getFirst().equals("recipes");
    }

    @Override
    protected Component getTooltipComponent(String key, Range<?> range) {
        MutableComponent text = Component.empty().append(super.getTooltipComponent(key, range));
        if (getValueSpec(key) == null) {
            return text;
        }
        if (isRecipe()) {
            text.append("\n").append(Component.translatable(KEY + "reenter").withStyle(ChatFormatting.GRAY));
        }
        String path = path(key);
        if (isMissing(path)) {
            text.append("\n").append(Component.translatable(KEY + "needs", FmConfig.modName(FmConfig.NEEDS.get(path))).withStyle(ChatFormatting.RED));
        }
        return text;
    }

    /** Recipes load with the world. The world of somebody else's server does not read this file at all. */
    @Override
    protected void onChanged(String key) {
        super.onChanged(key);
        if (isRecipe() && minecraft != null && minecraft.hasSingleplayerServer()) {
            needsRestart = needsRestart.with(RestartType.WORLD);
        }
    }
}
