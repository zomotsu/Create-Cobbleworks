package dev.factoriomon.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import dev.factoriomon.content.Ball;
import dev.factoriomon.content.LidColor;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 0.5.0: the modern copper workshop before brass, the Nether and the Deployer, through Create's own recipe lookups in a
 * running server. From the copper sheet: the Saw's base (with New Age next to New Age's copper wire, so a Saw filter is
 * needed), the unheated Mixer's core, the copper mechanism, then the balls in a real Basin, where the recipe Create would
 * run (every match, most item ingredients first) must be ours alone, and the Spout's Great and Park balls. One more test
 * runs a real Mechanical Press over a Basin for the Poke and the Safari ball.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class CopperWorkshopGameTests {
    private CopperWorkshopGameTests() {
    }

    @GameTest(template = "empty")
    public static void copperWorkshopRunsWithoutDeployers(GameTestHelper h) {
        var level = h.getLevel();
        // 0.6.0: the Stamp Press stamps a copper ingot into the blank (its own recipe type, no Mechanical Press finds it)
        List<RecipeHolder<?>> stamps = matching(h, dev.factoriomon.registry.FmRecipes.STAMPING.get(), new ItemStack(Items.COPPER_INGOT));
        check(h, stamps.size() == 1, "stamping recipes on a copper ingot: " + ids(stamps));
        ItemStack sheet = roll(h, stamps.get(0));
        check(h, sheet.is(FmItems.STAMPED_BLANKS.get(FmItems.Tier.COPPER).get()), "stamped copper ingot gave " + sheet);
        check(h, matching(h, AllRecipeTypes.PRESSING.getType(), new ItemStack(Items.COPPER_INGOT)).stream()
                .noneMatch(r -> r.id().getNamespace().equals("factoriomon")), "a Mechanical Press stamps copper");
        // The Saw: our base alone (the blank is no copper plate, so New Age's wire never competes, with or without New Age)
        List<RecipeHolder<?>> cuts = matching(h, AllRecipeTypes.CUTTING.getType(), sheet);
        check(h, cuts.size() == 1, "cutting recipes on the stamped copper blank: " + ids(cuts));
        RecipeHolder<?> cut = cuts.stream().filter(r -> r.id().toString().equals("factoriomon:cutting/copper_ball_base"))
                .findFirst().orElse(null);
        check(h, cut != null, "no copper base cutting: " + ids(cuts));
        ItemStack base = roll(h, cut);
        check(h, base.is(FmItems.BALL_BASES.get(FmItems.Tier.COPPER).get()), "Saw gave " + base);

        // The unheated Mixer: base, weathered copper, shaft -> unsoldered core
        ItemStack core = basinRun(h, new BlockPos(1, 2, 1), AllRecipeTypes.MIXING.getType(), "factoriomon:mixing/unsoldered_copper_core",
                List.of(base, new ItemStack(Items.WEATHERED_COPPER), new ItemStack(item("create:shaft"))), List.of());
        check(h, core.is(FmItems.UNSOLDERED_COPPER_CORE.get()), "Mixer gave " + core);
        // The mechanism's assembly starts from the core with a Spout of lava (walked step by step in RecipeGameTests)
        var mechanism = level.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse(
                "factoriomon:sequenced_assembly/mechanism/copper_ball_mechanism"));
        check(h, mechanism.isPresent(), "no copper mechanism assembly");
        check(h, ((com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe) mechanism.get().value()).getIngredient().test(core), "the copper mechanism does not start from the core");

        // The eight balls of the Basin, then Great and Park by a Spout, Safari pressed on the Verdant ball
        ItemStack mech = FmItems.MECHANISMS.get(FmItems.Tier.COPPER).asStack();
        Object[][] basinBalls = {
                {Ball.POKE, LidColor.RED, LidColor.WHITE, null},
                {Ball.CITRINE, LidColor.YELLOW, LidColor.WHITE, null},
                {Ball.VERDANT, LidColor.GREEN, LidColor.WHITE, null},
                {Ball.AZURE, LidColor.BLUE, LidColor.WHITE, null},
                {Ball.ROSEATE, LidColor.PINK, LidColor.WHITE, null},
                {Ball.SLATE, LidColor.BLACK, LidColor.WHITE, null},
                {Ball.PREMIER, LidColor.WHITE, LidColor.WHITE, LidColor.RED},
                {Ball.CHERISH, LidColor.RED, LidColor.BLACK, LidColor.BLACK}};
        for (Object[] b : basinBalls) {
            Ball ball = (Ball) b[0];
            List<FluidStack> fluids = b[3] == null ? List.of() : List.of(sap((LidColor) b[3]));
            ItemStack out = basinRun(h, new BlockPos(2, 2, 3), AllRecipeTypes.COMPACTING.getType(),
                    "factoriomon:compacting/ball/" + ball.cobblemonId,
                    List.of(mech.copy(), lid((LidColor) b[1]), lid((LidColor) b[2])), fluids);
            check(h, out.is(FmItems.UNCALIBRATED.get(ball).get()), ball + " gave " + out);
        }
        ItemStack great = spout(h, FmItems.UNCALIBRATED.get(Ball.AZURE).asStack(), sap(LidColor.RED), "factoriomon:filling/ball/great_ball");
        check(h, great.is(FmItems.UNCALIBRATED.get(Ball.GREAT).get()), "Spout gave " + great);
        ItemStack park = spout(h, FmItems.UNCALIBRATED.get(Ball.VERDANT).asStack(), sap(LidColor.BLUE), "factoriomon:filling/ball/park_ball");
        check(h, park.is(FmItems.UNCALIBRATED.get(Ball.PARK).get()), "Spout gave " + park);
        ItemStack safari = basinRun(h, new BlockPos(3, 2, 1), AllRecipeTypes.COMPACTING.getType(), "factoriomon:compacting/ball/safari_ball",
                List.of(FmItems.UNCALIBRATED.get(Ball.VERDANT).asStack(), FmItems.APRICORN_CRUMB.asStack()), List.of(sap(LidColor.YELLOW)));
        check(h, safari.is(FmItems.UNCALIBRATED.get(Ball.SAFARI).get()), "Safari gave " + safari);
        h.succeed();
    }

    /** A real Mechanical Press over an unheated Basin presses the Poke and the Safari ball. */
    @GameTest(template = "field", timeoutTicks = 600)
    public static void pressOverBasinMakesCopperBalls(GameTestHelper h) {
        BlockPos poke = new BlockPos(3, 1, 6), safari = new BlockPos(8, 1, 6);
        for (BlockPos basin : List.of(poke, safari)) {
            h.setBlock(basin, AllBlocks.BASIN.getDefaultState());
            BlockPos press = basin.above(2);
            h.setBlock(press, northShaft(h, AllBlocks.MECHANICAL_PRESS.getDefaultState(), press));
            h.setBlock(press.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.SOUTH));
        }
        h.runAfterDelay(2, () -> {
            for (BlockPos basin : List.of(poke, safari)) {
                if (h.getBlockEntity(basin.above(2).north()) instanceof CreativeMotorBlockEntity motor) {
                    motor.generatedSpeed.setValue(64);
                } else {
                    h.fail("no creative motor over " + basin);
                }
            }
            insert(h, poke, FmItems.MECHANISMS.get(FmItems.Tier.COPPER).asStack());
            insert(h, poke, lid(LidColor.RED));
            insert(h, poke, lid(LidColor.WHITE));
            insert(h, safari, FmItems.UNCALIBRATED.get(Ball.VERDANT).asStack());
            insert(h, safari, FmItems.APRICORN_CRUMB.asStack());
            fill(h, safari, sap(LidColor.YELLOW));
        });
        h.succeedWhen(() -> {
            h.assertTrue(output(h, poke).is(FmItems.UNCALIBRATED.get(Ball.POKE).get()), "no Poke ball yet: " + output(h, poke));
            h.assertTrue(output(h, safari).is(FmItems.UNCALIBRATED.get(Ball.SAFARI).get()), "no Safari ball yet: " + output(h, safari));
        });
    }

    /**
     * Survival-like: the press is placed with its item (a click on the Basin's top face), the items go in by right-clicking
     * the Basin with them in hand, and the press must make a Poke ball. Mirrors what a player does in a clean pack.
     */
    @GameTest(template = "field", timeoutTicks = 600)
    public static void pressOverBasinSurvivalLike(GameTestHelper h) {
        BlockPos basin = new BlockPos(3, 1, 6);
        h.setBlock(basin, AllBlocks.BASIN.getDefaultState());
        net.minecraft.world.entity.player.Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos abs = h.absolutePos(basin);
        ItemStack pressItem = AllBlocks.MECHANICAL_PRESS.asStack();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pressItem);
        pressItem.useOn(new net.minecraft.world.item.context.UseOnContext(h.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND,
                pressItem, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs).add(0, 0.5, 0),
                Direction.UP, abs, false)));
        BlockPos press = basin.above(2);
        BlockState placed = h.getBlockState(press);
        check(h, placed.is(AllBlocks.MECHANICAL_PRESS.get()), "the press item did not place 2 above the basin: " + placed
                + " / " + h.getBlockState(basin.above()));
        Direction shaft = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (((IRotate) placed.getBlock()).hasShaftTowards(h.getLevel(), h.absolutePos(press), placed, d)) {
                shaft = d;
            }
        }
        check(h, shaft != null, "the placed press has no shaft side");
        h.setBlock(press.relative(shaft), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, shaft.getOpposite()));
        Direction motorDir = shaft;
        h.runAfterDelay(2, () -> {
            if (h.getBlockEntity(press.relative(motorDir)) instanceof CreativeMotorBlockEntity motor) {
                motor.generatedSpeed.setValue(64);
            } else {
                h.fail("no creative motor beside the press");
            }
            // a Basin takes no items from a hand (Create): they are thrown or dropped in
            for (ItemStack s : List.of(FmItems.MECHANISMS.get(FmItems.Tier.COPPER).asStack(), lid(LidColor.RED), lid(LidColor.WHITE))) {
                h.spawnItem(s.getItem(), basin.getX() + 0.5f, basin.getY() + 1.4f, basin.getZ() + 0.5f);
            }
        });
        h.runAfterDelay(300, () -> {
            BasinBlockEntity be = (BasinBlockEntity) h.getBlockEntity(basin);
            String inside = "inputs:";
            for (int i = 0; i < be.getInputInventory().getSlots(); i++) {
                inside += " " + be.getInputInventory().getStackInSlot(i);
            }
            h.assertTrue(output(h, basin).is(FmItems.UNCALIBRATED.get(Ball.POKE).get()),
                    "no Poke ball: output " + output(h, basin) + ", " + inside + ", hand " + player.getMainHandItem());
        });
        h.succeedWhen(() -> h.assertTrue(output(h, basin).is(FmItems.UNCALIBRATED.get(Ball.POKE).get()), "no Poke ball yet"));
    }

    // Helpers

    /**
     * Puts the inputs into a fresh unheated Basin, takes every recipe of the machine that matches, sorted as Create sorts
     * them (most item ingredients first), checks that {@code expected} alone is first and applies it.
     */
    private static ItemStack basinRun(GameTestHelper h, BlockPos pos, RecipeType<?> type, String expected, List<ItemStack> items,
                                      List<FluidStack> fluids) {
        h.setBlock(pos.below(), Blocks.STONE.defaultBlockState());
        h.setBlock(pos, Blocks.AIR.defaultBlockState());
        h.setBlock(pos, AllBlocks.BASIN.getDefaultState());
        BasinBlockEntity basin = (BasinBlockEntity) h.getBlockEntity(pos);
        items.forEach(s -> insert(h, pos, s));
        fluids.forEach(f -> fill(h, pos, f));
        List<RecipeHolder<?>> found = new ArrayList<>();
        for (RecipeHolder<?> r : all(h, type)) {
            if (BasinRecipe.match(basin, r.value())) {
                found.add(r);
            }
        }
        found.sort(Comparator.comparingInt((RecipeHolder<?> r) -> r.value().getIngredients().size()).reversed());
        check(h, !found.isEmpty() && found.get(0).id().toString().equals(expected), expected + ": the Basin matches " + ids(found));
        if (found.size() > 1) {
            check(h, found.get(1).value().getIngredients().size() < found.get(0).value().getIngredients().size(),
                    expected + " ties with " + found.get(1).id());
        }
        check(h, BasinRecipe.apply(basin, found.get(0).value()), expected + " not applied");
        return basin.getOutputInventory().getStackInSlot(0).copy();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ItemStack spout(GameTestHelper h, ItemStack stack, FluidStack fluid, String expected) {
        List<RecipeHolder<?>> found = new ArrayList<>();
        SingleRecipeInput in = new SingleRecipeInput(stack);
        for (RecipeHolder<?> r : all(h, AllRecipeTypes.FILLING.getType())) {
            FillingRecipe recipe = (FillingRecipe) r.value();
            if (recipe.matches(in, h.getLevel()) && recipe.getRequiredFluid().ingredient().test(fluid)) {
                found.add(r);
            }
        }
        check(h, found.size() == 1 && found.get(0).id().toString().equals(expected), expected + ": the Spout matches " + ids(found));
        return roll(h, found.get(0));
    }

    private static ItemStack single(GameTestHelper h, RecipeType<?> type, ItemStack stack, String expected) {
        List<RecipeHolder<?>> found = matching(h, type, stack);
        check(h, !found.isEmpty(), "no " + type + " recipe on " + stack);
        return roll(h, found.get(0));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static List<RecipeHolder<?>> matching(GameTestHelper h, RecipeType<?> type, ItemStack stack) {
        // Create 6.0.10: the Press takes a RecipeWrapper (one slot), the Saw and the Spout a SingleRecipeInput
        RecipeWrapper wrapper = new RecipeWrapper(new ItemStackHandler(NonNullList.of(ItemStack.EMPTY, stack.copy())));
        SingleRecipeInput single = new SingleRecipeInput(stack.copy());
        List<RecipeHolder<?>> found = new ArrayList<>();
        for (RecipeHolder<?> r : all(h, type)) {
            boolean matches;
            try {
                matches = ((Recipe) r.value()).matches(wrapper, h.getLevel());
            } catch (ClassCastException e) {
                matches = ((Recipe) r.value()).matches(single, h.getLevel());
            }
            if (matches) {
                found.add(r);
            }
        }
        return found;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static List<RecipeHolder<?>> all(GameTestHelper h, RecipeType<?> type) {
        return new ArrayList<>((List) h.getLevel().getRecipeManager().getAllRecipesFor((RecipeType) type));
    }

    private static ItemStack roll(GameTestHelper h, RecipeHolder<?> r) {
        List<ItemStack> out = ((ProcessingRecipe<?, ?>) r.value()).rollResults(h.getLevel().random);
        check(h, !out.isEmpty(), r.id() + " gave nothing");
        return out.get(0);
    }

    private static List<String> ids(List<RecipeHolder<?>> list) {
        return list.stream().map(r -> r.id().toString()).toList();
    }

    private static ItemStack lid(LidColor c) {
        return FmItems.LIDS.get(c).asStack();
    }

    private static FluidStack sap(LidColor c) {
        return new FluidStack((Fluid) FmFluids.APRICORN_SAP.get(c).getSource(), 50);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id));
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static void insert(GameTestHelper h, BlockPos pos, ItemStack stack) {
        IItemHandler items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(pos), Direction.UP);
        check(h, items != null, "basin has no item handler");
        ItemStack left = stack;
        for (int slot = 0; slot < items.getSlots() && !left.isEmpty(); slot++) {
            left = items.insertItem(slot, left, false);
        }
        check(h, left.isEmpty(), "basin refused " + left);
    }

    private static void fill(GameTestHelper h, BlockPos pos, FluidStack fluid) {
        IFluidHandler tanks = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(pos), Direction.UP);
        check(h, tanks != null, "basin has no fluid handler");
        int filled = tanks.fill(fluid, IFluidHandler.FluidAction.EXECUTE);
        check(h, filled == fluid.getAmount(), "basin took " + filled + " of " + fluid.getAmount() + " " + fluid.getFluid());
    }

    private static ItemStack output(GameTestHelper h, BlockPos pos) {
        return h.getBlockEntity(pos) instanceof BasinBlockEntity basin ? basin.getOutputInventory().getStackInSlot(0) : ItemStack.EMPTY;
    }

    private static BlockState northShaft(GameTestHelper h, BlockState any, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState s = any.setValue(HorizontalKineticBlock.HORIZONTAL_FACING, d);
            if (((IRotate) s.getBlock()).hasShaftTowards(h.getLevel(), h.absolutePos(pos), s, Direction.NORTH)) {
                return s;
            }
        }
        h.fail("no state of " + any + " with a shaft to the north");
        return any;
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            h.fail(message);
        }
    }
}
