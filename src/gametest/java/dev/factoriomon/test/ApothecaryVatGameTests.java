package dev.factoriomon.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllFluids;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import dev.factoriomon.config.CookingMode;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.config.VatPowerSource;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity.Status;
import dev.factoriomon.content.vat.VatMath;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.List;

/**
 * The Apothecary Vat and the unheated medicine of 0.7.0 (DESIGN.md 22) inside a running server, in both cooking modes.
 * Layout in the {@code empty} structure: the vat at (1,2,1), a creative motor above it pointing down, a Blaze Burner or
 * stone below. Tests that need a power source set {@code apothecaryVat.powerSource} for their own batch and put it back.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class ApothecaryVatGameTests {
    private static final BlockPos VAT = new BlockPos(1, 2, 1);
    private static final String BATCH_ENERGY_BUFFER = "factoriomon_vat_energy_buffer";
    private static final String BATCH_ENERGY_TIERS = "factoriomon_vat_energy_tiers";
    private static final String BATCH_STRICT = "factoriomon_vat_strict";
    private static final String BATCH_HEAT = "factoriomon_vat_heat";

    private ApothecaryVatGameTests() {
    }

    private static boolean createMode() {
        return FmConfig.cookingMode() == CookingMode.CREATE;
    }

    // Recipes

    /**
     * CREATE: 24 + 46 (0.9.0: mints, seasoned baits, dormant patch) vat recipes (+ 3 soups with Mega Showdown, + the Throat Spray while held items stay vanilla) and the vat's own
     * recipe; POT: none, and the vat takes nothing.
     */
    @GameTest(template = "empty")
    public static void vatRecipesFollowTheCookingMode(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        int vat = manager.getAllRecipesFor(FmRecipes.APOTHECARY_BREWING.get()).size();
        // golden cap chain: with Bottle Caps and New Age (and the flags) the vat has the saturated golden blank on top
        boolean goldenVat = ModList.get().isLoaded("brendons_bottlecaps") && ModList.get().isLoaded("create_new_age")
                && FmConfig.COMMON.bottleCapsGolden.get() && FmConfig.COMMON.useNewAge.get();
        // 1.0.0: the Throat Spray went to the Mixer, + 9 seasoning steps (aprijuice, tea, snack)
        int expected = createMode() ? 24 + 46 + 9 + (goldenVat ? 1 : 0) + (ModList.get().isLoaded("mega_showdown") ? 3 : 0) : 0;
        check(h, vat == expected, "vat recipes: " + vat + ", expected " + expected + " in " + FmConfig.cookingMode());
        boolean crafting = manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", "crafting/apothecary_vat")).isPresent();
        check(h, crafting == createMode(), "the vat's crafting recipe present " + crafting);
        // The soups left the Mixer
        for (String soup : List.of("max_honey", "max_soup", "sweet_max_soup")) {
            check(h, manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", "mixing/" + soup)).isEmpty(), soup + " on the Mixer");
        }
        ApothecaryVatBlockEntity be = vat(h, VAT);
        boolean takes = be.takes(new ItemStack(cob("medicinal_brew")));
        check(h, takes == createMode(), "the vat takes a brew: " + takes);
        check(h, !be.takes(new ItemStack(Items.DIRT)), "the vat takes dirt");
        h.succeed();
    }

    /** Potion, Ether, a status heal, the brew and both Revives on a real Basin with no Blaze Burner (0.7.0). */
    @GameTest(template = "empty")
    public static void mixerMakesMedicineWithoutHeat(GameTestHelper h) {
        record Case(String recipe, List<ItemStack> items, FluidStack fluid, String result) {
        }
        List<Case> cases = List.of(
                new Case("potion", List.of(stack("medicinal_brew"), stack("oran_berry")), FluidStack.EMPTY, "potion"),
                new Case("ether", List.of(stack("medicinal_brew"), stack("leppa_berry")), FluidStack.EMPTY, "ether"),
                new Case("antidote", List.of(new ItemStack(Items.GLASS_BOTTLE), stack("pecha_berry")), new FluidStack(Fluids.WATER, 250), "antidote"),
                new Case("medicinal_brew", List.of(stack("medicinal_leek"), new ItemStack(Items.GLASS_BOTTLE)), new FluidStack(Fluids.WATER, 250),
                        "medicinal_brew"),
                new Case("revive", List.of(stack("superb_remedy"), new ItemStack(Items.SUGAR)),
                        new FluidStack(Fluids.WATER, 250), "revive"),
                new Case("max_revive", List.of(stack("revive"), stack("revive"), stack("vivichoke"), new ItemStack(Items.GLISTERING_MELON_SLICE)),
                        new FluidStack(source(AllFluids.HONEY.getSource()), 250), "max_revive"));
        int x = 0;
        for (Case c : cases) {
            var holder = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", "mixing/" + c.recipe()));
            check(h, holder.isPresent() == createMode(), "mixing/" + c.recipe() + " present " + holder.isPresent());
            if (!createMode()) {
                continue;
            }
            BlockPos pos = new BlockPos(x % 5, 2, 3 + x / 5);
            x += 2;
            h.setBlock(pos.below(), Blocks.STONE.defaultBlockState());
            h.setBlock(pos, AllBlocks.BASIN.getDefaultState());
            BasinBlockEntity basin = (BasinBlockEntity) h.getBlockEntity(pos);
            IItemHandler items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(pos), Direction.UP);
            for (ItemStack s : c.items()) {
                check(h, ItemHandlerHelper.insertItem(items, s.copy(), false).isEmpty(), "basin refused " + s);
            }
            if (!c.fluid().isEmpty()) {
                IFluidHandler tanks = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(pos), Direction.UP);
                check(h, tanks.fill(c.fluid().copy(), IFluidHandler.FluidAction.EXECUTE) == c.fluid().getAmount(), "basin fluid " + c.recipe());
            }
            Recipe<?> recipe = holder.get().value();
            check(h, BasinRecipe.match(basin, recipe), c.recipe() + " does not match without heat");
            // 0.7.2: only the Revive has a timer between crafts (Create's processing_time, in 1/100 of the default speed factor)
            int duration = recipe instanceof com.simibubi.create.content.processing.recipe.StandardProcessingRecipe<?> std ? std.getProcessingDuration() : -1;
            check(h, duration == (c.recipe().equals("revive") ? 1000 : 0), c.recipe() + " processing time " + duration);
            check(h, BasinRecipe.apply(basin, recipe), c.recipe() + " not applied");
            check(h, basin.getOutputInventory().getStackInSlot(0).is(cob(c.result())),
                    c.recipe() + " made " + basin.getOutputInventory().getStackInSlot(0));
        }
        h.succeed();
    }

    // Energy

    /** The buffer: 64 000 FE, at most 8192 FE per tick in, nothing out. */
    @GameTest(template = "empty", batch = BATCH_ENERGY_BUFFER)
    public static void energyBufferTakesButNeverGives(GameTestHelper h) {
        VatPowerSource before = FmConfig.SERVER.vatPowerSource.get();
        FmConfig.SERVER.vatPowerSource.set(VatPowerSource.ENERGY);
        ApothecaryVatBlockEntity be = vat(h, VAT);
        IEnergyStorage energy = energy(h, VAT);
        check(h, energy.canReceive() && !energy.canExtract(), "receive/extract flags");
        check(h, energy.getMaxEnergyStored() == VatMath.CAPACITY, "capacity " + energy.getMaxEnergyStored());
        check(h, energy.receiveEnergy(10_000, true) == VatMath.MAX_RECEIVE, "simulated intake");
        check(h, energy.receiveEnergy(10_000, false) == VatMath.MAX_RECEIVE, "intake above the limit");
        check(h, energy.receiveEnergy(100, false) == 0, "a second intake in the same tick");
        check(h, energy.extractEnergy(1000, false) == 0, "gave energy back");
        h.runAfterDelay(2, () -> {
            be.setEnergy(VatMath.CAPACITY - 1000);
            check(h, energy.receiveEnergy(5000, false) == 1000, "intake into a nearly full buffer");
            check(h, energy.getEnergyStored() == VatMath.CAPACITY, "stored " + energy.getEnergyStored());
            FmConfig.SERVER.vatPowerSource.set(VatPowerSource.HEAT);
            check(h, energy.receiveEnergy(100, false) == 0 && !energy.canReceive(), "energy taken in mode HEAT");
            FmConfig.SERVER.vatPowerSource.set(before);
            h.succeed();
        });
    }

    /**
     * 600 FE/t into a working vat: it climbs to tier III (512) and brews; when the supply stops it falls back to what the
     * buffer still pays (tier I), and with an empty buffer it stops.
     */
    @GameTest(template = "empty", timeoutTicks = 600, batch = BATCH_ENERGY_TIERS)
    public static void tiersFollowTheSupply(GameTestHelper h) {
        if (!createMode()) {
            h.succeed();
            return;
        }
        VatPowerSource before = FmConfig.SERVER.vatPowerSource.get();
        FmConfig.SERVER.vatPowerSource.set(VatPowerSource.ENERGY);
        ApothecaryVatBlockEntity be = poweredVat(h, VAT, 128);
        water(h, VAT, 4000);
        insert(h, VAT, stack("medicinal_brew", 16));
        insert(h, VAT, stack("sitrus_berry", 16));
        IEnergyStorage energy = energy(h, VAT);
        int[] supply = {600};
        h.onEachTick(() -> energy.receiveEnergy(supply[0], false));
        h.runAfterDelay(200, () -> {
            check(h, be.tier() == 3, "tier at 600 FE/t: " + be.tier() + " " + be.governor());
            check(h, be.status() == Status.RUNNING, "status " + be.status());
            check(h, count(be, cob("hyper_potion")) > 0, "no Hyper Potion after 200 ticks");
            supply[0] = 0;
        });
        h.runAfterDelay(400, () -> {
            check(h, be.tier() <= 1, "tier without supply: " + be.tier() + " " + be.governor());
            be.setEnergy(0);
        });
        h.runAfterDelay(460, () -> {
            check(h, be.tier() == 0, "tier with an empty buffer: " + be.tier() + " " + be.governor());
            check(h, be.status() == Status.NO_POWER, "status with an empty buffer " + be.status());
            int made = count(be, cob("hyper_potion"));
            check(h, made > 0 && made + countInputs(be, cob("medicinal_brew")) == 16
                            && made + countInputs(be, cob("sitrus_berry")) == 16,
                    "made " + made + ", brew left " + countInputs(be, cob("medicinal_brew")));
            check(h, be.getTank().getFluidAmount() == 4000 - 100 * made, "water " + be.getTank().getFluidAmount());
            FmConfig.SERVER.vatPowerSource.set(before);
            h.succeed();
        });
    }

    /**
     * Strict matching: without water it waits; a brew, a Sitrus and a Hopo (two recipes) make nothing; two brews and one
     * Sitrus (not a whole multiple) neither; one more Sitrus and it brews.
     */
    @GameTest(template = "empty", timeoutTicks = 400, batch = BATCH_STRICT)
    public static void strictMatchingAndWater(GameTestHelper h) {
        if (!createMode()) {
            h.succeed();
            return;
        }
        VatPowerSource before = FmConfig.SERVER.vatPowerSource.get();
        FmConfig.SERVER.vatPowerSource.set(VatPowerSource.ENERGY);
        ApothecaryVatBlockEntity be = poweredVat(h, VAT, 128);
        h.onEachTick(() -> be.setEnergy(VatMath.CAPACITY));
        insert(h, VAT, stack("medicinal_brew", 1));
        insert(h, VAT, stack("sitrus_berry", 1));
        h.runAfterDelay(30, () -> {
            check(h, be.status() == Status.NO_WATER, "without water: " + be.status());
            water(h, VAT, 1000);
            insert(h, VAT, stack("hopo_berry", 1));
        });
        h.runAfterDelay(80, () -> {
            check(h, be.status() == Status.MIXTURE, "Hyper Potion + Elixir mixture: " + be.status());
            check(h, be.currentRecipe() == null, "a recipe for a mixture: " + be.currentRecipe());
            for (int i = 0; i < be.inputHandler().getSlots(); i++) {
                be.inputHandler().setStackInSlot(i, ItemStack.EMPTY);
            }
            insert(h, VAT, stack("medicinal_brew", 2));
            insert(h, VAT, stack("sitrus_berry", 1));
        });
        h.runAfterDelay(120, () -> {
            check(h, be.status() == Status.MIXTURE, "two brews and one Sitrus: " + be.status());
            check(h, count(be, cob("hyper_potion")) == 0, "made something from a mixture");
            insert(h, VAT, stack("sitrus_berry", 1));
        });
        h.runAfterDelay(160, () -> {
            check(h, be.status() == Status.RUNNING && be.batches() == 2, "two whole batches: " + be.status() + " ×" + be.batches());
        });
        h.runAfterDelay(380, () -> {
            check(h, count(be, cob("hyper_potion")) == 2, "Hyper Potions " + count(be, cob("hyper_potion")));
            FmConfig.SERVER.vatPowerSource.set(before);
            h.succeed();
        });
    }

    // Heat (the fallback without New Age)

    /**
     * HEAT: a lit burner below is tier II, a superheated one tier IV, no energy is taken; X Attack (tier I) is brewed, a
     * Full Restore (tier III) over a lit burner only warms up.
     */
    @GameTest(template = "empty", timeoutTicks = 600, batch = BATCH_HEAT)
    public static void blazeBurnerPowersTheVat(GameTestHelper h) {
        if (!createMode()) {
            h.succeed();
            return;
        }
        VatPowerSource before = FmConfig.SERVER.vatPowerSource.get();
        FmConfig.SERVER.vatPowerSource.set(VatPowerSource.HEAT);
        BlockPos second = new BlockPos(3, 2, 3);
        burner(h, VAT.below(), HeatLevel.KINDLED);
        burner(h, second.below(), HeatLevel.KINDLED);
        ApothecaryVatBlockEntity be = poweredVat(h, VAT, 128);
        ApothecaryVatBlockEntity strong = poweredVat(h, second, 128);
        check(h, energy(h, VAT).receiveEnergy(1000, false) == 0, "energy taken in mode HEAT");
        water(h, VAT, 1000);
        insert(h, VAT, new ItemStack(Items.GLASS_BOTTLE));
        insert(h, VAT, stack("pep_up_flower", 1));
        insert(h, VAT, new ItemStack(Items.BONE_MEAL));
        insert(h, VAT, stack("liechi_berry", 1));
        water(h, second, 1000);
        insert(h, second, stack("max_potion", 1));
        insert(h, second, stack("lum_berry", 1));
        h.runAfterDelay(40, () -> {
            check(h, be.tier() == VatMath.HEAT_TIER && be.heated(), "tier over a lit burner: " + be.tier());
            check(h, strong.status() == Status.WARMING, "Full Restore over a lit burner: " + strong.status());
        });
        h.runAfterDelay(200, () -> {
            check(h, count(be, cob("x_attack")) == 4, "X Attack " + count(be, cob("x_attack")) + ", status " + be.status());
            check(h, count(strong, cob("full_restore")) == 0 && strong.progress() == 0, "Full Restore brewed at tier II");
            burner(h, second.below(), HeatLevel.SEETHING);
        });
        h.runAfterDelay(240, () -> check(h, strong.tier() == VatMath.SUPERHEAT_TIER, "tier over a superheated burner: " + strong.tier()));
        h.runAfterDelay(500, () -> {
            check(h, count(strong, cob("full_restore")) == 1, "Full Restore at tier IV: " + strong.status());
            FmConfig.SERVER.vatPowerSource.set(before);
            h.succeed();
        });
    }

    /** AUTO (the default) is energy with Create: New Age and the Blaze Burner without it. */
    @GameTest(template = "empty")
    public static void autoPowerFollowsNewAge(GameTestHelper h) {
        boolean newAge = ModList.get().isLoaded("create_new_age");
        check(h, FmConfig.SERVER.vatPowerSource.getDefault() == VatPowerSource.AUTO, "default power source");
        check(h, VatPowerSource.AUTO.resolve(newAge) == (newAge ? VatPowerSource.ENERGY : VatPowerSource.HEAT), "AUTO resolves");
        if (FmConfig.SERVER.vatPowerSource.get() == VatPowerSource.AUTO) {
            vat(h, VAT);
            check(h, energy(h, VAT).canReceive() == newAge, "the vat takes energy without New Age: " + !newAge);
        }
        h.succeed();
    }

    // 0.9.0: mints, seasoned baits, the dormant patch

    /** The seasoned baits carry the flag, the batch mints need tier II and the dormant patch tier V (or IV without New Age). */
    @GameTest(template = "empty")
    public static void newVatRecipesHaveTheirTiers(GameTestHelper h) {
        if (!createMode()) {
            h.succeed();
            return;
        }
        var manager = h.getLevel().getRecipeManager();
        int seasoned = 0;
        int batchMints = 0;
        for (var holder : manager.getAllRecipesFor(FmRecipes.APOTHECARY_BREWING.get())) {
            var r = holder.value();
            String path = holder.id().getPath();
            check(h, r.seasoned() == path.contains("_seasoned_"), "seasoning on " + path);
            if (r.seasoned()) {
                seasoned++;
                check(h, r.seasoning().copyBase() == !path.contains("poke_bait_seasoned_"), "copy_base on " + path);
            }
            if (path.contains("mint/") && path.endsWith("_batch")) {
                batchMints++;
                check(h, r.minTier() == 2, path + " tier " + r.minTier());
            }
            if (path.contains("dormant_ability_patch")) {
                boolean newAge = ModList.get().isLoaded("create_new_age");
                check(h, r.minTier() == (newAge ? 5 : VatMath.SUPERHEAT_TIER), path + " tier " + r.minTier());
                // JEI draws the nine inputs in rows of three: echo, capsule, echo / alloy, star, alloy / echo, capsule, echo
                check(h, slotIds(r).equals(List.of("minecraft:echo_shard", "factoriomon:charged_ability_capsule", "minecraft:echo_shard",
                        "factoriomon:elite_alloy", "minecraft:nether_star", "factoriomon:elite_alloy",
                        "minecraft:echo_shard", "factoriomon:charged_ability_capsule", "minecraft:echo_shard")), path + " slots " + slotIds(r));
            }
            if (path.contains("saturated_golden_blank")) {
                check(h, slotIds(r).equals(List.of("minecraft:echo_shard", "minecraft:shulker_shell", "minecraft:echo_shard",
                        "factoriomon:elite_alloy", "factoriomon:soldered_golden_blank", "factoriomon:elite_alloy",
                        "minecraft:echo_shard", "factoriomon:gilded_enamel_bucket", "minecraft:echo_shard")), path + " slots " + slotIds(r));
            }
        }
        check(h, seasoned == 12, "seasoning steps (3 baits, 3 x 3 of 1.0.0) " + seasoned);
        check(h, batchMints == 21, "batch mints " + batchMints);
        h.succeed();
    }

    /** Revive on the Mixer is unheated: superb remedy, sugar and water. */
    @GameTest(template = "empty")
    public static void reviveAndPokeBaitMixerRecipesExist(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        for (String id : List.of("mixing/revive", "mixing/poke_bait")) {
            boolean present = manager.byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", id)).isPresent();
            check(h, present == createMode(), id + " present " + present);
        }
        h.succeed();
    }

    // Helpers

    /** The id of the first item of each ingredient, in the order JEI lays the slots out. */
    private static List<String> slotIds(dev.factoriomon.content.vat.ApothecaryBrewingRecipe r) {
        return r.ingredientList().stream().map(i -> BuiltInRegistries.ITEM.getKey(i.getItems()[0].getItem()).toString()).toList();
    }

    private static ApothecaryVatBlockEntity vat(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, FmBlocks.APOTHECARY_VAT.getDefaultState());
        return (ApothecaryVatBlockEntity) h.getBlockEntity(pos);
    }

    /** A vat with a creative motor above it, set to {@code rpm} on the next tick. */
    private static ApothecaryVatBlockEntity poweredVat(GameTestHelper h, BlockPos pos, int rpm) {
        ApothecaryVatBlockEntity be = vat(h, pos);
        BlockPos motor = pos.above();
        h.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.DOWN));
        h.runAfterDelay(1, () -> {
            if (h.getBlockEntity(motor) instanceof CreativeMotorBlockEntity m) {
                m.generatedSpeed.setValue(rpm);
            } else {
                h.fail("no creative motor");
            }
        });
        return be;
    }

    /** A creative Blaze Burner: it keeps its heat without fuel. */
    private static void burner(GameTestHelper h, BlockPos pos, HeatLevel heat) {
        h.setBlock(pos, AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, heat));
        if (h.getBlockEntity(pos) instanceof BlazeBurnerBlockEntity b) {
            b.isCreative = true;
        }
    }

    private static IEnergyStorage energy(GameTestHelper h, BlockPos pos) {
        IEnergyStorage e = h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, h.absolutePos(pos), Direction.NORTH);
        check(h, e != null, "the vat has no energy handler");
        return e;
    }

    private static void water(GameTestHelper h, BlockPos pos, int amount) {
        IFluidHandler tank = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(pos), Direction.NORTH);
        check(h, tank != null, "the vat has no fluid handler");
        check(h, tank.fill(new FluidStack(Fluids.LAVA, 100), IFluidHandler.FluidAction.SIMULATE) == 0, "the vat takes lava");
        int filled = tank.fill(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE);
        check(h, filled == amount, "water " + filled + " of " + amount);
    }

    private static void insert(GameTestHelper h, BlockPos pos, ItemStack stack) {
        IItemHandler items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(pos), Direction.NORTH);
        check(h, items != null, "the vat has no item handler");
        ItemStack rest = ItemHandlerHelper.insertItem(items, stack, false);
        check(h, rest.isEmpty(), "the vat refused " + rest);
    }

    private static int count(ApothecaryVatBlockEntity be, Item item) {
        int n = 0;
        for (int i = 0; i < be.outputHandler().getSlots(); i++) {
            ItemStack s = be.outputHandler().getStackInSlot(i);
            if (s.is(item)) {
                n += s.getCount();
            }
        }
        return n;
    }

    private static int countInputs(ApothecaryVatBlockEntity be, Item item) {
        int n = 0;
        for (int i = 0; i < be.inputHandler().getSlots(); i++) {
            ItemStack s = be.inputHandler().getStackInSlot(i);
            if (s.is(item)) {
                n += s.getCount();
            }
        }
        return n;
    }

    private static ItemStack stack(String path) {
        return new ItemStack(cob(path));
    }

    private static ItemStack stack(String path, int count) {
        return new ItemStack(cob(path), count);
    }

    private static Item cob(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", path));
    }

    private static Fluid source(Object fluid) {
        return (Fluid) fluid;
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            h.fail(message);
        }
    }
}
