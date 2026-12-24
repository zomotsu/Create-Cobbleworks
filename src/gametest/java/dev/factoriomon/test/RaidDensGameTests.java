package dev.factoriomon.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler.GroupedItems;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import dev.factoriomon.compat.RemovalRules;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.registry.FmItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.3.0: the raid line with the real Cobblemon Raid Dens (the cheers are walked by {@code RecipeGameTests}). Runs with
 * {@code -Pdev_raid_dens_jars=<paths>}, with and without {@code -Pdev_with_new_age=true}; without the mod the tests pass at once.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class RaidDensGameTests {
    private RaidDensGameTests() {
    }

    private static boolean off(GameTestHelper h) {
        if (ModList.get().isLoaded("cobblemonraiddens") && FmConfig.on(FmConfig.COMMON.raidDensLine)) {
            return false;
        }
        h.succeed();
        return true;
    }

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow());
    }

    private static Recipe<?> recipe(GameTestHelper h, String id) {
        return h.getLevel().getRecipeManager().byKey(ResourceLocation.parse(id)).map(RecipeHolder::value).orElse(null);
    }

    /** A Wishing Piece as Raid Dens itself would make it for these stars. */
    private static ItemStack better(GameTestHelper h) {
        String id = "factoriomon:raid_dens/wishing_piece_3_7/" + (RecipeGameTests.scenario().newAge() ? "with_new_age" : "no_new_age");
        return recipe(h, id).getResultItem(h.getLevel().registryAccess()).copy();
    }

    private static String tiers(ItemStack piece) {
        return piece.getComponentsPatch().toString();
    }

    @GameTest(template = "empty")
    public static void craftingTableKeepsOnlyTheSimplePieces(GameTestHelper h) {
        if (off(h)) {
            return;
        }
        RemovalRules.WISHING_PIECES.forEach(id -> h.assertTrue(recipe(h, id) == null, id + " is still on the crafting table"));
        for (String stars : List.of("1_2", "1_4", "1_7")) {
            h.assertTrue(recipe(h, "cobblemonraiddens:wishing_piece/wishing_piece_" + stars) != null, "no simple piece " + stars);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void mechanicalCrafterMakesTheBetterPiece(GameTestHelper h) {
        if (off(h)) {
            return;
        }
        ItemStack s = new ItemStack(Items.COBBLESTONE), r = FmItems.CHARGED_RAIDITE.asStack(), none = ItemStack.EMPTY;
        ItemStack gem = RecipeGameTests.scenario().newAge() ? item("create_new_age:overcharged_diamond") : new ItemStack(Items.DIAMOND_BLOCK);
        ItemStack[][] rows = {{s, r, s}, {r, gem, r}, {s, r, s}, {none, item("create:precision_mechanism"), none}};
        ItemStack made = craft(h, rows);
        h.assertTrue(made != null, "the crafter finds no recipe");
        h.assertTrue(made.is(item("cobblemonraiddens:wishing_piece").getItem()) && tiers(made).contains("TIER_THREE"), "made " + made + " " + tiers(made));
        rows[1][1] = new ItemStack(Items.DIAMOND);
        h.assertTrue(craft(h, rows) == null, "a plain diamond is enough");
        h.succeed();
    }

    /** As the Mechanical Crafters look it up; rows from the top. */
    private static ItemStack craft(GameTestHelper h, ItemStack[][] rows) {
        ListTag grid = new ListTag();
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length; x++) {
                CompoundTag cell = new CompoundTag();
                cell.putInt("x", x);
                cell.putInt("y", rows.length - 1 - y);
                cell.put("item", rows[y][x].saveOptional(h.getLevel().registryAccess()));
                grid.add(cell);
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.put("Grid", grid);
        return RecipeGridHandler.tryToApplyRecipe(h.getLevel(), GroupedItems.read(tag, h.getLevel().registryAccess()));
    }

    /** Needs superheat, and an upgraded piece: a simple one does not pass for it. */
    @GameTest(template = "empty")
    public static void mixerMakesTheBestPiece(GameTestHelper h) {
        if (off(h)) {
            return;
        }
        Recipe<?> best = recipe(h, "factoriomon:raid_dens/wishing_piece_5_7");
        h.assertTrue(best instanceof BasinRecipe, "recipe " + best);
        BlockPos pos = new BlockPos(1, 2, 1);
        List<String> wrong = new ArrayList<>();
        for (HeatLevel heat : List.of(HeatLevel.KINDLED, HeatLevel.SEETHING)) {
            for (ItemStack piece : List.of(item("cobblemonraiddens:wishing_piece"), better(h))) {
                h.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
                h.setBlock(pos.below(), AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, heat));
                h.setBlock(pos, AllBlocks.BASIN.getDefaultState());
                BasinBlockEntity basin = (BasinBlockEntity) h.getBlockEntity(pos);
                int slot = 0;
                for (ItemStack in : List.of(piece.copy(), new ItemStack(Items.NETHER_STAR), FmItems.ELITE_ALLOY.asStack(), FmItems.CHARGED_RAIDITE.asStack(2))) {
                    basin.getInputInventory().setStackInSlot(slot++, in);
                }
                boolean expected = heat == HeatLevel.SEETHING && tiers(piece).contains("TIER_THREE");
                if (BasinRecipe.match(basin, best) != expected) {
                    wrong.add(heat + " with " + tiers(piece) + ", expected " + expected);
                }
            }
        }
        h.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
        h.assertTrue(wrong.isEmpty(), wrong.toString());
        ItemStack out = ((BasinRecipe) best).getRollableResultsAsItemStacks().getFirst();
        h.assertTrue(out.getCount() == 1 && tiers(out).contains("TIER_FIVE"), "makes " + out + " " + tiers(out));
        h.succeed();
    }
}
