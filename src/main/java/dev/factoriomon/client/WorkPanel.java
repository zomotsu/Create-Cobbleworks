package dev.factoriomon.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The panel of Cobbleworks: a little scheme shows what the option does with its present value. Client only. */
final class WorkPanel extends SidePanel {
    /**
     * "what goes in > what comes out" for an option. One entry for a switch is its "on"; off, the arrow is crossed out
     * unless there is an entry of its own ({@code #off}). A choice has an entry for each value.
     */
    public static final Map<String, String> SCHEMES = Map.<String, String>ofEntries(
            Map.entry("recipes.disableCobblemonBallCrafting", "factoriomon:ball_calibrator > cobblemon:ultra_ball"),
            Map.entry("recipes.disableCobblemonBallCrafting#off", "factoriomon:ball_calibrator minecraft:crafting_table > cobblemon:ultra_ball"),
            Map.entry("recipes.starterPokeBall", "cobblemon:red_apricorn minecraft:copper_ingot minecraft:crafting_table > cobblemon:poke_ball"),
            Map.entry("recipes.cutRawApricorns", "cobblemon:red_apricorn create:mechanical_saw > factoriomon:red_ball_lid"),
            Map.entry("recipes.cookingMode#pot", "cobblemon:campfire_pot_red > cobblemon:potion"),
            Map.entry("recipes.cookingMode#create", "create:mechanical_mixer > cobblemon:potion"),
            Map.entry("recipes.heldItemMode#vanilla", "minecraft:crafting_table > cobblemon:leftovers"),
            Map.entry("recipes.heldItemMode#create", "create:deployer > cobblemon:leftovers"),
            Map.entry("recipes.createMachines", "create:basin create:mechanical_press > cobblemon:pc"),
            Map.entry("recipes.createMachines#off", "minecraft:crafting_table > cobblemon:pc"),
            Map.entry("recipes.evolutionStones", "cobblemon:fire_stone_ore create:crushing_wheel > cobblemon:fire_stone"),
            Map.entry("recipes.replaceAbilityPatchRecipe", "factoriomon:apothecary_vat > cobblemon:ability_patch"),
            Map.entry("recipes.replaceAbilityPatchRecipe#off", "minecraft:crafting_table > cobblemon:ability_patch"),
            Map.entry("recipes.useDragonsPlusColoring", "minecraft:paper create:encased_fan > cobblemon:red_card"),
            Map.entry("recipes.useDragonsPlusFreezing", "create:encased_fan > factoriomon:dive_ball_lid"),
            Map.entry("automation.harvestApricorns", "create:mechanical_harvester > cobblemon:red_apricorn"),
            Map.entry("automation.harvestBerries", "create:mechanical_harvester > cobblemon:oran_berry"),
            Map.entry("automation.harvestHeartyGrains", "create:mechanical_harvester > cobblemon:hearty_grains"),
            Map.entry("automation.harvestRevivalHerbs", "create:mechanical_harvester > cobblemon:revival_herb"),
            Map.entry("automation.harvestTumblestone", "create:mechanical_harvester > cobblemon:tumblestone"),
            Map.entry("automation.gildedChests", "create:mechanical_arm > cobblemon:gilded_chest"),
            Map.entry("automation.campfirePots", "create:brass_funnel > cobblemon:campfire_pot_red"),
            Map.entry("automation.fossilMachines", "cobblemon:helix_fossil create:brass_funnel > cobblemon:fossil_analyzer"),
            Map.entry("automation.displayCases", "create:brass_funnel > cobblemon:display_case"),
            Map.entry("automation.tmMachines", "create:mechanical_arm > cobblemon:tm_machine"),
            Map.entry("automation.restorationTankSlurry", "factoriomon:organic_slurry_bucket create:fluid_pipe > cobblemon:restoration_tank"),
            Map.entry("automation.restorationTankPower", "factoriomon:poke_generator > cobblemon:restoration_tank"),
            Map.entry("automation.healingMachinePower", "factoriomon:poke_generator > cobblemon:healing_machine"),
            Map.entry("automation.healingMachineRequiresWrench", "create:wrench > cobblemon:healing_machine"),
            Map.entry("automation.healingMachineRequiresWrench#off", "minecraft:iron_pickaxe > cobblemon:healing_machine"),
            Map.entry("automation.cobblemonDisplaySources", "cobblemon:healing_machine create:display_link > create:display_board"),
            Map.entry("scrap.enabled", "factoriomon:ball_calibrator > factoriomon:deformed_iron_casing"),
            Map.entry("workers.enabled", "cobblemon:pasture factoriomon:poke_treadmill > create:cogwheel"),
            Map.entry("workers.hearthNeedsBurner", "create:blaze_burner factoriomon:poke_hearth > create:steam_engine"),
            Map.entry("workers.hearthNeedsBurner#off", "factoriomon:poke_hearth > create:steam_engine"),
            Map.entry("workers.heatPower", "cobblemon:pasture factoriomon:poke_hearth > create:basin"),
            Map.entry("workers.superheatPower", "cobblemon:pasture factoriomon:poke_hearth > create:blaze_burner"),
            Map.entry("workers.waterPower", "cobblemon:pasture factoriomon:poke_spring > minecraft:water_bucket"),
            Map.entry("workers.icePower", "cobblemon:pasture factoriomon:poke_freezer > minecraft:ice"),
            Map.entry("workers.energyPower", "cobblemon:pasture factoriomon:poke_generator > minecraft:redstone"),
            Map.entry("workers.berryMinutes", "cobblemon:oran_berry > cobblemon:pasture"),
            Map.entry("calibrator.enamelPerBall", "factoriomon:boiled_enamel_bucket factoriomon:ball_calibrator > cobblemon:ultra_ball"),
            Map.entry("yield.scale", "factoriomon:ball_calibrator > cobblemon:poke_ball"),
            Map.entry("yield.levers", "factoriomon:precision_calibration_die factoriomon:ball_calibrator > cobblemon:ultra_ball"),
            Map.entry("restorationTank.slurryPerPoint", "factoriomon:organic_slurry_bucket > cobblemon:restoration_tank"));

