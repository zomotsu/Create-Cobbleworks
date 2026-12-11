package dev.factoriomon.test;

import com.mojang.logging.LogUtils;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.config.HeldItemMode;
import dev.factoriomon.helditems.MegaItemIds;
import dev.factoriomon.registry.FmItems;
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
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Mega items (0.5.0 part 2, PLAN_0_5_0_MEGA.md): the recipes follow the held item mode, and the Energiser of Create: New
 * Age works inside a sequenced assembly on a real belt, with its time measured per tier (the log line
 * {@code ENERGISER PROBE}).
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class MegaGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** The Electirizer line's Energiser step (10 000 FE) stands in for the mega lines' 50 000-250 000. */
    private static final long PROBE_FE = 10_000;
    private static final int RPM = 256;

    private MegaGameTests() {
    }

    private static boolean createMode() {
        return FmConfig.heldItemMode() == HeldItemMode.CREATE;
    }

    /** CREATE with Mega Showdown: our mega lines load and Mega Showdown's crafting table stone is gone; VANILLA: the reverse. */
    @GameTest(template = "empty")
    public static void megaRecipesFollowTheHeldItemMode(GameTestHelper h) {
        RecipeManager manager = h.getLevel().getRecipeManager();
        boolean ms = ModList.get().isLoaded(MegaItemIds.MEGA_SHOWDOWN);
        boolean newAge = ModList.get().isLoaded("create_new_age") && FmConfig.on(FmConfig.COMMON.useNewAge);
        String pair = newAge ? "with_new_age" : "no_new_age";
        // 0.5.0 rebalance: common stones of the three tiers on the Mechanical Crafter (New Age pair), legendary stones and
        // the accessories' core as assemblies (pair), accessories on the Mechanical Crafter (no pair)
        List<String> ids = new ArrayList<>();
        for (String stone : List.of("pidgeotite", "absolite", "charizardite_x")) {
            ids.add("mechanical_crafting/mega/" + stone + "/" + pair);
        }
        ids.add("sequenced_assembly/mega/mewtwonite_x/" + pair);
        ids.add("sequenced_assembly/mega/energized_mega_core/" + pair);
        for (String acc : List.of("mega_bracelet", "mega_ring", "omni_ring")) {
            ids.add("mechanical_crafting/mega/" + acc);
        }
        // 0.6.2: Z-Rings, Z-Crystals, the Tera Orb and the Dynamax Band, all in a New Age pair
        for (String gimmick : List.of("z_ring", "z_power_ring", "rocket_z_power_ring", "normalium_z", "pikanium_z", "eevium_z",
                "ultranecrozium_z", "tera_orb", "dynamax_band")) {
            ids.add("mechanical_crafting/mega/" + gimmick + "/" + pair);
        }
        for (String path : ids) {
            ResourceLocation ours = ResourceLocation.fromNamespaceAndPath("factoriomon", path);
            check(h, manager.byKey(ours).isPresent() == (createMode() && ms), ours + " in " + FmConfig.heldItemMode() + ", MS " + ms);
        }
        for (String old : List.of("sequenced_assembly/mega/absolite/" + pair, "sequenced_assembly/mega/mega_bracelet/" + pair)) {
            check(h, manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", old)).isEmpty(), old + " is still loaded");
        }
        if (ms) {
            // 0.6.2: the Tera Orb is no longer left on the table (that was the 0.6.1 rule); Z-Rings, Z-Crystals and the Dynamax Band too
            for (String id : List.of("mega_showdown:mega_stones/absolite", "mega_showdown:mega_accessories/mega_bracelet",
                    "mega_showdown:omni_ring", "mega_showdown:tera_orb", "mega_showdown:dynamax_band",
                    "mega_showdown:z_rings/z_ring", "mega_showdown:z_rings/rocket_z_power_ring",
                    "mega_showdown:z_crystals/normalium_z", "mega_showdown:z_crystals/unique/pikanium_z")) {
                check(h, manager.byKey(ResourceLocation.parse(id)).isPresent() == !createMode(), id + " in " + FmConfig.heldItemMode());
            }
            // Not ours to take: the Keystone (a packing recipe, in HeldItemIds.KEPT_ON_TABLE) stays on the table in both modes
            check(h, manager.byKey(ResourceLocation.parse("mega_showdown:keystone")).isPresent(), "Keystone recipe");
        }
        // The zamega lines are conditioned on zamega, which the dev run does not have
        boolean zamega = ModList.get().isLoaded(MegaItemIds.ZAMEGA);
        check(h, manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", "sequenced_assembly/mega/zygardite/" + pair))
                .isPresent() == (createMode() && ms && zamega), "Zygardite line with zamega " + zamega);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void megaTransitionalItemsAreRegistered(GameTestHelper h) {
        check(h, FmItems.UNFINISHED_MEGA_STONE.get() != null && FmItems.UNFINISHED_MEGA_ACCESSORY.get() != null, "transitional items");
        check(h, FmItems.heldItemMode().size() == 11, "held item mode items: " + FmItems.heldItemMode().size());
        check(h, FmItems.ENERGIZED_MEGA_CORE.get() != null, "energised mega core");
        h.succeed();
    }

    @GameTest(template = "field", timeoutTicks = 2400)
    public static void energiserInsideAssemblyOnBeltBasic(GameTestHelper h) {
        energiserProbe(h, "create_new_age:basic_energiser", electirizerLine(), "cobblemon:electirizer", PROBE_FE);
    }

    @GameTest(template = "field", timeoutTicks = 1200)
    public static void energiserInsideAssemblyOnBeltAdvanced(GameTestHelper h) {
        energiserProbe(h, "create_new_age:advanced_energiser", electirizerLine(), "cobblemon:electirizer", PROBE_FE);
    }

    @GameTest(template = "field", timeoutTicks = 900)
    public static void energiserInsideAssemblyOnBeltReinforced(GameTestHelper h) {
        energiserProbe(h, "create_new_age:reinforced_energiser", electirizerLine(), "cobblemon:electirizer", PROBE_FE);
    }

    /** A step of 125 000 FE (the Omni Ring's) is bigger than the buffer of a Basic (10 000) and of an Advanced Energiser: it must still run. */
    @GameTest(template = "field", timeoutTicks = 3000)
    public static void bigChargeOnBasicEnergiser(GameTestHelper h) {
        energiserProbe(h, "create_new_age:basic_energiser", new ItemStack(Items.STICK), "minecraft:amethyst_shard", 125_000);
    }

    @GameTest(template = "field", timeoutTicks = 900)
    public static void bigChargeOnReinforcedEnergiser(GameTestHelper h) {
        energiserProbe(h, "create_new_age:reinforced_energiser", new ItemStack(Items.STICK), "minecraft:amethyst_shard", 125_000);
    }

    private static ItemStack electirizerLine() {
        ItemStack stack = new ItemStack(FmItems.UNFINISHED_HELD_ITEM.get());
        stack.set(AllDataComponents.SEQUENCED_ASSEMBLY, new SequencedAssemblyRecipe.SequencedAssembly(
                ResourceLocation.fromNamespaceAndPath("factoriomon", "sequenced_assembly/held_item/electirizer/with_new_age"), 2, 0.5f));
        return stack;
    }

    /**
     * A real belt, a real Energiser of the given tier over it (256 rpm, its buffer refilled every tick, as a strong enough
     * generator would), a real Press after it. The Electirizer line is stopped just before its Energiser step; the item
     * must come out as an Electirizer, and the time of the 10 000 FE charge is logged. Per tick the Energiser takes
     * 4^tier x rpm x 0.1 FE (its code), so 50 000 FE take five times as long, 250 000 FE 25 times.
     */
    private static void energiserProbe(GameTestHelper h, String energiserId, ItemStack stack, String resultId, long fe) {
        if (!createMode() || !ModList.get().isLoaded("create_new_age")) {
            h.succeed(); // nothing to measure without Create mode and New Age
            return;
        }
        Block energiser = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(energiserId));
        BlockPos start = new BlockPos(2, 1, 6), end = new BlockPos(11, 1, 6);
        BeltConnectorItem.createBelts(h.getLevel(), h.absolutePos(start), h.absolutePos(end));
        h.setBlock(end.east(), net.minecraft.world.level.block.Blocks.STONE);
        BlockPos beltMotor = start.north();
        motor(h, beltMotor);
        BlockPos at = new BlockPos(5, 3, 6), press = new BlockPos(8, 3, 6);
        h.setBlock(at, northShaft(h, energiser.defaultBlockState(), at));
        h.setBlock(press, northShaft(h, AllBlocks.MECHANICAL_PRESS.getDefaultState(), press));
        motor(h, at.north());
        motor(h, press.north());
        long[] begin = {-1};
        h.runAfterDelay(2, () -> {
            speed(h, beltMotor, 64);
            speed(h, at.north(), RPM);
            speed(h, press.north(), 64);
        });
        h.runAfterDelay(6, () -> {
            BeltBlockEntity belt = controller(h, start);
            check(h, belt != null, "belt not set up");
            if (belt.getMovementFacing() != Direction.EAST) {
                speed(h, beltMotor, -64);
            }
        });
        h.onEachTick(() -> refill(h, at)); // an unlimited generator
        h.runAfterDelay(14, () -> {
            IItemHandler in = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(start), Direction.UP);
            check(h, in != null, "belt has no item handler");
            check(h, in.insertItem(0, stack, false).isEmpty(), "belt refused the unfinished Electirizer");
            begin[0] = h.getLevel().getGameTime();
        });
        Item done = BuiltInRegistries.ITEM.get(ResourceLocation.parse(resultId));
        h.succeedWhen(() -> {
            h.assertTrue(begin[0] >= 0 && seen(h, start, done), "no Electirizer yet; on the belt: " + onBelt(h, start));
            LOGGER.info("ENERGISER PROBE {}: {} FE inside a sequenced assembly, belt and press included, took {} ticks ({} FE/tick overall); "
                            + "expected rate {} FE/tick, capacity {} FE",
                    energiserId, fe, h.getLevel().getGameTime() - begin[0],
                    String.format("%.1f", fe / (double) (h.getLevel().getGameTime() - begin[0])), expectedRate(h, at), capacity(h, at));
        });
    }

    // Helpers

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

    /** Fills the Energiser's buffer by reflection (the energy library is not on the compile classpath). */
    private static void refill(GameTestHelper h, BlockPos at) {
        var be = h.getBlockEntity(at);
        if (be == null) {
            return;
        }
        try {
            Object storage = be.getClass().getMethod("getEnergyStorage").invoke(be);
            Method insert = storage.getClass().getMethod("internalInsert", long.class, boolean.class);
            insert.invoke(storage, capacity(h, at), false);
        } catch (ReflectiveOperationException e) {
            h.fail("energy storage of the Energiser: " + e);
        }
    }

    private static long capacity(GameTestHelper h, BlockPos at) {
        return (long) (Math.pow(10, tier(h, at)) * 1000);
    }

    private static long expectedRate(GameTestHelper h, BlockPos at) {
        return (long) (Math.pow(4, tier(h, at)) * RPM * 0.1);
    }

    private static int tier(GameTestHelper h, BlockPos at) {
        var be = h.getBlockEntity(at);
        try {
            Field f = be.getClass().getField("tier");
            return f.getInt(be);
        } catch (ReflectiveOperationException | RuntimeException e) {
            h.fail("tier of the Energiser: " + e);
            return 0;
        }
    }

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

    private static boolean seen(GameTestHelper h, BlockPos beltStart, Item item) {
        BeltBlockEntity controller = controller(h, beltStart);
        if (controller != null && controller.getInventory().getTransportedItems().stream().anyMatch(t -> t.stack.is(item))) {
            return true;
        }
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(3)).stream().anyMatch(e -> e.getItem().is(item));
    }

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
        return items.toString();
    }

    /**
     * 0.6.1: the Zygardite line starts from an empty Zygarde Cube only. Uses the real Mega Showdown component classes
     * (the cube's own {@code InventoryStorage.save}), so a change in how a cube stores its cells shows up here.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @GameTest(template = "empty")
    public static void zygardeCubeIngredientAcceptsOnlyAnEmptyCube(GameTestHelper h) throws Exception {
        if (!ModList.get().isLoaded("mega_showdown")) {
            h.succeed();
            return;
        }
        var ingredientJson = new com.google.gson.JsonObject();
        ingredientJson.addProperty("type", "factoriomon:empty_zygarde_cube");
        net.minecraft.world.item.crafting.Ingredient ingredient = net.minecraft.world.item.crafting.Ingredient.CODEC
                .parse(com.mojang.serialization.JsonOps.INSTANCE, ingredientJson).getOrThrow();
        // Through the network codec too: the client tests the ingredient in the JEI and the crafting preview
        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), h.getLevel().registryAccess());
        net.minecraft.world.item.crafting.Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ingredient);
        net.minecraft.world.item.crafting.Ingredient synced = net.minecraft.world.item.crafting.Ingredient.CONTENTS_STREAM_CODEC.decode(buf);

        Item cubeItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse("mega_showdown:zygarde_cube"));
        var inventoryType = (net.minecraft.core.component.DataComponentType) BuiltInRegistries.DATA_COMPONENT_TYPE
                .get(ResourceLocation.parse("mega_showdown:inventory"));
        var pokemonType = (net.minecraft.core.component.DataComponentType) BuiltInRegistries.DATA_COMPONENT_TYPE
                .get(ResourceLocation.parse("mega_showdown:pokemon_storage"));
        check(h, cubeItem != Items.AIR && inventoryType != null && pokemonType != null, "Mega Showdown cube or components missing");

        Class<?> storage = Class.forName("com.github.yajatkaul.mega_showdown.components.InventoryStorage");
        Method defaultStorage = storage.getMethod("defaultStorage", int.class);
        Method save = storage.getMethod("save", net.minecraft.core.HolderLookup.Provider.class, net.minecraft.world.SimpleContainer.class);
        var access = h.getLevel().registryAccess();

        for (var ing : List.of(ingredient, synced)) {
            ItemStack fresh = new ItemStack(cubeItem);
            check(h, ing.test(fresh), "a fresh cube is rejected");
            check(h, !ing.test(new ItemStack(Items.NETHER_STAR)), "a Nether Star is accepted");
            check(h, !ing.test(ItemStack.EMPTY), "an empty stack is accepted");

            // As the cube itself saves it: the default storage, then the container with a cell, then emptied again
            ItemStack cube = new ItemStack(cubeItem);
            cube.set(inventoryType, defaultStorage.invoke(null, 2));
            check(h, ing.test(cube), "a cube with the default (empty) storage is rejected: " + cube.get(inventoryType));
            var container = new net.minecraft.world.SimpleContainer(2);
            Item cell = BuiltInRegistries.ITEM.get(ResourceLocation.parse("mega_showdown:zygarde_core"));
            container.setItem(1, new ItemStack(cell == Items.AIR ? Items.STONE : cell));
            cube.set(inventoryType, save.invoke(defaultStorage.invoke(null, 2), access, container));
            check(h, !ing.test(cube), "a cube holding a cell is accepted: " + cube.get(inventoryType));
            container.clearContent();
            cube.set(inventoryType, save.invoke(defaultStorage.invoke(null, 2), access, container));
            check(h, ing.test(cube), "an emptied cube is rejected: " + cube.get(inventoryType));
            // The same cell count kept by a larger container does not pass, nor does anything in the tag besides Items
            var big = new net.minecraft.world.SimpleContainer(5);
            cube.set(inventoryType, save.invoke(defaultStorage.invoke(null, 5), access, big));
            check(h, !ing.test(cube), "a cube with a different slot count is accepted: " + cube.get(inventoryType));
            cube.set(inventoryType, defaultStorage.invoke(null, 2));
            var filled = new net.minecraft.nbt.CompoundTag();
            filled.put("tag", new net.minecraft.nbt.CompoundTag());
            filled.getCompound("tag").putString("Name", "zygarde");
            cube.set(pokemonType, pokemonType.codecOrThrow().parse(net.minecraft.nbt.NbtOps.INSTANCE, filled).getOrThrow());
            check(h, !ing.test(cube), "a cube holding a Pokemon is accepted: " + cube.get(pokemonType));
            // The ingredient shows the empty cube in the recipe viewers
            check(h, ing.getItems().length == 1 && ing.getItems()[0].is(cubeItem), "ingredient items " + java.util.Arrays.toString(ing.getItems()));
        }
        h.succeed();
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            h.fail(message);
        }
    }
}
