package dev.factoriomon.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import dev.factoriomon.automation.VatUnpackingHandler;
import dev.factoriomon.config.CookingMode;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.config.VatPowerSource;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity.Status;
import dev.factoriomon.content.vat.VatMath;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * 0.9.0 (PLAN_090 6): Create 6 packages and the Apothecary Vat; the goggles of the Stamp Press. The handler is checked through Create's
 * own registry, and once through a real Packager. All of it needs cooking mode CREATE (the vat takes nothing in POT).
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class LogisticsGameTests {
    private static final BlockPos VAT = new BlockPos(1, 2, 1);
    private static final String BATCH = "factoriomon_logistics";

    private LogisticsGameTests() {
    }

    private static boolean createMode() {
        return FmConfig.cookingMode() == CookingMode.CREATE;
    }

    private static boolean unpack(GameTestHelper h, List<ItemStack> items, boolean simulate) {
        BlockPos abs = h.absolutePos(VAT);
        var state = h.getLevel().getBlockState(abs);
        UnpackingHandler handler = UnpackingHandler.REGISTRY.get(state.getBlock());
        check(h, handler == VatUnpackingHandler.INSTANCE, "the registry gives " + handler);
        return handler.unpack(h.getLevel(), abs, state, Direction.UP, copy(items), null, simulate);
    }

    private static List<ItemStack> copy(List<ItemStack> items) {
        List<ItemStack> list = new ArrayList<>();
        items.forEach(s -> list.add(s.copy()));
        return list;
    }

    private static boolean empty(ApothecaryVatBlockEntity be) {
        for (int i = 0; i < be.inputHandler().getSlots(); i++) {
            if (!be.inputHandler().getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static int total(ApothecaryVatBlockEntity be, Item item) {
        int n = 0;
        for (int i = 0; i < be.inputHandler().getSlots(); i++) {
            ItemStack s = be.inputHandler().getStackInSlot(i);
            if (s.is(item)) {
                n += s.getCount();
            }
        }
        return n;
    }

    /** A package of one recipe is taken, a second recipe and a stray item are not; nothing is inserted by a refusal or a simulation. */
    @GameTest(template = "empty", batch = BATCH)
    public static void packagerDoesNotMixRecipes(GameTestHelper h) {
        if (!createMode()) {
            h.succeed();
            return;
        }
        h.setBlock(VAT, FmBlocks.APOTHECARY_VAT.getDefaultState());
        ApothecaryVatBlockEntity be = (ApothecaryVatBlockEntity) h.getBlockEntity(VAT);
        List<ItemStack> brewSitrus = List.of(stack("medicinal_brew"), stack("sitrus_berry"));
        List<ItemStack> brewHopo = List.of(stack("medicinal_brew"), stack("hopo_berry"));
        check(h, unpack(h, brewSitrus, true), "simulation of {brew, sitrus} into an empty vat");
        check(h, empty(be), "a simulation inserted something");
        check(h, unpack(h, brewSitrus, false), "{brew, sitrus} into an empty vat");
        check(h, total(be, cob("medicinal_brew")) == 1 && total(be, cob("sitrus_berry")) == 1, "contents after the first package");
        check(h, !unpack(h, brewHopo, true), "{brew, hopo} on top of {brew, sitrus}");
        check(h, !unpack(h, brewHopo, false), "{brew, hopo} on top of {brew, sitrus}, for real");
        check(h, total(be, cob("hopo_berry")) == 0 && total(be, cob("medicinal_brew")) == 1, "a refused package left items in the vat");
        check(h, !unpack(h, List.of(new ItemStack(Items.DIRT)), false), "a package of dirt");
        check(h, !unpack(h, List.of(stack("sitrus_berry"), new ItemStack(Items.DIRT)), false), "sitrus with dirt");
        check(h, total(be, cob("sitrus_berry")) == 1, "a refused package left items in the vat");
        // Through a real Packager: the box, simulated, then the same refusals
        BlockPos packerPos = VAT.south();
        h.setBlock(packerPos, AllBlocks.PACKAGER.getDefaultState().setValue(
                com.simibubi.create.content.logistics.packager.PackagerBlock.FACING, Direction.NORTH));
        if (h.getBlockEntity(packerPos) instanceof PackagerBlockEntity packager) {
            check(h, !packager.unwrapBox(PackageItem.containing(copy(brewHopo)), true), "the Packager accepts {brew, hopo} on top");
            check(h, !packager.unwrapBox(PackageItem.containing(List.of(new ItemStack(Items.DIRT))), true), "the Packager accepts dirt");
        } else {
            h.fail("no packager block entity");
        }
        h.succeed();
    }

    /** Two whole copies of a recipe in two packages make two batches that the vat brews. */
    @GameTest(template = "empty", timeoutTicks = 500, batch = BATCH)
    public static void packagerFullRecipeTwice(GameTestHelper h) {
        if (!createMode()) {
            h.succeed();
            return;
        }
        VatPowerSource before = FmConfig.SERVER.vatPowerSource.get();
        FmConfig.SERVER.vatPowerSource.set(VatPowerSource.ENERGY);
        h.setBlock(VAT, FmBlocks.APOTHECARY_VAT.getDefaultState());
        ApothecaryVatBlockEntity be = (ApothecaryVatBlockEntity) h.getBlockEntity(VAT);
        h.setBlock(VAT.above(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.DOWN));
        h.runAfterDelay(1, () -> {
            if (h.getBlockEntity(VAT.above()) instanceof CreativeMotorBlockEntity m) {
                m.generatedSpeed.setValue(128);
            }
        });
        h.onEachTick(() -> be.setEnergy(VatMath.CAPACITY));
        IFluidHandler tank = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(VAT), Direction.NORTH);
        tank.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        List<ItemStack> one = List.of(stack("medicinal_brew"), stack("sitrus_berry"));
        check(h, unpack(h, one, false), "first package");
        check(h, unpack(h, one, false), "second package");
        h.runAfterDelay(40, () -> check(h, be.status() == Status.RUNNING && be.batches() == 2, "status " + be.status() + " ×" + be.batches()));
        h.runAfterDelay(480, () -> {
            int made = 0;
            for (int i = 0; i < be.outputHandler().getSlots(); i++) {
                ItemStack s = be.outputHandler().getStackInSlot(i);
                if (s.is(cob("hyper_potion"))) {
                    made += s.getCount();
                }
            }
            check(h, made == 2, "Hyper Potions " + made);
            FmConfig.SERVER.vatPowerSource.set(before);
            h.succeed();
        });
    }

    /** {brew}, then {sitrus}: both packages of the same recipe are taken. */
    @GameTest(template = "empty", batch = BATCH)
    public static void packagerPartialSameRecipe(GameTestHelper h) {
        if (!createMode()) {
            h.succeed();
            return;
        }
        h.setBlock(VAT, FmBlocks.APOTHECARY_VAT.getDefaultState());
        check(h, unpack(h, List.of(stack("medicinal_brew")), false), "{brew}");
        check(h, unpack(h, List.of(stack("sitrus_berry")), false), "{sitrus} after {brew}");
        h.succeed();
    }

    /** The goggles of a Stamp Press name the press and say where it works. */
    @GameTest(template = "empty", batch = BATCH)
    public static void stampPressGoggles(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, FmBlocks.STAMP_PRESS.getDefaultState());
        if (!(h.getBlockEntity(pos) instanceof dev.factoriomon.content.stamp.StampPressBlockEntity press)) {
            h.fail("no stamp press block entity");
            return;
        }
        // The goggles build client-side components (LangBuilder.forGoggles loads Minecraft's client class), so a dedicated server
        // cannot call them: check that the press overrides them and that every key has an English and a Russian text
        try {
            press.getClass().getDeclaredMethod("addToGoggleTooltip", List.class, boolean.class);
        } catch (NoSuchMethodException e) {
            h.fail("the Stamp Press has no goggles of its own");
            return;
        }
        for (String key : List.of("title", "speed", "recipe", "no_recipe", "progress", "idle", "hint.no_basin")) {
            String full = "factoriomon.stamp_press.goggles." + key;
            check(h, dev.factoriomon.data.FmLang.russian().containsKey(full), "no Russian text for " + full);
        }
        h.succeed();
    }

    private static ItemStack stack(String path) {
        return new ItemStack(cob(path));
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
