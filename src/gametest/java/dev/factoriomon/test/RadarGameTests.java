package dev.factoriomon.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import dev.factoriomon.automation.RadarEnergyStorage;
import dev.factoriomon.content.worker.PokeGeneratorBlockEntity;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmComponents;
import dev.factoriomon.registry.FmItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class RadarGameTests {
    @GameTest(template = "empty")
    public static void radarCharge(GameTestHelper h) {
        ItemStack stack = FmItems.RADAR.asStack();
        var energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        h.assertTrue(energy != null && energy.canReceive() && !energy.canExtract(), "FE capability");
        h.assertTrue(stack.getMaxStackSize() == 1 && energy.getEnergyStored() == 0, "Empty radar");
        h.assertTrue(energy.receiveEnergy(20_000, true) == 10_000 && energy.getEnergyStored() == 0, "Simulation");
        for (int i = 0; i < 100; i++) energy.receiveEnergy(10_000, false);
        h.assertTrue(energy.getEnergyStored() == 1_000_000 && energy.receiveEnergy(1, false) == 0, "Capacity");
        var copy = ItemStack.parseOptional(h.getLevel().registryAccess(),
                (net.minecraft.nbt.CompoundTag) stack.save(h.getLevel().registryAccess()));
        var stored = new RadarEnergyStorage(copy);
        h.assertTrue(stored.spend(RadarEnergyStorage.MAP_TICK) && stored.spend(RadarEnergyStorage.BEAM)
                && stored.getEnergyStored() == 974_980, "Persistence and spending");
        h.assertTrue(!stored.spend(974_981) && !stored.spend(-1) && stored.getEnergyStored() == 974_980, "Invalid cost");
        h.assertTrue(energy.getEnergyStored() == 1_000_000, "Stack isolation");
        h.assertTrue(h.getLevel().getRecipeManager().byKey(dev.factoriomon.FactorioMon.id(
                "sequenced_assembly/pokemon_radar")).isPresent(), "Radar assembly");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void radarChargesFromGenerator(GameTestHelper h) {
        var pos = new net.minecraft.core.BlockPos(1, 2, 1);
        h.setBlock(pos, dev.factoriomon.registry.FmBlocks.POKE_GENERATOR.get());
        var generator = (dev.factoriomon.content.worker.PokeGeneratorBlockEntity) h.getBlockEntity(pos);
        generator.setStored(16_000);
        var player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack stack = FmItems.RADAR.asStack();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        var energy = new RadarEnergyStorage(stack);
        h.useBlock(pos, player);
        h.assertTrue(energy.getEnergyStored() == 16_000, "Charge after one use: " + energy.getEnergyStored());
        h.assertTrue(generator.energyCapability(null).getEnergyStored() == 0, "The energy left the generator");
        h.useBlock(pos, player);
        h.assertTrue(energy.getEnergyStored() == 16_000, "An empty generator gives nothing");
        h.succeed();
    }

    /** 1.4.0: on a Depot that touches the generator; the charge it had stays, and a Depot further away gets nothing. */
    @GameTest(template = "empty")
    public static void radarChargesOnDepot(GameTestHelper h) {
        var pos = new BlockPos(1, 2, 1);
        h.setBlock(pos, FmBlocks.POKE_GENERATOR.get());
        h.setBlock(pos.east(), AllBlocks.DEPOT.get());
        h.setBlock(pos.north(), AllBlocks.DEPOT.get());
        h.setBlock(pos.above(2), AllBlocks.DEPOT.get());
        var generator = (PokeGeneratorBlockEntity) h.getBlockEntity(pos);
        generator.setStored(16_000);
        ItemStack near = radar(RadarEnergyStorage.CAPACITY - 4_000);
        ((DepotBlockEntity) h.getBlockEntity(pos.east())).setHeldItem(near);
        ((DepotBlockEntity) h.getBlockEntity(pos.north())).setHeldItem(new ItemStack(Items.IRON_INGOT, 5));
        ((DepotBlockEntity) h.getBlockEntity(pos.above(2))).setHeldItem(radar(100));
        h.runAfterDelay(15, () -> {
            var held = ((DepotBlockEntity) h.getBlockEntity(pos.east())).getHeldItem();
            h.assertTrue(charge(held) == RadarEnergyStorage.CAPACITY, "Charge on the Depot: " + charge(held));
            h.assertTrue(generator.energyCapability(null).getEnergyStored() == 12_000, "Only what the radar took left the generator: "
                    + generator.energyCapability(null).getEnergyStored());
            h.assertTrue(ItemStack.matches(((DepotBlockEntity) h.getBlockEntity(pos.north())).getHeldItem(), new ItemStack(Items.IRON_INGOT, 5)), "Other items stay");
            h.assertTrue(charge(((DepotBlockEntity) h.getBlockEntity(pos.above(2))).getHeldItem()) == 100, "A Depot apart gets nothing");
            h.succeed();
        });
    }

    /** Create: New Age charges items that hold energy; this guards the radar against a change there. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void radarChargesUnderEnergiser(GameTestHelper h) {
        if (!ModList.get().isLoaded("create_new_age")) {
            h.succeed();
            return;
        }
        var depotPos = new BlockPos(1, 2, 1);
        var top = depotPos.above(2);
        energiser(h, top);
        h.setBlock(depotPos, AllBlocks.DEPOT.get());
        ((DepotBlockEntity) h.getBlockEntity(depotPos)).setHeldItem(radar(500_000));
        h.onEachTick(() -> feed(h, top));
        h.runAfterDelay(60, () -> {
            int first = charge(((DepotBlockEntity) h.getBlockEntity(depotPos)).getHeldItem());
            h.assertTrue(first > 500_000, "The Energiser charges the radar: " + first);
            ((DepotBlockEntity) h.getBlockEntity(depotPos)).setHeldItem(radar(RadarEnergyStorage.CAPACITY - 50));
        });
        h.runAfterDelay(120, () -> {
            var held = ((DepotBlockEntity) h.getBlockEntity(depotPos)).getHeldItem();
            h.assertTrue(held.is(FmItems.RADAR.get()) && charge(held) == RadarEnergyStorage.CAPACITY, "Full: " + held + " " + charge(held));
            h.succeed();
        });
    }

    /** The Ponder scene says a generator beside the Energiser is enough. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void generatorPowersEnergiser(GameTestHelper h) {
        if (!ModList.get().isLoaded("create_new_age")) {
            h.succeed();
            return;
        }
        var depotPos = new BlockPos(1, 2, 1);
        energiser(h, depotPos.above(2));
        h.setBlock(depotPos, AllBlocks.DEPOT.get());
        ((DepotBlockEntity) h.getBlockEntity(depotPos)).setHeldItem(radar(500_000));
        h.setBlock(depotPos.above(2).east(), FmBlocks.POKE_GENERATOR.get());
        ((PokeGeneratorBlockEntity) h.getBlockEntity(depotPos.above(2).east())).setStored(16_000);
        h.succeedWhen(() -> {
            int now = charge(((DepotBlockEntity) h.getBlockEntity(depotPos)).getHeldItem());
            h.assertTrue(now > 500_000, "No energy from the generator: " + now);
        });
    }

    /** On a belt the radar stops under the Energiser and goes on once it is full. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void radarChargesOnBelt(GameTestHelper h) {
        if (!ModList.get().isLoaded("create_new_age")) {
            h.succeed();
            return;
        }
        var start = new BlockPos(0, 2, 1);
        var end = new BlockPos(2, 2, 1);
        var shaft = AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
        h.setBlock(start, shaft);
        h.setBlock(end, shaft);
        BeltConnectorItem.createBelts(h.getLevel(), h.absolutePos(start), h.absolutePos(end));
        h.setBlock(start.south(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        var top = new BlockPos(1, 4, 1);
        energiser(h, top);
        boolean[] seen = {false};
        h.runAfterDelay(5, () -> {
            var belt = (BeltBlockEntity) h.getBlockEntity(start);
            float speed = belt.getSpeed();
            h.assertTrue(speed != 0, "The belt runs");
            var from = belt.getDirectionAwareBeltMovementSpeed() > 0 ? start : end;
            var handler = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(from), Direction.UP);
            h.assertTrue(handler.insertItem(0, radar(RadarEnergyStorage.CAPACITY - 3_000), false).isEmpty(), "On the belt");
        });
        h.onEachTick(() -> {
            feed(h, top);
            var controller = ((BeltBlockEntity) h.getBlockEntity(start)).getControllerBE();
            if (controller == null || controller.getInventory() == null) {
                return;
            }
            for (var item : controller.getInventory().getTransportedItems()) {
                int now = charge(item.stack);
                seen[0] |= now > RadarEnergyStorage.CAPACITY - 3_000 && now < RadarEnergyStorage.CAPACITY && item.locked;
            }
        });
        h.succeedWhen(() -> {
            var dropped = h.getEntities(net.minecraft.world.entity.EntityType.ITEM).stream()
                    .filter(e -> e.getItem().is(FmItems.RADAR.get())).findFirst();
            h.assertTrue(seen[0] && dropped.isPresent() && charge(dropped.get().getItem()) == RadarEnergyStorage.CAPACITY,
                    "Held while charging: " + seen[0] + ", left the belt: " + dropped.map(e -> charge(e.getItem())));
        });
    }

    private static void energiser(GameTestHelper h, BlockPos pos) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create_new_age", "basic_energiser"));
        h.setBlock(pos, block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        h.setBlock(pos.south(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        ((CreativeMotorBlockEntity) h.getBlockEntity(pos.south())).getBehaviour(ScrollValueBehaviour.TYPE).setValue(128);
    }

    private static void feed(GameTestHelper h, BlockPos energiser) {
        var energy = h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, h.absolutePos(energiser), Direction.UP);
        if (energy != null) {
            energy.receiveEnergy(10_000, false);
        }
    }

    private static ItemStack radar(int energy) {
        ItemStack stack = FmItems.RADAR.asStack();
        stack.set(FmComponents.RADAR_FE.get(), energy);
        return stack;
    }

    private static int charge(ItemStack stack) {
        return new RadarEnergyStorage(stack).getEnergyStored();
    }
}
