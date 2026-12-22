package dev.factoriomon.test;

import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.block.entity.TMMachineBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import dev.factoriomon.automation.CobbleArmPoints;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.display.DisplayValues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** 1.1.0 (PLAN_110 18): the TM Machine of Cobblemon with funnels, Mechanical Arms and Display Links. Acid Spray: 2 Poison Gems and 2 pink mint leaves. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class TmMachineGameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    private TmMachineGameTests() {
    }

    private static TMMachineBlockEntity machine(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, CobblemonBlocks.TM_MACHINE.defaultBlockState());
        return (TMMachineBlockEntity) h.getBlockEntity(pos);
    }

    private static IItemHandler items(GameTestHelper h, BlockPos pos, Direction side) {
        return h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(pos), side);
    }

    private static void status(GameTestHelper h, TMMachineBlockEntity machine, String expected) {
        String key = DisplayValues.tmMachineStatus(machine).getContents() instanceof TranslatableContents t ? t.getKey() : "";
        h.assertTrue(key.endsWith(".tm_machine." + expected), "status " + key + ", expected " + expected);
    }

    /** Every item finds its slot, nothing foreign goes in, only the finished TM comes out, and the display tells each step. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void handlerFeedsAndEmptiesTheMachine(GameTestHelper h) {
        TMMachineBlockEntity machine = machine(h, POS);
        IItemHandler handler = items(h, POS, Direction.UP);
        h.assertTrue(handler != null, "no item handler");
        status(h, machine, "no_move");
        machine.setActiveMove("acidspray");
        h.assertTrue(handler.insertItem(1, new ItemStack(CobblemonItems.BLANK_TM), false).getCount() == 1, "took a TM without a signal");
        h.setBlock(POS.below(), Blocks.REDSTONE_BLOCK);
        status(h, machine, "missing");
        h.assertTrue(ItemHandlerHelper.insertItem(handler, new ItemStack(Items.DIRT), false).getCount() == 1, "took dirt");
        h.assertTrue(ItemHandlerHelper.insertItem(handler, new ItemStack(CobblemonItems.PINK_MINT_LEAF, 2), false).isEmpty(), "mint refused");
        h.assertTrue(ItemHandlerHelper.insertItem(handler, new ItemStack(CobblemonItems.BLANK_TM), false).isEmpty(), "blank TM refused");
        status(h, machine, "missing");
        h.assertTrue(ItemHandlerHelper.insertItem(handler, new ItemStack(CobblemonItems.POISON_GEM, 2), false).isEmpty(), "gems refused");
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            h.assertTrue(handler.extractItem(slot, 64, true).isEmpty(), "slot " + slot + " gives its ingredient back");
        }
        h.startSequence().thenIdle(30).thenExecute(() -> {
            status(h, machine, "printing");
            Float progress = DisplayValues.tmMachineProgress(machine);
            h.assertTrue(progress != null && progress > 0 && progress < 1, "progress " + progress);
        }).thenIdle(120).thenExecute(() -> {
            ItemStack tm = handler.extractItem(0, 64, false);
            h.assertTrue(tm.is(CobblemonItems.TECHNICAL_MACHINE) && tm.getCount() == 1, "printed " + tm);
            h.assertTrue(DisplayValues.tmMachineProgress(machine) == null, "still printing");
            status(h, machine, "missing");
        }).thenSucceed();
    }

    /** A real Mechanical Arm loads the machine from a chest. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void armLoadsTheMachine(GameTestHelper h) {
        BlockPos armPos = new BlockPos(2, 2, 2), chestPos = new BlockPos(4, 2, 2), tmPos = new BlockPos(0, 2, 2);
        TMMachineBlockEntity machine = machine(h, tmPos);
        machine.setActiveMove("acidspray");
        h.setBlock(tmPos.below(), Blocks.REDSTONE_BLOCK);
        h.setBlock(chestPos, CobblemonBlocks.GILDED_CHEST);
        IItemHandler chest = items(h, chestPos, null);
        chest.insertItem(0, new ItemStack(Items.DIRT), false);
        chest.insertItem(1, new ItemStack(CobblemonItems.POISON_GEM, 2), false);
        chest.insertItem(2, new ItemStack(CobblemonItems.PINK_MINT_LEAF, 2), false);
        chest.insertItem(3, new ItemStack(CobblemonItems.BLANK_TM), false);
        ArmBlockEntity arm = AutomationGameTests.placeArm(h, armPos, 128);
        ArmInteractionPoint take = ArmInteractionPoint.create(h.getLevel(), h.absolutePos(chestPos), h.getBlockState(chestPos));
        ArmInteractionPoint deposit = ArmInteractionPoint.create(h.getLevel(), h.absolutePos(tmPos), h.getBlockState(tmPos));
        h.assertTrue(take != null && deposit != null && deposit.getType() instanceof CobbleArmPoints.TmMachine, "arm points " + take + ", " + deposit);
        take.cycleMode();
        AutomationGameTests.setArmPoints(h, arm, take, deposit);
        h.succeedWhen(() -> {
            h.assertTrue(machine.getItem(0).is(CobblemonItems.TECHNICAL_MACHINE), "nothing printed yet");
            h.assertTrue(chest.getStackInSlot(0).is(Items.DIRT), "the arm took the dirt");
        });
    }

    @GameTest(template = "empty", batch = "tm_machine_off")
    public static void flagsOffLeaveTheMachineToCobblemon(GameTestHelper h) {
        FmConfig.COMMON.tmMachines.set(false);
        FmConfig.COMMON.cobblemonDisplaySources.set(false);
        try {
            TMMachineBlockEntity machine = machine(h, POS);
            h.assertTrue(items(h, POS, Direction.UP) == null, "item handler with the flag off");
            h.assertTrue(ArmInteractionPoint.create(h.getLevel(), h.absolutePos(POS), h.getBlockState(POS)) == null, "arm point with the flag off");
            h.assertTrue(DisplayValues.tmMachineStatus(machine).getString().isEmpty(), "status with the flag off");
        } finally {
            FmConfig.COMMON.tmMachines.set(true);
            FmConfig.COMMON.cobblemonDisplaySources.set(true);
        }
        h.succeed();
    }
}
