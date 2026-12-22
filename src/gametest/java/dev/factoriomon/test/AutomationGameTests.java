package dev.factoriomon.test;

import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.api.cooking.Seasonings;
import com.cobblemon.mod.common.api.fossil.NaturalMaterials;
import com.cobblemon.mod.common.block.BerryBlock;
import com.cobblemon.mod.common.block.HeartyGrainsBlock;
import com.cobblemon.mod.common.block.RestorationTankBlock;
import com.cobblemon.mod.common.block.RevivalHerbBlock;
import com.cobblemon.mod.common.block.TumblestoneBlock;
import com.cobblemon.mod.common.block.campfirepot.CampfireBlock;
import com.cobblemon.mod.common.block.entity.BerryBlockEntity;
import com.cobblemon.mod.common.block.entity.CampfireBlockEntity;
import com.cobblemon.mod.common.block.entity.DisplayCaseBlockEntity;
import com.cobblemon.mod.common.block.entity.FossilAnalyzerBlockEntity;
import com.cobblemon.mod.common.block.entity.GildedChestBlockEntity;
import com.cobblemon.mod.common.block.entity.RestorationTankBlockEntity;
import com.cobblemon.mod.common.block.multiblock.FossilMultiblockStructure;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorage;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorageType;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import dev.factoriomon.automation.CobbleArmPoints;
import dev.factoriomon.automation.CobbleHarvest;
import dev.factoriomon.automation.FmAutomation;
import dev.factoriomon.automation.GildedChestStorage;
import dev.factoriomon.automation.RestorationPower;
import dev.factoriomon.mixin.FossilStructureAccessor;
import dev.factoriomon.registry.FmAttachments;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.config.FmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Module 0.2.0 «Agro and logistics» (DESIGN_0_2.md): harvesters on Cobblemon crops, gilded chests as contraption
 * storage, Mechanical Arm points and item handlers of Cobblemon blocks. The tests that switch {@code automation.*}
 * flags run in their own batch, since the config is global.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class AutomationGameTests {
    private static final String FLAGS_OFF = "automation_flags_off";

    // Harvest, called directly

    @GameTest(template = "empty")
    public static void ripeApricornPickedPlantStays(GameTestHelper h) {
        BlockPos ripe = apricorn(h, new BlockPos(1, 2, 1), CobbleHarvest.APRICORN_RIPE);
        BlockPos green = apricorn(h, new BlockPos(3, 2, 1), 1);
        List<ItemStack> drops = new ArrayList<>();
        h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(ripe), drops::add), "ripe apricorn not handled");
        h.assertTrue(count(drops, cobblemon("red_apricorn")) >= 1, "no apricorn dropped: " + drops);
        h.assertBlockProperty(ripe, BlockStateProperties.AGE_3, 0);

        drops.clear();
        h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(green), drops::add), "unripe apricorn not handled");
        h.assertTrue(drops.isEmpty(), "unripe apricorn dropped " + drops);
        h.assertBlockProperty(green, BlockStateProperties.AGE_3, 1);

        h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(ripe.north()), drops::add), "apricorn leaves not kept");
        h.assertTrue(drops.isEmpty(), "leaves dropped " + drops);
        h.assertBlockPresent(CobblemonBlocks.APRICORN_LEAVES, ripe.north());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void ripeBerryBushGivesEveryGrowthPoint(GameTestHelper h) {
        BlockPos ripe = berry(h, new BlockPos(1, 2, 1), CobbleHarvest.BERRY_RIPE, "cobblemon:oran_berry", "cobblemon:oran_berry", "cobblemon:pecha_berry");
        BlockPos green = berry(h, new BlockPos(3, 2, 1), 4, "cobblemon:oran_berry");
        List<ItemStack> drops = new ArrayList<>();
        h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(ripe), drops::add), "ripe bush not handled");
        h.assertTrue(count(drops, cobblemon("oran_berry")) == 2 && count(drops, cobblemon("pecha_berry")) == 1,
                "expected 2 oran + 1 pecha (mutation), got " + drops);
        h.assertBlockProperty(ripe, BerryBlock.Companion.getAGE(), CobbleHarvest.BERRY_AFTER_HARVEST);

        drops.clear();
        h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(green), drops::add), "growing bush not handled");
        h.assertTrue(drops.isEmpty(), "growing bush dropped " + drops);
        h.assertBlockProperty(green, BerryBlock.Companion.getAGE(), 4);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void ripeHeartyGrainsReapedFromEitherHalf(GameTestHelper h) {
        BlockPos fromBottom = grains(h, new BlockPos(1, 1, 1), CobbleHarvest.GRAINS_RIPE);
        BlockPos fromTop = grains(h, new BlockPos(3, 1, 1), CobbleHarvest.GRAINS_RIPE);
        BlockPos green = grains(h, new BlockPos(5, 1, 1), 5);
        List<ItemStack> drops = new ArrayList<>();
        h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(fromBottom), drops::add), "grains not handled");
        int first = count(drops, cobblemon("hearty_grains"));
        h.assertTrue(first >= 2 && first <= 3, "expected 2-3 grains, got " + drops);
        h.assertBlockNotPresent(CobblemonBlocks.HEARTY_GRAINS, fromBottom.above());
        h.assertBlockProperty(fromBottom, HeartyGrainsBlock.Companion.getAGE(), CobbleHarvest.GRAINS_AFTER_HARVEST);

        drops.clear();
        h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(fromTop.above()), drops::add), "top half not handled");
        h.assertTrue(count(drops, cobblemon("hearty_grains")) >= 2, "top half gave " + drops);
        h.assertBlockProperty(fromTop, HeartyGrainsBlock.Companion.getAGE(), CobbleHarvest.GRAINS_AFTER_HARVEST);

        drops.clear();
        h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(green), drops::add), "young grains not handled");
        h.assertTrue(drops.isEmpty(), "young grains dropped " + drops);
        h.assertBlockProperty(green, HeartyGrainsBlock.Companion.getAGE(), 5);
        h.succeed();
    }

    /** Wheat, mints, leeks and vivichoke stay Create's: they are ordinary crops it already handles (the revival herb is ours since 0.8.0). */
    @GameTest(template = "empty")
    public static void otherCropsLeftToCreate(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        h.setBlock(pos.below(), Blocks.FARMLAND);
        for (var block : List.of(Blocks.WHEAT, CobblemonBlocks.RED_MINT, CobblemonBlocks.MEDICINAL_LEEK, CobblemonBlocks.VIVICHOKE_SEEDS)) {
            BlockState state = block.defaultBlockState();
            if (block instanceof CropBlock crop) {
                state = crop.getStateForAge(crop.getMaxAge());
            }
            h.setBlock(pos, state);
            List<ItemStack> drops = new ArrayList<>();
            h.assertFalse(CobbleHarvest.visit(h.getLevel(), h.absolutePos(pos), drops::add),
                    BuiltInRegistries.BLOCK.getKey(block) + " taken from Create");
            h.assertTrue(drops.isEmpty(), "drops for " + block);
        }
        h.succeed();
    }

    // Revival Herb (0.8.0)

    /** Mint, leek and vivichoke are plain crops: Create picks them, we do not touch them. */
    @GameTest(template = "empty")
    public static void cobblemonCropsAreCreateCrops(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        h.setBlock(pos.below(), Blocks.FARMLAND);
        for (var block : List.of(CobblemonBlocks.MEDICINAL_LEEK, CobblemonBlocks.VIVICHOKE_SEEDS, CobblemonBlocks.RED_MINT,
                CobblemonBlocks.BLUE_MINT, CobblemonBlocks.CYAN_MINT, CobblemonBlocks.GREEN_MINT, CobblemonBlocks.PINK_MINT,
                CobblemonBlocks.WHITE_MINT)) {
            h.assertTrue(block instanceof CropBlock, BuiltInRegistries.BLOCK.getKey(block) + " is not a CropBlock");
            h.setBlock(pos, ((CropBlock) block).getStateForAge(((CropBlock) block).getMaxAge()));
            h.assertFalse(CobbleHarvest.visit(h.getLevel(), h.absolutePos(pos), s -> {
            }), BuiltInRegistries.BLOCK.getKey(block) + " taken from Create");
        }
        h.succeed();
    }

    private static BlockState herb(GameTestHelper h, BlockPos pos, int age, RevivalHerbBlock.Mutation mutation) {
        h.setBlock(pos.below(), Blocks.FARMLAND);
        BlockState state = CobblemonBlocks.REVIVAL_HERB.defaultBlockState()
                .setValue(RevivalHerbBlock.Companion.getAGE(), age)
                .setValue(RevivalHerbBlock.Companion.getMUTATION(), mutation);
        h.setBlock(pos, state);
        return state;
    }

    @GameTest(template = "empty")
    public static void revivalHerbHarvestResetsMutation(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        herb(h, pos, RevivalHerbBlock.MAX_AGE, RevivalHerbBlock.Mutation.POWER);
        List<ItemStack> drops = new ArrayList<>();
        h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(pos), drops::add), "ripe herb not handled");
        BlockState after = h.getBlockState(pos);
        h.assertTrue(after.getBlock() instanceof RevivalHerbBlock, "herb gone: " + after);
        h.assertTrue(after.getValue(RevivalHerbBlock.Companion.getAGE()) == 0, "age " + after);
        h.assertTrue(after.getValue(RevivalHerbBlock.Companion.getMUTATION()) == RevivalHerbBlock.Mutation.NONE, "mutation kept: " + after);
        h.assertFalse(drops.isEmpty(), "no drops");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void revivalHerbImmatureIsLeftAlone(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        BlockState before = herb(h, pos, 5, RevivalHerbBlock.Mutation.NONE);
        List<ItemStack> drops = new ArrayList<>();
        h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(pos), drops::add), "immature herb not handled");
        h.assertTrue(h.getBlockState(pos) == before, "changed: " + h.getBlockState(pos));
        h.assertTrue(drops.isEmpty(), "dropped " + drops);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "automation_herbs_off")
    public static void revivalHerbFlagOffLeavesItToCreate(GameTestHelper h) {
        FmConfig.COMMON.harvestRevivalHerbs.set(false);
        try {
            BlockPos pos = new BlockPos(1, 2, 1);
            herb(h, pos, RevivalHerbBlock.MAX_AGE, RevivalHerbBlock.Mutation.POWER);
            h.assertFalse(CobbleHarvest.visit(h.getLevel(), h.absolutePos(pos), s -> {
            }), "handled with the flag off");
        } finally {
            FmConfig.COMMON.harvestRevivalHerbs.set(true);
        }
        h.succeed();
    }

    private static BlockPos tumblestone(GameTestHelper h, BlockPos pos, Block stage) {
        h.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        h.setBlock(pos, stage.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        return pos;
    }

    /** Every colour: the cluster gives its four stones less the one planted back, on the same face and in the same water. */
    @GameTest(template = "empty")
    public static void tumblestoneIsPickedAndReplanted(GameTestHelper h) {
        Block[][] colours = {{CobblemonBlocks.TUMBLESTONE_CLUSTER, CobblemonBlocks.SMALL_BUDDING_TUMBLESTONE},
                {CobblemonBlocks.SKY_TUMBLESTONE_CLUSTER, CobblemonBlocks.SMALL_BUDDING_SKY_TUMBLESTONE},
                {CobblemonBlocks.BLACK_TUMBLESTONE_CLUSTER, CobblemonBlocks.SMALL_BUDDING_BLACK_TUMBLESTONE}};
        var items = List.of(CobblemonItems.TUMBLESTONE, CobblemonItems.SKY_TUMBLESTONE, CobblemonItems.BLACK_TUMBLESTONE);
        BlockPos pos = new BlockPos(2, 2, 2);
        h.setBlock(pos.west(), Blocks.MAGMA_BLOCK);
        for (int i = 0; i < colours.length; i++) {
            h.setBlock(pos, colours[i][0].defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST).setValue(BlockStateProperties.WATERLOGGED, true));
            List<ItemStack> drops = new ArrayList<>();
            h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(pos), drops::add), "cluster not handled");
            BlockState after = h.getBlockState(pos);
            h.assertTrue(after.is(colours[i][1]) && after.getValue(BlockStateProperties.FACING) == Direction.EAST && after.getValue(BlockStateProperties.WATERLOGGED), "left " + after);
            var item = items.get(i);
            int got = drops.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
            h.assertTrue(got == 3 && drops.stream().allMatch(s -> s.isEmpty() || s.is(item)), "drops " + drops);
            drops.clear();
            h.assertTrue(CobbleHarvest.visit(h.getLevel(), h.absolutePos(pos), drops::add) && drops.isEmpty() && h.getBlockState(pos) == after, "the bud was touched: " + drops);
        }
        h.succeed();
    }

    /** A contraption leaves tumblestone in front of a harvester where it grows, but takes a decoration along. */
    @GameTest(template = "empty")
    public static void tumblestoneStaysPutOnlyBesideAHarvester(GameTestHelper h) {
        BlockPos pos = tumblestone(h, new BlockPos(2, 2, 2), CobblemonBlocks.LARGE_BUDDING_TUMBLESTONE);
        BlockState state = h.getBlockState(pos);
        h.assertTrue(BlockMovementChecks.isMovementNecessary(state, h.getLevel(), h.absolutePos(pos)), "a decoration is left behind");
        h.setBlock(pos.east(), AllBlocks.MECHANICAL_HARVESTER.getDefaultState());
        h.assertFalse(BlockMovementChecks.isMovementNecessary(state, h.getLevel(), h.absolutePos(pos)), "taken off the magma block");
        h.succeed();
    }

    // The mixin

    @GameTest(template = "empty")
    public static void harvesterMixinApplied(GameTestHelper h) {
        // Reflection on the class would load its client methods on the server. Behaviour instead: Create alone says no
        // to a block with a collision box; visitNewPosition is shown by pistonHarvesterFillsGildedChest.
        MovementBehaviour behaviour = MovementBehaviour.REGISTRY.get(AllBlocks.MECHANICAL_HARVESTER.get());
        h.assertTrue(behaviour instanceof HarvesterMovementBehaviour, "harvester behaviour is " + behaviour);
        HarvesterMovementBehaviour harvester = (HarvesterMovementBehaviour) behaviour;
        BlockPos pos = apricorn(h, new BlockPos(1, 2, 1), 1);
        BlockState state = h.getBlockState(pos);
        h.assertFalse(state.getCollisionShape(h.getLevel(), h.absolutePos(pos)).isEmpty(), "apricorn lost its collision box");
        h.assertTrue(harvester.isValidOther(h.getLevel(), h.absolutePos(pos), state), "harvester may not pass an apricorn");
        h.assertFalse(harvester.isValidOther(h.getLevel(), h.absolutePos(pos), Blocks.STONE.defaultBlockState()),
                "harvester passes stone");
        // Not FactorioMon's mixin but Create's movement checks: an assembling contraption leaves apricorns in place.
        h.assertFalse(BlockMovementChecks.isMovementNecessary(state, h.getLevel(), h.absolutePos(pos)), "contraptions would take apricorns");
        h.assertTrue(BlockMovementChecks.isMovementNecessary(Blocks.STONE.defaultBlockState(), h.getLevel(), h.absolutePos(pos)),
                "contraptions would leave stone");
        h.succeed();
    }

    // Flags off: everything as without FactorioMon

    @GameTest(template = "empty", batch = FLAGS_OFF)
    public static void flagsOffRestoreCreateAndCobblemon(GameTestHelper h) {
        var c = FmConfig.COMMON;
        List<ModConfigSpec.BooleanValue> flags = List.of(c.harvestApricorns, c.keepApricornLeaves, c.harvestBerries,
                c.harvestHeartyGrains, c.harvestRevivalHerbs, c.harvestTumblestone, c.gildedChests, c.campfirePots, c.fossilMachines, c.displayCases);
        flags.forEach(f -> f.set(false));
        try {
            BlockPos apricorn = apricorn(h, new BlockPos(1, 2, 1), CobbleHarvest.APRICORN_RIPE);
            BlockPos berry = berry(h, new BlockPos(3, 2, 1), CobbleHarvest.BERRY_RIPE, "cobblemon:oran_berry");
            BlockPos grains = grains(h, new BlockPos(5, 1, 1), CobbleHarvest.GRAINS_RIPE);
            BlockPos stone = tumblestone(h, new BlockPos(5, 2, 3), CobblemonBlocks.TUMBLESTONE_CLUSTER);
            for (BlockPos pos : List.of(apricorn, apricorn.north(), berry, grains, stone)) {
                h.assertFalse(CobbleHarvest.visit(h.getLevel(), h.absolutePos(pos), s -> {
                }), "flag off but handled at " + pos);
            }
            var harvester = (HarvesterMovementBehaviour) MovementBehaviour.REGISTRY.get(AllBlocks.MECHANICAL_HARVESTER.get());
            h.assertFalse(harvester.isValidOther(h.getLevel(), h.absolutePos(apricorn), h.getBlockState(apricorn)),
                    "flag off but harvester passes apricorns");
            h.assertTrue(BlockMovementChecks.isMovementNecessary(h.getBlockState(apricorn), h.getLevel(), h.absolutePos(apricorn)),
                    "flag off but contraptions leave apricorns");
            h.assertFalse(harvester.isValidOther(h.getLevel(), h.absolutePos(stone), h.getBlockState(stone)), "flag off but harvester passes tumblestone");

            BlockPos chest = new BlockPos(1, 2, 4);
            h.setBlock(chest, CobblemonBlocks.GILDED_CHEST);
            BlockPos pot = new BlockPos(3, 2, 4);
            h.setBlock(pot, CobblemonBlocks.CAMPFIRE);
            BlockPos display = new BlockPos(5, 2, 4);
            h.setBlock(display, CobblemonBlocks.DISPLAY_CASE);
            for (BlockPos pos : List.of(chest, pot, display)) {
                h.assertTrue(items(h, pos, Direction.UP) == null, "flag off but item handler at " + h.getBlockState(pos));
                h.assertTrue(ArmInteractionPoint.create(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos)) == null,
                        "flag off but arm point at " + h.getBlockState(pos));
            }
            h.assertTrue(FmAutomation.GILDED_CHEST_STORAGE.get().mount(h.getLevel(), h.getBlockState(chest), h.absolutePos(chest),
                    h.getBlockEntity(chest)) == null, "flag off but chest mounts");
            h.succeed();
        } finally {
            flags.forEach(f -> f.set(true));
        }
    }

    // Gilded chests

    @GameTest(template = "empty")
    public static void gildedChestStorageRegistered(GameTestHelper h) {
        h.assertTrue(FmAutomation.gildedChests().size() == 7, "real gilded chests: " + FmAutomation.gildedChests().size());
        for (var chest : FmAutomation.gildedChests()) {
            h.assertTrue(MountedItemStorageType.REGISTRY.get(chest) == FmAutomation.GILDED_CHEST_STORAGE.get(),
                    "no storage type for " + BuiltInRegistries.BLOCK.getKey(chest));
        }
        h.assertTrue(MountedItemStorageType.REGISTRY.get(CobblemonBlocks.GIMMIGHOUL_CHEST) != FmAutomation.GILDED_CHEST_STORAGE.get(),
                "Gimmighoul chest has our storage type");

        BlockPos pos = new BlockPos(1, 2, 1);
        h.setBlock(pos, CobblemonBlocks.BLACK_GILDED_CHEST);
        IItemHandler side = items(h, pos, Direction.NORTH);
        IItemHandler top = items(h, pos, Direction.UP);
        IItemHandler bottom = items(h, pos, Direction.DOWN);
        IItemHandler any = items(h, pos, null);
        h.assertTrue(side != null && top != null && bottom != null && any != null && any.getSlots() == 27, "chest handler: " + side);
        // Cobblemon's own face rules, as for a hopper: in from every side but the bottom, out only from the bottom.
        h.assertTrue(ItemHandlerHelper.insertItem(side, new ItemStack(Items.DIAMOND, 5), false).isEmpty(), "chest refused diamonds");
        h.assertTrue(ItemHandlerHelper.insertItem(bottom, new ItemStack(Items.EMERALD), false).getCount() == 1, "chest took from below");
        h.assertTrue(top.extractItem(0, 64, false).isEmpty() && side.extractItem(0, 64, false).isEmpty(), "taken through the top or side");
        h.assertTrue(bottom.extractItem(0, 2, false).getCount() == 2, "not taken from below");
        h.assertTrue(any.extractItem(0, 64, false).getCount() == 3, "not taken without a side");

        ArmInteractionPoint point = ArmInteractionPoint.create(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos));
        h.assertTrue(point != null && point.getType() instanceof CobbleArmPoints.GildedChest, "arm point: " + point);
        h.succeed();
    }

    /** A chest with a loot table: the loot is rolled once, when the contraption takes the chest, and comes back. */
    @GameTest(template = "empty")
    public static void gildedChestLootRolledOnceThroughStorage(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        h.setBlock(pos, CobblemonBlocks.GILDED_CHEST);
        GildedChestBlockEntity chest = (GildedChestBlockEntity) h.getBlockEntity(pos);
        chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("chests/simple_dungeon")), 42L);

        MountedItemStorage storage = FmAutomation.GILDED_CHEST_STORAGE.get().mount(h.getLevel(), h.getBlockState(pos), h.absolutePos(pos), chest);
        h.assertTrue(storage instanceof GildedChestStorage, "mounted as " + storage);
        h.assertTrue(chest.getLootTable() == null, "loot table not rolled on mount");
        List<ItemStack> rolled = stacks(storage);
        h.assertFalse(rolled.isEmpty(), "simple_dungeon gave nothing");

        // The contraption empties the chest before it removes the block; placing it back writes the storage.
        chest.clearContent();
        storage.unmount(h.getLevel(), h.getBlockState(pos), h.absolutePos(pos), chest);
        h.assertTrue(sameStacks(stacks(items(h, pos, null)), rolled), "chest after unmount " + stacks(items(h, pos, null)) + ", storage " + rolled);
        h.assertTrue(chest.getLootTable() == null, "loot table came back");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void gimmighoulChestIsLeftAlone(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        h.setBlock(pos, CobblemonBlocks.GIMMIGHOUL_CHEST);
        h.assertFalse(GildedChestStorage.isRealChest(h.getBlockState(pos)), "Gimmighoul chest counted as real");
        for (Direction side : sides()) {
            h.assertTrue(items(h, pos, side) == null, "Gimmighoul chest has an item handler from " + side);
        }
        h.assertTrue(ArmInteractionPoint.create(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos)) == null, "arm point on Gimmighoul chest");
        h.assertTrue(FmAutomation.GILDED_CHEST_STORAGE.get().mount(h.getLevel(), h.getBlockState(pos), h.absolutePos(pos),
                h.getBlockEntity(pos)) == null, "Gimmighoul chest mounts as ours");
        var createType = MountedItemStorageType.REGISTRY.get(CobblemonBlocks.GIMMIGHOUL_CHEST);
        h.assertTrue(createType == null || createType.mount(h.getLevel(), h.getBlockState(pos), h.absolutePos(pos), h.getBlockEntity(pos)) == null,
                "Gimmighoul chest mounts as " + createType);
        h.runAfterDelay(20, () -> {
            h.assertTrue(pokemonAround(h).isEmpty(), "a Pokémon appeared");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void armMovesBetweenGildedChests(GameTestHelper h) {
        BlockPos arm = new BlockPos(2, 2, 2);
        BlockPos from = new BlockPos(0, 2, 2);
        BlockPos to = new BlockPos(4, 2, 2);
        h.setBlock(from, CobblemonBlocks.GILDED_CHEST);
        h.setBlock(to, CobblemonBlocks.PINK_GILDED_CHEST);
        ItemHandlerHelper.insertItem(items(h, from, Direction.UP), new ItemStack(Items.DIAMOND, 5), false);
        ArmBlockEntity armBe = placeArm(h, arm, 64);

        ArmInteractionPoint take = ArmInteractionPoint.create(h.getLevel(), h.absolutePos(from), h.getBlockState(from));
        ArmInteractionPoint deposit = ArmInteractionPoint.create(h.getLevel(), h.absolutePos(to), h.getBlockState(to));
        h.assertTrue(take != null && deposit != null, "no arm points on gilded chests");
        take.cycleMode();
        setArmPoints(h, armBe, take, deposit);

        h.succeedWhen(() -> {
            h.assertTrue(countIn(items(h, to, null), Items.DIAMOND) == 5, "pink chest holds " + stacks(items(h, to, null))
                    + "; arm speed " + armBe.getSpeed() + ", " + armBe.saveWithoutMetadata(h.getLevel().registryAccess()));
            h.assertTrue(countIn(items(h, from, null), Items.DIAMOND) == 0, "first chest still holds diamonds");
        });
    }

    // Campfire pot (requirement 2: only the dish comes out)

    @GameTest(template = "empty")
    public static void campfirePotGivesOnlyTheDish(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, CobblemonBlocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.Companion.getLID(), false));
        CampfireBlockEntity pot = (CampfireBlockEntity) h.getBlockEntity(pos);
        h.assertTrue(Seasonings.INSTANCE.isSeasoning(new ItemStack(Items.APPLE)), "apple is no longer a seasoning");
        h.assertFalse(Seasonings.INSTANCE.isSeasoning(new ItemStack(Items.DIRT)), "dirt became a seasoning");
        pot.setItem(0, new ItemStack(Items.BREAD, 2));
        for (int slot = 1; slot <= 9; slot++) {
            pot.setItem(slot, new ItemStack(Items.WHEAT, slot));
        }
        pot.setItem(10, new ItemStack(Items.APPLE, 3));
        pot.setItem(11, new ItemStack(Items.SUGAR, 4));
        List<ItemStack> before = new ArrayList<>();
        for (int slot = 0; slot <= 12; slot++) {
            before.add(pot.getItem(slot).copy());
        }

        for (Direction side : sides()) {
            IItemHandler handler = items(h, pos, side);
            h.assertTrue(handler != null, "no pot handler from " + side);
            for (int slot = 1; slot < handler.getSlots(); slot++) {
                h.assertTrue(handler.extractItem(slot, 64, false).isEmpty(), "slot " + slot + " taken from " + side);
            }
        }
        ArmBlockEntity arm = placeArm(h, new BlockPos(4, 2, 2), 0);
        ArmInteractionPoint point = ArmInteractionPoint.create(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos));
        h.assertTrue(point != null && point.getType() instanceof CobbleArmPoints.CampfirePot, "arm point: " + point);
        for (int slot = 1; slot < point.getSlotCount(arm); slot++) {
            h.assertTrue(point.extract(arm, slot, false).isEmpty(), "arm took slot " + slot);
        }
        for (int slot = 0; slot <= 12; slot++) {
            h.assertTrue(ItemStack.matches(pot.getItem(slot), before.get(slot)), "slot " + slot + " changed: " + pot.getItem(slot));
        }

        ItemStack dish = point.extract(arm, 0, false);
        h.assertTrue(dish.is(Items.BREAD) && dish.getCount() == 2, "arm took " + dish + " from the dish slot");
        h.assertTrue(pot.getItem(0).isEmpty(), "dish left in the pot");

        // Into the pot: seasonings from above go to 10..12, anything else to the grid; nothing goes to slot 0.
        IItemHandler top = items(h, pos, Direction.UP);
        IItemHandler side = items(h, pos, Direction.NORTH);
        for (int slot = 1; slot <= 9; slot++) {
            pot.setItem(slot, ItemStack.EMPTY);
        }
        h.assertTrue(ItemHandlerHelper.insertItem(top, new ItemStack(Items.APPLE), false).isEmpty(), "seasoning refused from above");
        h.assertTrue(countSlots(pot, 10, 12, Items.APPLE) == 4 && countSlots(pot, 0, 9, Items.APPLE) == 0, "seasoning went " + potItems(pot));
        h.assertTrue(ItemHandlerHelper.insertItem(top, new ItemStack(Items.DIRT), false).isEmpty(), "ingredient refused from above");
        h.assertTrue(countSlots(pot, 1, 9, Items.DIRT) == 1, "ingredient went " + potItems(pot));
        h.assertTrue(ItemHandlerHelper.insertItem(side, new ItemStack(Items.APPLE), false).isEmpty(), "apple refused from the side");
        h.assertTrue(countSlots(pot, 1, 9, Items.APPLE) == 1, "apple from the side went " + potItems(pot));
        h.assertTrue(pot.getItem(0).isEmpty(), "something was put into the dish slot");
        h.succeed();
    }

    // Fossil machine

    @GameTest(template = "empty")
    public static void fossilAnalyzerTakesOneFossil(GameTestHelper h) {
        Machine m = fossilMachine(h);
        IItemHandler handler = items(h, m.analyzer, Direction.UP);
        h.assertTrue(handler != null && handler.getSlots() == 1, "analyzer handler: " + handler);
        h.assertTrue(handler.insertItem(0, new ItemStack(Items.DIRT, 3), false).getCount() == 3, "analyzer took dirt");

        ItemStack rest = handler.insertItem(0, new ItemStack(BuiltInRegistries.ITEM.get(cobblemon("helix_fossil")), 5), false);
        h.assertTrue(rest.getCount() == 4, "expected one fossil in, rest " + rest);
        h.assertTrue(m.structure.getFossilInventory().size() == 1, "fossils inside: " + m.structure.getFossilInventory());
        h.assertTrue(handler.insertItem(0, new ItemStack(BuiltInRegistries.ITEM.get(cobblemon("helix_fossil")), 4), false).getCount() == 4,
                "second fossil accepted while one is in");
        h.assertTrue(handler.extractItem(0, 64, false).isEmpty() && handler.getStackInSlot(0).isEmpty(), "fossil came out");

        // What the client gets with the block update Cobblemon sends: the fossil is in it.
        CompoundTag update = h.getBlockEntity(m.analyzer).getUpdateTag(h.getLevel().registryAccess());
        h.assertTrue(update.getCompound("MultiblockStore").getList("InsertedFossilStacks", 10).size() == 1, "update tag: " + update);

        ArmInteractionPoint point = ArmInteractionPoint.create(h.getLevel(), h.absolutePos(m.analyzer), h.getBlockState(m.analyzer));
        h.assertTrue(point instanceof AllArmInteractionPointTypes.DepositOnlyArmInteractionPoint
                && point.getType() instanceof CobbleArmPoints.FossilAnalyzer, "arm point: " + point);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void restorationTankFillsOneByOne(GameTestHelper h) {
        Machine m = fossilMachine(h);
        IItemHandler handler = items(h, m.tank, Direction.UP);
        h.assertTrue(handler != null, "no tank handler");
        h.assertTrue(handler.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "tank took dirt");
        Integer value = NaturalMaterials.getContent(new ItemStack(Items.HONEY_BOTTLE));
        h.assertTrue(value != null && value > 0, "honey bottle is not organic material: " + value);
        int expected = (128 + value - 1) / value;

        int accepted = 0;
        for (int i = 0; i < expected + 5; i++) {
            ItemStack rest = handler.insertItem(0, new ItemStack(Items.HONEY_BOTTLE, 3), false);
            if (rest.getCount() == 3) {
                break;
            }
            h.assertTrue(rest.getCount() == 2, "more than one bottle per insert: rest " + rest);
            accepted++;
        }
        h.assertTrue(accepted == expected, "accepted " + accepted + " bottles, expected " + expected);
        h.assertTrue(m.structure.getOrganicMaterialInside() == 128, "organic inside " + m.structure.getOrganicMaterialInside());

        int bottles = 0;
        for (int slot = 1; slot < handler.getSlots(); slot++) {
            ItemStack out = handler.extractItem(slot, 64, false);
            h.assertTrue(out.isEmpty() || out.is(Items.GLASS_BOTTLE), "tank gave " + out);
            bottles += out.getCount();
        }
        h.assertTrue(bottles == expected, "glass bottles back " + bottles + ", expected " + expected);
        h.assertTrue(handler.extractItem(0, 64, false).isEmpty(), "input slot gave something");

        CompoundTag update = h.getBlockEntity(m.analyzer).getUpdateTag(h.getLevel().registryAccess());
        h.assertTrue(update.getCompound("MultiblockStore").getInt("OrganicContent") == 128, "update tag: " + update);
        ArmInteractionPoint point = ArmInteractionPoint.create(h.getLevel(), h.absolutePos(m.tank), h.getBlockState(m.tank));
        h.assertTrue(point != null && point.getType() instanceof CobbleArmPoints.RestorationTank, "arm point: " + point);
        h.succeed();
    }

    /**
     * 1.0.4: the eight return slots are full of something else, so a honey bottle's glass bottle has nowhere to go: the tank refuses the
     * bottle (simulated and real), takes no organic material and loses nothing. Once a slot is free it takes it again.
     */
    @GameTest(template = "empty")
    public static void restorationTankRefusesWithoutRoomForTheBottle(GameTestHelper h) {
        Machine m = fossilMachine(h);
        IItemHandler handler = items(h, m.tank, Direction.UP);
        h.assertTrue(handler != null, "no tank handler");
        var slots = ((RestorationTankBlockEntity) h.getBlockEntity(m.tank)).getInv().getItems();
        for (int i = 0; i < slots.size(); i++) {
            slots.set(i, new ItemStack(Items.BOWL, 64));
        }
        ItemStack honey = new ItemStack(Items.HONEY_BOTTLE, 2);
        h.assertTrue(!handler.isItemValid(0, honey), "valid without room for the bottle");
        h.assertTrue(handler.insertItem(0, honey, true).getCount() == 2, "simulation took a bottle without room");
        h.assertTrue(handler.insertItem(0, honey, false).getCount() == 2, "took a bottle without room");
        h.assertTrue(m.structure.getOrganicMaterialInside() == 0, "organic inside " + m.structure.getOrganicMaterialInside());
        // a full stack of glass bottles is no room either; one bottle short of full is
        slots.set(3, new ItemStack(Items.GLASS_BOTTLE, 64));
        h.assertTrue(handler.insertItem(0, honey, false).getCount() == 2, "took a bottle onto 64 glass bottles");
        slots.set(3, new ItemStack(Items.GLASS_BOTTLE, 63));
        h.assertTrue(handler.insertItem(0, honey, false).getCount() == 1, "refused with room for one bottle");
        h.assertTrue(slots.get(3).getCount() == 64, "glass bottles " + slots.get(3));
        h.assertTrue(m.structure.getOrganicMaterialInside() > 0, "no organic material");
        h.succeed();
    }

    // Restoration Tank on organic slurry and Forge Energy (0.9.0, PLAN_090 3)

    /** The accessor of the mixin reads and writes the private counters of Cobblemon's structure. */
    @GameTest(template = "empty")
    public static void fossilMixinsApplied(GameTestHelper h) {
        Machine m = fossilMachine(h);
        IItemHandler handler = items(h, m.tank, Direction.UP);
        h.assertTrue(handler != null, "no tank handler");
        FossilStructureAccessor fields = (FossilStructureAccessor) (Object) m.structure;
        h.assertTrue(fields.factoriomon$organic() == 0, "organic before " + fields.factoriomon$organic());
        for (int i = 0; i < 200 && fields.factoriomon$organic() < 128; i++) {
            handler.insertItem(0, new ItemStack(Items.HONEY_BOTTLE), false);
        }
        h.assertTrue(fields.factoriomon$organic() == 128, "accessor reads " + fields.factoriomon$organic());
        fields.factoriomon$setTimeRemaining(77);
        h.assertTrue(m.structure.getTimeRemaining() == 77, "time remaining " + m.structure.getTimeRemaining());
        h.succeed();
    }

    private static IFluidHandler fluids(GameTestHelper h, BlockPos pos, Direction side) {
        return h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(pos), side);
    }

    private static FluidStack slurry(int amount) {
        return new FluidStack(FmFluids.ORGANIC_SLURRY.get().getSource(), amount);
    }

    @GameTest(template = "empty")
    public static void slurryFillsTank(GameTestHelper h) {
        Machine m = fossilMachine(h);
        IFluidHandler tank = fluids(h, m.tank, Direction.UP);
        if (!FmConfig.on(FmConfig.COMMON.restorationTankSlurry)) {
            h.assertTrue(tank == null, "fluid handler with the flag off");
            h.succeed();
            return;
        }
        h.assertTrue(tank != null, "no fluid handler");
        h.assertTrue(tank.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0,
                "water went in");
        h.assertTrue(tank.fill(slurry(800), IFluidHandler.FluidAction.SIMULATE) == 800, "simulate");
        h.assertTrue(m.structure.getOrganicMaterialInside() == 0, "simulate changed the tank");
        for (int i = 0; i < 4; i++) {
            h.assertTrue(tank.fill(slurry(800), IFluidHandler.FluidAction.EXECUTE) == 800, "fill " + i);
        }
        h.assertTrue(m.structure.getOrganicMaterialInside() == 128, "organic " + m.structure.getOrganicMaterialInside());
        h.assertTrue(tank.fill(slurry(100), IFluidHandler.FluidAction.EXECUTE) == 0, "a full tank took more");
        h.assertTrue(tank.getFluidInTank(0).getAmount() == 3200, "shows " + tank.getFluidInTank(0).getAmount());
        h.assertTrue(tank.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "slurry came out");
        // every part of the multiblock leads to the same tank
        IFluidHandler top = fluids(h, m.tank.above(), Direction.UP);
        h.assertTrue(top != null && top.getFluidInTank(0).getAmount() == 3200, "top part: " + top);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void slurryRefusedWhileRunning(GameTestHelper h) {
        Machine m = fossilMachine(h);
        IFluidHandler tank = fluids(h, m.tank, Direction.UP);
        if (tank == null) {
            h.succeed();
            return;
        }
        FossilStructureAccessor fields = (FossilStructureAccessor) (Object) m.structure;
        fields.factoriomon$setOrganic(10);
        fields.factoriomon$setTimeRemaining(5000);
        h.assertTrue(m.structure.isRunning(), "not running");
        h.assertTrue(tank.fill(slurry(1000), IFluidHandler.FluidAction.EXECUTE) == 0, "a running tank took slurry");
        h.assertTrue(m.structure.getOrganicMaterialInside() == 10, "organic changed to " + m.structure.getOrganicMaterialInside());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void slurryRoundsToPoints(GameTestHelper h) {
        Machine m = fossilMachine(h);
        IFluidHandler tank = fluids(h, m.tank, Direction.UP);
        if (tank == null) {
            h.succeed();
            return;
        }
        h.assertTrue(tank.fill(slurry(30), IFluidHandler.FluidAction.EXECUTE) == 25, "30 mB: took another amount than 25");
        h.assertTrue(m.structure.getOrganicMaterialInside() == 1, "organic " + m.structure.getOrganicMaterialInside());
        h.assertTrue(tank.fill(slurry(24), IFluidHandler.FluidAction.EXECUTE) == 0, "24 mB is not a whole point");
        h.succeed();
    }

    /**
     * With a charged buffer the countdown goes faster, and every stage of Cobblemon (a multiple of 1800)
     * is still landed on, in order: the loop does what Cobblemon's ticker does after our call (one tick down).
     */
    @GameTest(template = "empty")
    public static void powerKeepsStages(GameTestHelper h) {
        Machine m = fossilMachine(h);
        if (!RestorationPower.enabled()) {
            h.assertTrue(h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, h.absolutePos(m.tank), null) == null,
                    "energy capability with the flag off");
            h.succeed();
            return;
        }
        var base = RestorationPower.base((RestorationTankBlockEntity) h.getBlockEntity(m.tank));
        h.assertTrue(base != null, "no base of the tank");
        base.setData(FmAttachments.FE_BUFFER, new dev.factoriomon.automation.FeBuffer(2_000_000, 0, 0));
        FossilStructureAccessor fields = (FossilStructureAccessor) (Object) m.structure;
        fields.factoriomon$setTimeRemaining(14_400);
        List<Integer> stages = new ArrayList<>();
        int ticks = 0;
        while (fields.factoriomon$timeRemaining() > 0 && ticks < 20_000) {
            RestorationPower.speedUp(m.structure, h.getLevel());
            fields.factoriomon$setTimeRemaining(fields.factoriomon$timeRemaining() - 1);
            ticks++;
            int left = fields.factoriomon$timeRemaining();
            if (left % 1800 == 0) {
                stages.add(left);
            }
        }
        h.assertTrue(stages.equals(List.of(12_600, 10_800, 9_000, 7_200, 5_400, 3_600, 1_800, 0)), "stages " + stages);
        h.assertTrue(ticks <= 3_600, "took " + ticks + " ticks");
        h.succeed();
    }

    // Display case

    @GameTest(template = "empty")
    public static void displayCaseHoldsOneTakenFromBelow(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        h.setBlock(pos, CobblemonBlocks.DISPLAY_CASE);
        DisplayCaseBlockEntity display = (DisplayCaseBlockEntity) h.getBlockEntity(pos);
        IItemHandler top = items(h, pos, Direction.UP);
        IItemHandler bottom = items(h, pos, Direction.DOWN);
        h.assertTrue(top != null && bottom != null, "no display case handler");
        h.assertTrue(top.insertItem(0, new ItemStack(Items.DIAMOND, 5), false).getCount() == 4, "not exactly one item in");
        h.assertTrue(top.insertItem(0, new ItemStack(Items.EMERALD), false).getCount() == 1, "second item in");
        h.assertTrue(top.extractItem(0, 64, false).isEmpty(), "taken from above");
        h.assertTrue(display.getItem(0).is(Items.DIAMOND), "display shows " + display.getItem(0));
        h.assertTrue(bottom.extractItem(0, 64, false).is(Items.DIAMOND), "not taken from below");
        h.assertTrue(display.getItem(0).isEmpty(), "display still shows " + display.getItem(0));
        ArmInteractionPoint point = ArmInteractionPoint.create(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos));
        h.assertTrue(point == null || point.getType().getClass().getEnclosingClass() != CobbleArmPoints.class,
                "display case got a FactorioMon arm point: " + point);
        h.succeed();
    }

    // A real contraption: piston, gilded chest and harvester over a row of crops

    /**
     * Seven poles behind a piston facing east; in front a gilded chest with a harvester on its north side, turned
     * sideways as apricorn farms need it (behind a harvester facing its way would come its own anchor block, which
     * cannot pass an apricorn). The harvester runs along z=1 over: ripe apricorn (leaves at z=0), green apricorn,
     * ripe berry bush, growing bush, ripe wheat, ripe hearty grains. At full extension the chest is placed at x=15.
     */
    @GameTest(template = "field", timeoutTicks = 600)
    public static void pistonHarvesterFillsGildedChest(GameTestHelper h) {
        int y = 2;
        for (int x = 0; x <= 6; x++) {
            h.setBlock(new BlockPos(x, y, 2), AllBlocks.PISTON_EXTENSION_POLE.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST));
        }
        BlockPos piston = new BlockPos(7, y, 2);
        BlockState pistonState = AllBlocks.MECHANICAL_PISTON.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST);
        h.setBlock(piston, pistonState);
        Direction.Axis axis = ((DirectionalAxisKineticBlock) pistonState.getBlock()).getRotationAxis(pistonState);
        BlockPos motor = axis == Direction.Axis.Y ? piston.above() : piston.south();
        Direction motorFacing = axis == Direction.Axis.Y ? Direction.DOWN : Direction.NORTH;
        h.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, motorFacing));

        BlockPos chest = new BlockPos(8, y, 2);
        h.setBlock(chest, CobblemonBlocks.GILDED_CHEST);
        ItemHandlerHelper.insertItem(items(h, chest, null), new ItemStack(Items.COBBLESTONE, 7), false);
        h.setBlock(new BlockPos(8, y, 1), AllBlocks.MECHANICAL_HARVESTER.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));

        // On the other side of the chest: a bud and a cluster of tumblestone, both with a collision box
        h.setBlock(new BlockPos(8, y, 3), AllBlocks.MECHANICAL_HARVESTER.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        BlockPos bud = tumblestone(h, new BlockPos(9, y, 3), CobblemonBlocks.MEDIUM_BUDDING_TUMBLESTONE);
        BlockPos cluster = tumblestone(h, new BlockPos(12, y, 3), CobblemonBlocks.TUMBLESTONE_CLUSTER);

        BlockPos ripeApricorn = apricorn(h, new BlockPos(9, y, 1), CobbleHarvest.APRICORN_RIPE);
        BlockPos greenApricorn = apricorn(h, new BlockPos(10, y, 1), 1);
        BlockPos ripeBerry = berry(h, new BlockPos(11, y, 1), CobbleHarvest.BERRY_RIPE, "cobblemon:oran_berry", "cobblemon:oran_berry", "cobblemon:pecha_berry");
        BlockPos greenBerry = berry(h, new BlockPos(12, y, 1), 4, "cobblemon:oran_berry");
        BlockPos wheat = new BlockPos(13, y, 1);
        h.setBlock(wheat.below(), Blocks.FARMLAND);
        h.setBlock(wheat, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        BlockPos grainsPos = grains(h, new BlockPos(14, y - 1, 1), CobbleHarvest.GRAINS_RIPE);

        String[] assembled = {""};
        h.runAfterDelay(3, () -> assembled[0] = snapshot(h, y));
        int[] rpm = {64};
        h.runAfterDelay(1, () -> motor(h, motor).generatedSpeed.setValue(rpm[0]));
        h.runAfterDelay(20, () -> {
            // Create turns the rotation into a direction by the piston's axis; flip once if it went nowhere.
            if (h.getBlockEntity(piston) instanceof MechanicalPistonBlockEntity be && be.offset == 0 && !be.running) {
                rpm[0] = -rpm[0];
                motor(h, motor).generatedSpeed.setValue(rpm[0]);
            }
        });

        BlockPos end = new BlockPos(15, y, 2);
        h.succeedWhen(() -> {
            h.assertBlockPresent(CobblemonBlocks.GILDED_CHEST, end);
            IItemHandler inside = items(h, end, null);
            h.assertTrue(inside != null, "no chest at the end");
            List<ItemStack> got = stacks(inside);
            h.assertTrue(countIn(inside, Items.COBBLESTONE) == 7, "chest lost its cobblestone: " + got);
            h.assertTrue(countIn(inside, BuiltInRegistries.ITEM.get(cobblemon("red_apricorn"))) >= 1, "no apricorn: " + got + "; after assembly " + assembled[0] + "; now " + snapshot(h, y));
            h.assertTrue(countIn(inside, BuiltInRegistries.ITEM.get(cobblemon("oran_berry"))) == 2
                    && countIn(inside, BuiltInRegistries.ITEM.get(cobblemon("pecha_berry"))) == 1, "berries: " + got);
            h.assertTrue(countIn(inside, Items.WHEAT) >= 1, "no wheat: " + got);
            h.assertTrue(countIn(inside, BuiltInRegistries.ITEM.get(cobblemon("hearty_grains"))) >= 2, "no hearty grains: " + got);

            h.assertTrue(countIn(inside, CobblemonItems.TUMBLESTONE) == 3, "tumblestone: " + got);
            h.assertTrue(h.getBlockState(cluster).getBlock() instanceof TumblestoneBlock stone && stone.getStage() < TumblestoneBlock.MAX_STAGE, "cluster: " + h.getBlockState(cluster));
            h.assertTrue(h.getBlockState(bud).getBlock() instanceof TumblestoneBlock, "bud: " + h.getBlockState(bud));

            h.assertBlockProperty(ripeApricorn, BlockStateProperties.AGE_3, 0);
            h.assertBlockProperty(greenApricorn, BlockStateProperties.AGE_3, 1);
            h.assertBlockPresent(CobblemonBlocks.APRICORN_LEAVES, ripeApricorn.north());
            h.assertBlockPresent(CobblemonBlocks.APRICORN_LEAVES, greenApricorn.north());
            h.assertBlockProperty(ripeBerry, BerryBlock.Companion.getAGE(), CobbleHarvest.BERRY_AFTER_HARVEST);
            h.assertBlockProperty(greenBerry, BerryBlock.Companion.getAGE(), 4);
            // Create's own replanting: age 0 if the seedling may stay there (light), else air.
            h.assertFalse(h.getBlockState(wheat).is(Blocks.WHEAT) && h.getBlockState(wheat).getValue(CropBlock.AGE) == 7, "wheat not cut");
            h.assertBlockProperty(grainsPos, HeartyGrainsBlock.Companion.getAGE(), CobbleHarvest.GRAINS_AFTER_HARVEST);
            h.assertBlockNotPresent(CobblemonBlocks.HEARTY_GRAINS, grainsPos.above());
            h.assertEntityNotPresent(EntityType.ITEM);
        });
    }

    // Helpers

    private static String snapshot(GameTestHelper h, int y) {
        StringBuilder out = new StringBuilder();
        for (int x = 9; x <= 14; x++) {
            out.append(x).append(':');
            for (BlockPos p : List.of(new BlockPos(x, y, 0), new BlockPos(x, y, 1), new BlockPos(x, y + 1, 1), new BlockPos(x, y - 1, 1))) {
                out.append(' ').append(BuiltInRegistries.BLOCK.getKey(h.getBlockState(p).getBlock()).getPath());
            }
            out.append("; ");
        }
        AABB box = new AABB(h.absolutePos(BlockPos.ZERO)).inflate(20);
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box)
                .forEach(e -> out.append(" item ").append(e.getItem()).append('@').append(h.relativePos(e.blockPosition())));
        return out.toString();
    }

    /** An apricorn on the south side of persistent apricorn leaves. */
    private static BlockPos apricorn(GameTestHelper h, BlockPos pos, int age) {
        h.setBlock(pos.north(), CobblemonBlocks.APRICORN_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        h.setBlock(pos, CobblemonBlocks.RED_APRICORN.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.AGE_3, age));
        h.assertBlockPresent(CobblemonBlocks.RED_APRICORN, pos);
        return pos;
    }

    /** A rooted oran bush (it lives without soil) whose growth points are {@code points}. */
    private static BlockPos berry(GameTestHelper h, BlockPos pos, int age, String... points) {
        h.setBlock(pos, CobblemonBlocks.ORAN_BERRY.defaultBlockState()
                .setValue(BerryBlock.Companion.getIS_ROOTED(), true)
                .setValue(BerryBlock.Companion.getAGE(), age));
        BerryBlockEntity bush = (BerryBlockEntity) h.getBlockEntity(pos);
        var registries = h.getLevel().registryAccess();
        CompoundTag tag = bush.saveWithoutMetadata(registries);
        ListTag list = new ListTag();
        for (String point : points) {
            list.add(StringTag.valueOf(point));
        }
        tag.put("GrowthPoints", list);
        bush.loadWithComponents(tag, registries);
        return pos;
    }

    /** Mud at {@code soil}, hearty grains of {@code age} above it in two halves; returns the lower half. */
    private static BlockPos grains(GameTestHelper h, BlockPos soil, int age) {
        BlockPos lower = soil.above();
        h.setBlock(soil, Blocks.MUD);
        var half = HeartyGrainsBlock.Companion.getHALF();
        BlockState state = CobblemonBlocks.HEARTY_GRAINS.defaultBlockState().setValue(HeartyGrainsBlock.Companion.getAGE(), age);
        h.setBlock(lower, state.setValue(half, DoubleBlockHalf.LOWER));
        h.setBlock(lower.above(), state.setValue(half, DoubleBlockHalf.UPPER));
        h.assertBlockPresent(CobblemonBlocks.HEARTY_GRAINS, lower);
        h.assertBlockPresent(CobblemonBlocks.HEARTY_GRAINS, lower.above());
        return lower;
    }

    record Machine(BlockPos analyzer, BlockPos tank, FossilMultiblockStructure structure) {
    }

    /** Analyzer, monitor on top of it, restoration tank (two halves) east of it, formed as Cobblemon does on placement. */
    static Machine fossilMachine(GameTestHelper h) {
        BlockPos analyzer = new BlockPos(2, 2, 2);
        BlockPos tank = analyzer.east();
        h.setBlock(analyzer, CobblemonBlocks.FOSSIL_ANALYZER);
        h.setBlock(analyzer.above(), CobblemonBlocks.MONITOR);
        var part = RestorationTankBlock.Companion.getPART();
        h.setBlock(tank, CobblemonBlocks.RESTORATION_TANK.defaultBlockState().setValue(part, RestorationTankBlock.TankPart.BOTTOM));
        h.setBlock(tank.above(), CobblemonBlocks.RESTORATION_TANK.defaultBlockState().setValue(part, RestorationTankBlock.TankPart.TOP));
        FossilAnalyzerBlockEntity be = (FossilAnalyzerBlockEntity) h.getBlockEntity(analyzer);
        var builder = be.getMultiblockBuilder();
        h.assertTrue(builder != null, "analyzer has no multiblock builder");
        builder.validate(h.getLevel());
        if (!(be.getMultiblockStructure() instanceof FossilMultiblockStructure structure)) {
            throw new GameTestAssertException("fossil machine did not form: " + be.getMultiblockStructure());
        }
        h.assertTrue(((RestorationTankBlockEntity) h.getBlockEntity(tank)).getMultiblockStructure() == structure, "tank not in the machine");
        return new Machine(analyzer, tank, structure);
    }

    /**
     * A Mechanical Arm; with {@code rpm} also a cogwheel south of it (the arm's base is a cog) on a creative motor,
     * turning from the next tick.
     */
    private static ArmBlockEntity placeArm(GameTestHelper h, BlockPos pos, int rpm) {
        h.setBlock(pos, AllBlocks.MECHANICAL_ARM.getDefaultState());
        if (rpm != 0) {
            BlockPos cog = pos.south();
            BlockPos motor = cog.below();
            h.setBlock(cog, AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
            h.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.UP));
            h.runAfterDelay(1, () -> motor(h, motor).generatedSpeed.setValue(rpm));
        }
        return (ArmBlockEntity) h.getBlockEntity(pos);
    }

    /** Gives the arm its targets as Create stores them after a player picks them with the arm item. */
    private static void setArmPoints(GameTestHelper h, ArmBlockEntity arm, ArmInteractionPoint... points) {
        var registries = h.getLevel().registryAccess();
        CompoundTag tag = arm.saveWithoutMetadata(registries);
        ListTag list = new ListTag();
        for (ArmInteractionPoint point : points) {
            list.add(point.serialize(arm.getBlockPos()));
        }
        tag.put("InteractionPoints", list);
        arm.loadWithComponents(tag, registries);
    }

    private static CreativeMotorBlockEntity motor(GameTestHelper h, BlockPos pos) {
        if (h.getBlockEntity(pos) instanceof CreativeMotorBlockEntity motor) {
            return motor;
        }
        throw new GameTestAssertException("no creative motor at " + pos);
    }

    private static IItemHandler items(GameTestHelper h, BlockPos pos, Direction side) {
        ServerLevel level = h.getLevel();
        return level.getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(pos), side);
    }

    private static List<Direction> sides() {
        List<Direction> sides = new ArrayList<>(Arrays.asList(Direction.values()));
        sides.add(null);
        return sides;
    }

    private static List<PokemonEntity> pokemonAround(GameTestHelper h) {
        AABB box = new AABB(h.absolutePos(BlockPos.ZERO)).inflate(16);
        return h.getLevel().getEntitiesOfClass(PokemonEntity.class, box);
    }

    private static ResourceLocation cobblemon(String path) {
        return ResourceLocation.fromNamespaceAndPath("cobblemon", path);
    }

    private static int count(List<ItemStack> stacks, ResourceLocation id) {
        Item item = BuiltInRegistries.ITEM.get(id);
        return stacks.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static int countIn(IItemHandler handler, Item item) {
        return stacks(handler).stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static List<ItemStack> stacks(IItemHandler handler) {
        List<ItemStack> list = new ArrayList<>();
        for (int i = 0; i < handler.getSlots(); i++) {
            if (!handler.getStackInSlot(i).isEmpty()) {
                list.add(handler.getStackInSlot(i).copy());
            }
        }
        return list;
    }

    private static boolean sameStacks(List<ItemStack> a, List<ItemStack> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (!ItemStack.matches(a.get(i), b.get(i))) {
                return false;
            }
        }
        return true;
    }

    private static int countSlots(CampfireBlockEntity pot, int from, int to, Item item) {
        int n = 0;
        for (int slot = from; slot <= to; slot++) {
            if (pot.getItem(slot).is(item)) {
                n += pot.getItem(slot).getCount();
            }
        }
        return n;
    }

    private static List<ItemStack> potItems(CampfireBlockEntity pot) {
        List<ItemStack> list = new ArrayList<>();
        for (int slot = 0; slot <= 12; slot++) {
            list.add(pot.getItem(slot));
        }
        return list;
    }
}
