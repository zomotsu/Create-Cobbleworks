package dev.factoriomon.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.config.HeldItemMode;
import dev.factoriomon.helditems.HeldItemIds;
import dev.factoriomon.helditems.HeldItemRecipes;
import dev.factoriomon.registry.FmItems;
import dev.factoriomon.registry.FmTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * The held item mode of 0.5.0 (DESIGN.md 18) inside a running server. Each test checks the mode this run was started
 * with: run with {@code heldItemMode = "VANILLA"} (the default) and with {@code "CREATE"} in
 * {@code run-gametest/config/factoriomon-common.toml}.
 * <p>
 * The test datapack adds {@code minecraft:structure_void} to the exchange tag and three recipes of the tagged
 * Metronome: an exchange (structure void alone, stays), a crafting table recipe (structure void and barrier, goes in
 * CREATE) and a Mechanical Crafter recipe (barrier, stays).
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class HeldItemGameTests {
    /** Cobblemon 1.8.4's recipes of a crafting table, smithing table or brewing stand type that make a tagged item. */
    private static final int COBBLEMON_REMOVED = 82;
    /** Mega Showdown 1.4's (crafting and smithing; the three ATM exchanges are not in the dev run). */
    private static final int MEGA_SHOWDOWN_REMOVED = 16 + 104 + 52 + 17; // 17 form items (1.3.0)
    // // + 86 stones, 17 accessories, the Omni Ring (part 2); + 15 Z-Rings, 35 Z-Crystals, Tera Orb, Dynamax Band (0.6.2)
    /** The test datapack's crafting table Metronome. */
    private static final int TEST_REMOVED = 1;

    private HeldItemGameTests() {
    }

    private static boolean cookingCreate() {
        return FmConfig.cookingMode() == dev.factoriomon.config.CookingMode.CREATE;
    }

    private static int standAlreadyGone() {
        return cookingCreate() ? 1 : 0;
    }

    private static boolean createMode() {
        return FmConfig.heldItemMode() == HeldItemMode.CREATE;
    }

    /** VANILLA: Cobblemon's crafting table held items are there, our lines are not. CREATE: the reverse. */
    @GameTest(template = "empty")
    public static void recipesFollowTheHeldItemMode(GameTestHelper h) {
        RecipeManager manager = h.getLevel().getRecipeManager();
        boolean create = createMode();
        check(h, HeldItemRecipes.createModeLoaded(manager) == create, "createModeLoaded in " + FmConfig.heldItemMode());
        for (String id : List.of("cobblemon:black_belt", "cobblemon:metronome", "cobblemon:choice_band", "cobblemon:life_orb",
                "cobblemon:dubious_disc")) {
            check(h, manager.byKey(ResourceLocation.parse(id)).isPresent() == !create, id + " present in " + FmConfig.heldItemMode());
        }
        // 0.7.1: the stand's Throat Spray is gone in held mode CREATE and also in cooking mode CREATE (the stand has no recipes then)
        check(h, manager.byKey(ResourceLocation.parse("cobblemon:brewing_stand/throat_spray_in_brewing_stand")).isPresent()
                == (!create && !cookingCreate()), "the stand's Throat Spray in " + FmConfig.heldItemMode() + "/" + FmConfig.cookingMode());
        for (String path : List.of("sequenced_assembly/held_item/black_belt", "sequenced_assembly/held_item/power_core",
                "compacting/weather_rock_blank", "deploying/held_item/icy_rock")) {
            check(h, manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", path)).isPresent() == create,
                    "factoriomon:" + path + " present in " + FmConfig.heldItemMode());
        }
        // 1.0.0: the Throat Spray is one Mixer recipe in cooking mode CREATE whatever the held item mode; its twin of the old id is there only for
        // cooking mode POT with held item mode CREATE (the stand's recipe is gone then)
        check(h, manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", "mixing/throat_spray")).isPresent() == cookingCreate(),
                "the Mixer's Throat Spray in " + FmConfig.heldItemMode() + "/" + FmConfig.cookingMode());
        check(h, manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", "mixing/held_item/throat_spray")).isPresent() == (create && !cookingCreate()),
                "the held item twin of the Throat Spray in " + FmConfig.heldItemMode() + "/" + FmConfig.cookingMode());
        check(h, manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", "apothecary_brewing/throat_spray")).isEmpty(), "the vat's Throat Spray is gone");
        boolean ms = ModList.get().isLoaded(HeldItemIds.MEGA_SHOWDOWN);
        check(h, manager.byKey(ResourceLocation.parse("factoriomon:mechanical_crafting/held_item/soul_dew")).isPresent() == (create && ms),
                "Soul Dew on the Mechanical Crafter with Mega Showdown " + ms);
        // Kept in both modes: balls are no held items, Cobblemon's haunting makes the Dubious Disc in CREATE.
        for (String id : List.of("cobblemon:iron_ball", "cobblemon:mod_compatibility/create/haunting/upgrade",
                "factoriomon_test:held_exchange_kept", "factoriomon_test:held_mechanical_kept")) {
            check(h, manager.byKey(ResourceLocation.parse(id)).isPresent(), id + " is missing in " + FmConfig.heldItemMode());
        }
        check(h, manager.byKey(ResourceLocation.parse("factoriomon_test:held_crafting_removed")).isPresent() == !create,
                "the test datapack's crafting table Metronome in " + FmConfig.heldItemMode());
        h.succeed();
    }

    /**
     * The listener removed exactly the recipes the rule names, and no crafting table, smithing or brewing recipe of a
     * tagged item is left but the exchange; Mechanical Crafter and Create recipes of tagged items stay.
     */
    @GameTest(template = "empty")
    public static void listenerRemovesExactlyTheRule(GameTestHelper h) {
        // 0.7.1: in cooking mode CREATE the stand's Throat Spray recipe is already gone, one of COBBLEMON_REMOVED
        int expected = createMode() ? COBBLEMON_REMOVED - standAlreadyGone() + TEST_REMOVED
                + (ModList.get().isLoaded(HeldItemIds.MEGA_SHOWDOWN) ? MEGA_SHOWDOWN_REMOVED : 0) : 0;
        check(h, HeldItemRecipes.lastRemoved() == expected, "removed " + HeldItemRecipes.lastRemoved() + ", expected "
                + expected + " in " + FmConfig.heldItemMode());
        List<String> left = new ArrayList<>();
        int createKept = 0;
        for (RecipeHolder<?> holder : h.getLevel().getRecipeManager().getRecipes()) {
            String type = String.valueOf(BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer()));
            ItemStack out;
            try {
                out = holder.value().getResultItem(h.getLevel().registryAccess());
            } catch (RuntimeException e) {
                continue;
            }
            if (out.isEmpty() || !out.is(FmTags.HELD_ITEMS)) {
                continue;
            }
            if (HeldItemIds.REMOVED_TYPES.contains(type)) {
                left.add(holder.id().toString());
            } else if (type.startsWith("create:")) {
                createKept++;
            }
        }
        if (createMode()) {
            check(h, left.equals(List.of("factoriomon_test:held_exchange_kept")), "crafting recipes of held items left: " + left);
            check(h, createKept > 0, "no Create recipe of a held item kept");
        } else {
            check(h, left.size() >= COBBLEMON_REMOVED - standAlreadyGone() + TEST_REMOVED + 1, "VANILLA lost crafting recipes: " + left.size());
        }
        check(h, BuiltInRegistries.ITEM.getTag(FmTags.HELD_ITEM_EXCHANGE_INPUTS).map(t -> t.stream()
                .anyMatch(i -> i.value() == Items.STRUCTURE_VOID)).orElse(false), "test exchange input not in the tag");
        h.succeed();
    }

    /** The crafting table, smithing and brewing recipes of an item: the recipes of the types the listener removes. */
    private static List<RecipeHolder<?>> tableRecipes(GameTestHelper h) {
        List<RecipeHolder<?>> table = new ArrayList<>();
        for (RecipeHolder<?> holder : h.getLevel().getRecipeManager().getRecipes()) {
            String type = String.valueOf(BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer()));
            if (HeldItemIds.REMOVED_TYPES.contains(type)) {
                table.add(holder);
            }
        }
        return table;
    }

    private static ItemStack resultOf(GameTestHelper h, RecipeHolder<?> holder) {
        try {
            return holder.value().getResultItem(h.getLevel().registryAccess());
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

    /**
     * 0.6.2: both Sandpapers are made only from paper, sand and two apricorn crumbs. The old paper + sand grid crafts
     * nothing, the grid with the crumbs crafts the right paper, and the 0.6.1 alternative (paper + 2 crumbs) is gone.
     */
    @GameTest(template = "empty")
    public static void sandpaperNeedsTwoApricornCrumbs(GameTestHelper h) {
        Item crumb = FmItems.APRICORN_CRUMB.get();
        Object[][] cases = {{Items.SAND, "create:sand_paper"}, {Items.RED_SAND, "create:red_sand_paper"}};
        net.minecraft.world.item.crafting.RecipeManager rm = h.getLevel().getRecipeManager();
        for (Object[] c : cases) {
            Item sand = (Item) c[0];
            String want = (String) c[1];
            java.util.function.Function<List<ItemStack>, java.util.Optional<RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>>> find =
                    grid -> rm.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,
                            net.minecraft.world.item.crafting.CraftingInput.of(3, 3, grid), h.getLevel());
            List<ItemStack> old = new ArrayList<>(List.of(new ItemStack(Items.PAPER), new ItemStack(sand)));
            while (old.size() < 9) {
                old.add(ItemStack.EMPTY);
            }
            check(h, find.apply(old).isEmpty(), "paper + " + sand + " without crumbs still crafts " + find.apply(old));
            List<ItemStack> noSand = new ArrayList<>(List.of(new ItemStack(Items.PAPER), new ItemStack(crumb), new ItemStack(crumb)));
            while (noSand.size() < 9) {
                noSand.add(ItemStack.EMPTY);
            }
            check(h, find.apply(noSand).isEmpty(), "paper + 2 crumbs without sand still crafts");
            List<ItemStack> one = new ArrayList<>(List.of(new ItemStack(Items.PAPER), new ItemStack(sand), new ItemStack(crumb)));
            while (one.size() < 9) {
                one.add(ItemStack.EMPTY);
            }
            check(h, find.apply(one).isEmpty(), "one crumb is enough for " + want);
            List<ItemStack> ok = new ArrayList<>(List.of(new ItemStack(Items.PAPER), new ItemStack(sand), new ItemStack(crumb), new ItemStack(crumb)));
            while (ok.size() < 9) {
                ok.add(ItemStack.EMPTY);
            }
            java.util.Optional<RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>> got = find.apply(ok);
            check(h, got.isPresent(), "paper + sand + 2 crumbs does not craft " + want);
            check(h, BuiltInRegistries.ITEM.getKey(got.get().value().getResultItem(h.getLevel().registryAccess()).getItem())
                    .toString().equals(want), "wrong result " + got.get().id());
            long makers = rm.getRecipes().stream().filter(r -> {
                try {
                    return BuiltInRegistries.ITEM.getKey(r.value().getResultItem(h.getLevel().registryAccess()).getItem()).toString().equals(want)
                            && r.value() instanceof net.minecraft.world.item.crafting.CraftingRecipe;
                } catch (RuntimeException e) {
                    return false;
                }
            }).count();
            check(h, makers == 1, makers + " crafting recipes make " + want);
        }
        check(h, rm.byKey(ResourceLocation.parse("factoriomon:crafting/sand_paper_from_apricorn_crumb")).isEmpty(),
                "the 0.6.1 alternative is still loaded");
        h.succeed();
    }

    /**
     * 0.6.2, guard 1: in mode CREATE no item that we make on a Create machine in this mode keeps a crafting table, smithing
     * or brewing recipe. "Made by us" is the two item tags and the final result of every Mechanical Crafter or assembly of
     * the held item mode (the ids {@code held_item/} and {@code /mega/}); the parts of our own namespace and the balls
     * (the flag {@code disableCobblemonBallCrafting} has its own test) are not items of this guard. Recipes of the
     * test datapack (the exchange) and of our own crafting table items are exempt.
     */
    @GameTest(template = "empty")
    public static void convertedItemsHaveNoCraftingTableRecipe(GameTestHelper h) {
        if (!createMode()) {
            h.succeed();
            return;
        }
        java.util.Set<Item> made = new java.util.HashSet<>();
        BuiltInRegistries.ITEM.getTag(FmTags.HELD_ITEMS).ifPresent(t -> t.forEach(i -> made.add(i.value())));
        BuiltInRegistries.ITEM.getTag(FmTags.MEGA_ITEMS).ifPresent(t -> t.forEach(i -> made.add(i.value())));
        BuiltInRegistries.ITEM.getTag(FmTags.FORM_ITEMS).ifPresent(t -> t.forEach(i -> made.add(i.value())));
        BuiltInRegistries.ITEM.getTag(FmTags.FORM_LINE).ifPresent(t -> t.forEach(i -> made.add(i.value())));
        for (RecipeHolder<?> holder : h.getLevel().getRecipeManager().getRecipes()) {
            String id = holder.id().toString();
            String type = String.valueOf(BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer()));
            boolean ours = holder.id().getNamespace().equals("factoriomon") && (id.contains("/held_item/") || id.contains("/mega/"))
                    && (type.equals("create:mechanical_crafting") || type.equals("create:sequenced_assembly"));
            if (!ours) {
                continue;
            }
            ItemStack out = resultOf(h, holder);
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(out.getItem());
            if (!out.isEmpty() && !key.getNamespace().equals("factoriomon") && !key.getPath().endsWith("_ball")) {
                made.add(out.getItem());
            }
        }
        check(h, made.size() > (ModList.get().isLoaded(HeldItemIds.MEGA_SHOWDOWN) ? 150 : 50), "only " + made.size() + " converted items found");
        List<String> left = new ArrayList<>();
        for (RecipeHolder<?> holder : tableRecipes(h)) {
            ItemStack out = resultOf(h, holder);
            if (!out.isEmpty() && made.contains(out.getItem()) && !holder.id().getNamespace().equals("factoriomon_test")
                    && !holder.id().getNamespace().equals("factoriomon")) {
                left.add(holder.id() + " -> " + BuiltInRegistries.ITEM.getKey(out.getItem()));
            }
        }
        check(h, left.isEmpty(), "converted items with a crafting table recipe left: " + left);
        h.succeed();
    }

    /**
     * 0.6.2, guard 2: every crafting table, smithing or brewing recipe of Mega Showdown or zamega that is left in mode CREATE
     * belongs to an item of {@link HeldItemIds#KEPT_ON_TABLE}, which says why it stays. A new item of those mods that nobody
     * has put into a tag or into that list fails here, which is how a Z-Ring was left on the table in 0.6.1.
     */
    @GameTest(template = "empty")
    public static void everyGimmickCraftIsEitherCreateOrKept(GameTestHelper h) {
        if (!createMode()) {
            h.succeed();
            return;
        }
        List<String> unclassified = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (RecipeHolder<?> holder : tableRecipes(h)) {
            String ns = holder.id().getNamespace();
            if (!ns.equals("mega_showdown") && !ns.equals("zamega")) {
                continue;
            }
            ItemStack out = resultOf(h, holder);
            String item = out.isEmpty() ? "?" : BuiltInRegistries.ITEM.getKey(out.getItem()).toString();
            seen.add(item);
            if (!HeldItemIds.KEPT_ON_TABLE.containsKey(item)) {
                unclassified.add(holder.id() + " -> " + item);
            }
        }
        check(h, unclassified.isEmpty(), "table recipes of Mega Showdown or zamega that are neither converted nor kept: " + unclassified);
        // The list is not a dumping ground: everything in it has a reason, and nothing converted is in it
        for (var kept : HeldItemIds.KEPT_ON_TABLE.entrySet()) {
            check(h, !kept.getValue().isBlank(), kept.getKey() + " has no reason");
            ResourceLocation id = ResourceLocation.parse(kept.getKey());
            BuiltInRegistries.ITEM.getOptional(id).ifPresent(item ->
                    check(h, !item.getDefaultInstance().is(FmTags.MEGA_ITEMS) && !item.getDefaultInstance().is(FmTags.HELD_ITEMS),
                            kept.getKey() + " is converted and kept at once"));
        }
        check(h, !seen.isEmpty() || !ModList.get().isLoaded(HeldItemIds.MEGA_SHOWDOWN), "no Mega Showdown table recipe found at all");
        h.succeed();
    }

    /**
     * A real belt, a real Deployer holding a Fighting Gem and a real Press: a Dried Kelp Block put on the belt comes out
     * as a Black Belt (tier 0 line: Deployer, Press). In VANILLA the kelp block stays what it is.
     */
    @GameTest(template = "field", timeoutTicks = 900)
    public static void deployerOnBeltMakesBlackBelt(GameTestHelper h) {
        BlockPos start = new BlockPos(2, 1, 6), end = new BlockPos(11, 1, 6);
        BeltConnectorItem.createBelts(h.getLevel(), h.absolutePos(start), h.absolutePos(end));
        h.setBlock(end.east(), net.minecraft.world.level.block.Blocks.STONE); // items wait at the end instead of dropping
        BlockPos beltMotor = start.north();
        motor(h, beltMotor);
        BlockPos deployer = new BlockPos(5, 3, 6), press = new BlockPos(8, 3, 6);
        placeFacingNorthShaft(h, deployer, AllBlocks.DEPLOYER.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN),
                DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE);
        BlockState pressState = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState s = AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, d);
            if (((IRotate) s.getBlock()).hasShaftTowards(h.getLevel(), h.absolutePos(press), s, Direction.NORTH)) {
                pressState = s;
                break;
            }
        }
        check(h, pressState != null, "no press state with a shaft to the north");
        h.setBlock(press, pressState);
        motor(h, deployer.north());
        motor(h, press.north());
        h.runAfterDelay(2, () -> {
            IItemHandler hand = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(deployer), Direction.UP);
            check(h, hand != null, "deployer has no item handler");
            ItemStack rest = hand.insertItem(0, new ItemStack(cob("fighting_gem"), 4), false);
            check(h, rest.isEmpty(), "deployer refused the gems: " + rest);
            speed(h, beltMotor, 64);
            speed(h, deployer.north(), 64);
            speed(h, press.north(), 64);
        });
        h.runAfterDelay(6, () -> {
            BeltBlockEntity belt = controller(h, start);
            check(h, belt != null, "belt not set up");
            if (belt.getMovementFacing() != Direction.EAST) {
                speed(h, beltMotor, -64); // the belt's direction follows the motor's sign
            }
        });
        h.runAfterDelay(12, () -> {
            BeltBlockEntity belt = controller(h, start);
            check(h, belt != null && belt.getMovementFacing() == Direction.EAST, "belt moves " + (belt == null ? null : belt.getMovementFacing()));
            IItemHandler in = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(start), Direction.UP);
            check(h, in != null, "belt has no item handler");
            ItemStack rest = in.insertItem(0, new ItemStack(Items.DRIED_KELP_BLOCK), false);
            check(h, rest.isEmpty(), "belt refused the kelp block: " + rest);
        });
        Item black = cob("black_belt");
        if (createMode()) {
            h.succeedWhen(() -> h.assertTrue(seen(h, start, black), "no Black Belt yet; belt: " + onBelt(h, start)));
        } else {
            h.runAfterDelay(500, () -> {
                check(h, !seen(h, start, black), "a Black Belt in VANILLA");
                check(h, seen(h, start, Items.DRIED_KELP_BLOCK), "the kelp block is gone in VANILLA: " + onBelt(h, start));
                h.succeed();
            });
        }
    }

    /** A real Press over a real basin compacts Hard Stone and two Dripstone Blocks into a weather rock blank. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void compactorMakesWeatherRockBlank(GameTestHelper h) {
        BlockPos basinPos = new BlockPos(2, 1, 2), press = basinPos.above(2);
        h.setBlock(basinPos, AllBlocks.BASIN.getDefaultState());
        BlockState pressState = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState s = AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, d);
            if (((IRotate) s.getBlock()).hasShaftTowards(h.getLevel(), h.absolutePos(press), s, Direction.NORTH)) {
                pressState = s;
                break;
            }
        }
        check(h, pressState != null, "no press state with a shaft to the north");
        h.setBlock(press, pressState);
        motor(h, press.north());
        IItemHandler basin = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(basinPos), Direction.UP);
        check(h, basin != null, "basin has no item handler");
        check(h, basin.insertItem(0, new ItemStack(cob("hard_stone")), false).isEmpty(), "basin refused Hard Stone");
        check(h, basin.insertItem(1, new ItemStack(Items.DRIPSTONE_BLOCK, 2), false).isEmpty(), "basin refused dripstone");
        h.runAfterDelay(2, () -> speed(h, press.north(), 64));
        Item blank = FmItems.WEATHER_ROCK_BLANK.get();
        if (createMode()) {
            h.succeedWhen(() -> {
                BasinBlockEntity be = (BasinBlockEntity) h.getBlockEntity(basinPos);
                h.assertTrue(be.getOutputInventory().getStackInSlot(0).is(blank), "basin output "
                        + be.getOutputInventory().getStackInSlot(0) + ", input " + be.getInputInventory().getStackInSlot(0));
            });
        } else {
            h.runAfterDelay(300, () -> {
                BasinBlockEntity be = (BasinBlockEntity) h.getBlockEntity(basinPos);
                check(h, be.getOutputInventory().getStackInSlot(0).isEmpty(), "basin made "
                        + be.getOutputInventory().getStackInSlot(0) + " in VANILLA");
                h.succeed();
            });
        }
    }

    /** Our eight items exist, and JEI hides them in VANILLA (the plugin asks the same marker). */
    @GameTest(template = "empty")
    public static void heldItemModeItemsAreRegistered(GameTestHelper h) {
        check(h, FmItems.heldItemMode().size() == 11, "held item mode items: " + FmItems.heldItemMode().size());
        Ingredient blank = Ingredient.of(FmItems.WEATHER_ROCK_BLANK.get());
        check(h, !blank.isEmpty(), "weather rock blank");
        h.succeed();
    }

    // Helpers

    private static void placeFacingNorthShaft(GameTestHelper h, BlockPos pos, BlockState base,
                                              net.minecraft.world.level.block.state.properties.BooleanProperty axis) {
        for (boolean first : new boolean[]{false, true}) {
            BlockState s = base.setValue(axis, first);
            if (((IRotate) s.getBlock()).hasShaftTowards(h.getLevel(), h.absolutePos(pos), s, Direction.NORTH)) {
                h.setBlock(pos, s);
                return;
            }
        }
        h.fail("no state of " + base + " with a shaft to the north");
    }

    /** A creative motor at {@code pos} whose shaft points south, into the block in front of it. */
    private static void motor(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.SOUTH));
    }

    private static void speed(GameTestHelper h, BlockPos pos, int rpm) {
        if (h.getBlockEntity(pos) instanceof CreativeMotorBlockEntity motor) {
            motor.generatedSpeed.setValue(rpm);
        } else {
            h.fail("no creative motor at " + pos);
        }
    }

    /** On the belt or dropped anywhere in the test area. */
    private static boolean seen(GameTestHelper h, BlockPos beltStart, Item item) {
        BeltBlockEntity controller = controller(h, beltStart);
        if (controller != null && controller.getInventory().getTransportedItems().stream().anyMatch(t -> t.stack.is(item))) {
            return true;
        }
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(3)).stream()
                .anyMatch(e -> e.getItem().is(item));
    }

    /** The belt's controller, {@code null} until the belt has set itself up. */
    private static BeltBlockEntity controller(GameTestHelper h, BlockPos beltStart) {
        return h.getBlockEntity(beltStart) instanceof BeltBlockEntity belt ? belt.getControllerBE() : null;
    }

    private static String onBelt(GameTestHelper h, BlockPos beltStart) {
        BeltBlockEntity controller = controller(h, beltStart);
        List<String> items = new ArrayList<>();
        if (controller != null) {
            for (TransportedItemStack t : controller.getInventory().getTransportedItems()) {
                items.add(t.stack + " at " + t.beltPosition);
            }
        }
        h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(3)).forEach(e -> items.add("dropped " + e.getItem()));
        return items.toString();
    }

    private static Item cob(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", path));
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            h.fail(message);
        }
    }
}
