package dev.factoriomon.test;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.config.VatPowerSource;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity;
import dev.factoriomon.content.vat.VatMath;
import dev.factoriomon.content.worker.PokeFreezerBlockEntity;
import dev.factoriomon.content.worker.PokeHearthBlockEntity;
import dev.factoriomon.content.worker.PokeSpringBlockEntity;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.UUID;

/** 1.1.0 (PLAN_110 15): the Poké Spring, the Poké Freezer, and the Poké Hearth under a vat that runs on energy. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class PokeWaterGameTests {
    private static final BlockPos POS = PokeDynamoGameTests.PASTURE.east();
    private static final int SETTLE = PokeDynamoGameTests.SETTLE;

    private PokeWaterGameTests() {
    }

    private static void crew(GameTestHelper h, PokemonPastureBlockEntity pasture, String pokemon) {
        UUID owner = UUID.randomUUID();
        for (int i = 0; i < 4; i++) {
            PokeDynamoGameTests.send(h, pasture, owner, pokemon);
        }
    }

    /** Ice and a bucket of lava in a real Basin without heat make obsidian; half a bucket does not. */
    @GameTest(template = "empty")
    public static void iceAndLavaMakeObsidian(GameTestHelper h) {
        var holder = h.getLevel().getRecipeManager().byKey(FactorioMon.id("mixing/obsidian_from_ice"));
        h.assertTrue(holder.isPresent(), "the recipe is not loaded");
        var recipe = holder.orElseThrow().value();
        h.setBlock(POS, AllBlocks.BASIN.getDefaultState());
        BasinBlockEntity basin = (BasinBlockEntity) h.getBlockEntity(POS);
        var items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(POS), Direction.UP);
        var tanks = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(POS), Direction.UP);
        h.assertTrue(ItemHandlerHelper.insertItem(items, new ItemStack(Items.ICE), false).isEmpty(), "the basin refused the ice");
        tanks.fill(new FluidStack(Fluids.LAVA, 500), FluidAction.EXECUTE);
        h.assertFalse(BasinRecipe.match(basin, recipe), "obsidian from half a bucket of lava");
        tanks.fill(new FluidStack(Fluids.LAVA, 500), FluidAction.EXECUTE);
        h.assertTrue(BasinRecipe.match(basin, recipe) && BasinRecipe.apply(basin, recipe), "no obsidian from ice and lava");
        h.assertTrue(basin.getOutputInventory().getStackInSlot(0).is(Items.OBSIDIAN), "made " + basin.getOutputInventory().getStackInSlot(0));
        h.assertTrue(basin.getInputInventory().getStackInSlot(0).isEmpty(), "the ice was not used up");
        h.succeed();
    }

    /** Ice, a snow block and a bucket in a real Basin make one Powder Snow Bucket and leave nothing behind. */
    @GameTest(template = "empty")
    public static void iceMakesPowderSnow(GameTestHelper h) {
        var holder = h.getLevel().getRecipeManager().byKey(FactorioMon.id("mixing/powder_snow_bucket"));
        h.assertTrue(holder.isPresent(), "the recipe is not loaded");
        var recipe = holder.orElseThrow().value();
        h.setBlock(POS, AllBlocks.BASIN.getDefaultState());
        BasinBlockEntity basin = (BasinBlockEntity) h.getBlockEntity(POS);
        var items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(POS), Direction.UP);
        ItemHandlerHelper.insertItem(items, new ItemStack(Items.BUCKET), false);
        ItemHandlerHelper.insertItem(items, new ItemStack(Items.SNOW_BLOCK), false);
        h.assertFalse(BasinRecipe.match(basin, recipe), "powder snow without ice");
        ItemHandlerHelper.insertItem(items, new ItemStack(Items.ICE), false);
        h.assertTrue(BasinRecipe.match(basin, recipe) && BasinRecipe.apply(basin, recipe), "no powder snow from ice");
        h.assertTrue(basin.getOutputInventory().getStackInSlot(0).is(Items.POWDER_SNOW_BUCKET), "made " + basin.getOutputInventory().getStackInSlot(0));
        for (int i = 0; i < basin.getInputInventory().getSlots(); i++) {
            h.assertTrue(basin.getInputInventory().getStackInSlot(i).isEmpty(), "left over: " + basin.getInputInventory().getStackInSlot(i));
        }
        h.succeed();
    }

    private static void click(GameTestHelper h, Player player) {
        BlockPos pos = h.absolutePos(POS);
        h.getBlockState(POS).useItemOn(player.getMainHandItem(), h.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter(), Direction.NORTH, pos, false));
    }

    /** The tank fills at the promised rate, a tank on top gets the water, a full spring rests and eats nothing. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void springFillsTheTankAbove(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        h.setBlock(POS, FmBlocks.POKE_SPRING.getDefaultState());
        PokeSpringBlockEntity spring = (PokeSpringBlockEntity) h.getBlockEntity(POS);
        spring.crew().insertFeed(new ItemStack(CobblemonItems.ORAN_BERRY, 8), false);
        crew(h, pasture, "blastoise level=50");
        int[] before = new int[1];
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    h.assertTrue(spring.crew().workers().size() == 4 && spring.crew().power() > 0, "workers " + spring.crew().workers());
                    spring.tank().drain(4000, FluidAction.EXECUTE);
                    before[0] = spring.tank().getFluidAmount();
                })
                .thenIdle(40).thenExecute(() -> {
                    double expected = 40 * WorkerRate.water(spring);
                    int made = spring.tank().getFluidAmount() - before[0];
                    h.assertTrue(Math.abs(made - expected) <= WorkerRate.water(spring) + 1, "made " + made + " mB, expected " + expected);
                    h.setBlock(POS.above(), AllBlocks.FLUID_TANK.getDefaultState());
                })
                .thenIdle(40).thenExecute(() -> {
                    int above = ((FluidTankBlockEntity) h.getBlockEntity(POS.above())).getTankInventory().getFluidAmount();
                    h.assertTrue(above > 0, "the tank above got nothing");
                    h.setBlock(POS.above(), Blocks.AIR);
                    spring.tank().fill(new FluidStack(Fluids.WATER, 4000), FluidAction.EXECUTE);
                    before[0] = foodTicks(h, spring);
                })
                .thenIdle(40).thenExecute(() -> {
                    h.assertTrue(foodTicks(h, spring) == before[0], "a full spring eats");
                    Player player = h.makeMockPlayer(GameType.SURVIVAL);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
                    click(h, player);
                    h.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET), "the bucket is " + player.getMainHandItem());
                })
                .thenSucceed();
    }

    private static int foodTicks(GameTestHelper h, PokeSpringBlockEntity spring) {
        return spring.saveWithFullMetadata(h.getLevel().registryAccess()).getInt("FoodTicks");
    }

    @GameTest(template = "empty", timeoutTicks = 900)
    public static void freezerMakesIce(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        h.setBlock(POS, FmBlocks.POKE_FREEZER.getDefaultState());
        PokeFreezerBlockEntity freezer = (PokeFreezerBlockEntity) h.getBlockEntity(POS);
        BlockPos abs = h.absolutePos(POS);
        var fluid = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, abs, Direction.UP);
        var items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.DOWN);
        h.assertTrue(fluid.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE) == 0, "lava went in");
        h.assertTrue(fluid.fill(new FluidStack(Fluids.WATER, 2500), FluidAction.EXECUTE) == 2500, "water refused");
        h.assertTrue(items.insertItem(0, new ItemStack(CobblemonItems.ORAN_BERRY, 8), false).isEmpty(), "berries refused");
        h.assertTrue(items.insertItem(4, new ItemStack(Items.ICE), false).getCount() == 1, "automation put ice in");
        crew(h, pasture, "glaceon level=100");
        h.startSequence()
                .thenIdle(SETTLE + 100).thenExecute(() -> {
                    h.assertTrue(freezer.ice().getCount() == 2 && freezer.tank().getFluidAmount() == 500,
                            "ice " + freezer.ice().getCount() + ", water " + freezer.tank().getFluidAmount() + ", power " + freezer.crew().power());
                    CompoundTag tag = freezer.saveWithFullMetadata(h.getLevel().registryAccess());
                    PokeFreezerBlockEntity copy = new PokeFreezerBlockEntity(freezer.getType(), abs, freezer.getBlockState());
                    copy.loadWithComponents(tag, h.getLevel().registryAccess());
                    h.assertTrue(copy.ice().getCount() == 2 && copy.tank().getFluidAmount() == 500 && copy.crew().workers().equals(freezer.crew().workers()), "not saved: " + tag);
                    h.assertTrue(items.extractItem(0, 1, false).isEmpty(), "automation took a berry");
                    h.assertTrue(items.extractItem(4, 1, false).is(Items.ICE), "automation could not take the ice");
                    Player player = h.makeMockPlayer(GameType.SURVIVAL);
                    click(h, player);
                    h.assertTrue(player.getInventory().countItem(Items.ICE) == 1 && freezer.ice().isEmpty(), "the empty hand got no ice");
                    freezer.tank().fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE);
                })
                .thenIdle(80).thenExecute(() -> {
                    h.assertTrue(freezer.ice().getCount() == 1, "no more ice");
                    h.setBlock(POS, Blocks.AIR);
                    h.assertItemEntityCountIs(Items.ICE, POS, 2, 1);
                })
                .thenSucceed();
    }

    /** With Create: New Age the vat takes energy by default; Fire Pokémon must still heat it, a Blaze Burner must not. */
    @GameTest(template = "empty", batch = "poke_hearth_energy_vat", timeoutTicks = 300)
    public static void hearthHeatsAnEnergyVat(GameTestHelper h) {
        VatPowerSource before = FmConfig.SERVER.vatPowerSource.get();
        FmConfig.SERVER.vatPowerSource.set(VatPowerSource.ENERGY);
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        h.setBlock(POS, FmBlocks.POKE_HEARTH.getDefaultState().setValue(dev.factoriomon.content.worker.PokeHearthBlock.BURNER, true));
        ((PokeHearthBlockEntity) h.getBlockEntity(POS)).crew().insertFeed(new ItemStack(CobblemonItems.ORAN_BERRY, 8), false);
        h.setBlock(POS.above(), FmBlocks.APOTHECARY_VAT.getDefaultState());
        ApothecaryVatBlockEntity vat = (ApothecaryVatBlockEntity) h.getBlockEntity(POS.above());
        crew(h, pasture, "charizard level=100");
        h.runAfterDelay(SETTLE, () -> {
            int tier = vat.tier();
            boolean heated = vat.heated();
            h.setBlock(POS, AllBlocks.BLAZE_BURNER.getDefaultState().setValue(com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HEAT_LEVEL,
                    com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel.KINDLED));
            h.runAfterDelay(3, () -> {
                int burner = vat.tier();
                FmConfig.SERVER.vatPowerSource.set(before);
                h.assertTrue(tier == VatMath.SUPERHEAT_TIER && heated, "tier over the hearth: " + tier);
                h.assertTrue(burner == 0, "tier over a Blaze Burner in mode ENERGY: " + burner);
                h.succeed();
            });
        });
    }

    private static final class WorkerRate {
        static double water(PokeSpringBlockEntity spring) {
            return dev.factoriomon.content.worker.WorkerMath.waterPerTick(spring.crew().power(), FmConfig.workers());
        }
    }
}