    private static final int WORKS = 0xFF9BEA8F;
    private static final int CROSS = 0xFFFF6B5E;

    private final Map<String, List<List<ItemStack>>> stacks = new HashMap<>();

    WorkPanel(Component title, Component nothing) {
        super(title, nothing);
    }

    @Override
    protected int picture(GuiGraphics g, SettingsList.Label row, int x, int y, int width, int room) {
        Object value = row.value.get();
        boolean off = Boolean.FALSE.equals(value);
        String of = row.path + (off ? "#off" : value instanceof Enum<?> choice ? "#" + choice.name().toLowerCase(java.util.Locale.ROOT) : "");
        String scheme = SCHEMES.get(of);
        boolean crossed = scheme == null && off;
        if (scheme == null) {
            scheme = SCHEMES.get(row.path);
        }
        int height = pictureHeight(room);
        if (scheme == null || height == 0) {
            return super.picture(g, row, x, y, width, room);
        }
        backdrop(g, x, y, width, height);
        List<List<ItemStack>> sides = stacks.computeIfAbsent(scheme, WorkPanel::read);
        int items = sides.get(0).size() + sides.get(1).size();
        // The arrow is as wide as an item and a half.
        float scale = Math.min(2F, Math.min((width - 12) / (18F * items + 26F), (height - 8) / 18F));
        float step = 18F * scale;
        float at = x + (width - step * items - 26F * scale) / 2F + step / 2F;
        float middle = y + height / 2F;
        for (ItemStack stack : sides.get(0)) {
            item(g, stack, at, middle, scale);
            at += step;
        }
        arrow(g, at - step / 2F + 4F * scale, middle, scale, crossed);
        at += 26F * scale;
        for (ItemStack stack : sides.get(1)) {
            item(g, stack, at, middle, scale);
            at += step;
        }
        return height;
    }

    private static List<List<ItemStack>> read(String scheme) {
        List<List<ItemStack>> sides = new ArrayList<>();
        for (String side : scheme.split(" > ")) {
            sides.add(java.util.Arrays.stream(side.split(" ")).map(RowsScreen::item).toList());
        }
        return sides;
    }

    /** 18 by 10 units, from its left end. */
    private static void arrow(GuiGraphics g, float x, float middle, float scale, boolean crossed) {
        g.pose().pushPose();
        g.pose().translate(x, middle, 0F);
        g.pose().scale(scale, scale, 1F);
        int color = crossed ? 0xFF8A8A8A : WORKS;
        g.fill(0, -1, 13, 1, color);
        for (int i = 0; i < 5; i++) {
            g.fill(12 + i, i - 5, 13 + i, 5 - i, color);
        }
        if (crossed) {
            // Above the items, which are drawn in depth.
            g.pose().translate(0F, 0F, 200F);
            for (int i = -5; i < 5; i++) {
                g.fill(8 + i, i, 10 + i, i + 1, CROSS);
                g.fill(7 - i, i, 9 - i, i + 1, CROSS);
            }
        }
        g.pose().popPose();
    }
}
