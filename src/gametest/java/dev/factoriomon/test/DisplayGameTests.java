package dev.factoriomon.test;

import com.cobblemon.mod.common.CobblemonBlockEntities;
import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.block.entity.HealingMachineBlockEntity;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.calibrator.CalibratorBlockEntity;
import dev.factoriomon.content.vat.ApothecaryVatArmPoint;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity;
import dev.factoriomon.display.DisplayValues;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmDisplaySources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Phase 2 of 0.8.0: the Mechanical Arm point of the Apothecary Vat and the Display Link sources (DESIGN.md 22). */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class DisplayGameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    private DisplayGameTests() {
    }

    @GameTest(template = "empty")
    public static void vatArmPointExists(GameTestHelper h) {
        h.setBlock(POS, FmBlocks.APOTHECARY_VAT.getDefaultState());
        ArmInteractionPoint point = ArmInteractionPoint.create(h.getLevel(), h.absolutePos(POS), h.getBlockState(POS));
        h.assertTrue(point instanceof ApothecaryVatArmPoint, "arm point: " + point);
        var handler = h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, h.absolutePos(POS), Direction.UP);
        h.assertTrue(handler != null, "no item handler behind the point");
        h.assertTrue(handler.getSlots() > 1, "handler slots " + handler.getSlots());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sourcesAreAssociated(GameTestHelper h) {
        check(h, DisplaySource.BY_BLOCK_ENTITY.get(FmBlocks.CALIBRATOR_BE.get()),
                List.of(FmDisplaySources.CALIBRATOR_PROGRESS.get(), FmDisplaySources.CALIBRATOR_STATUS.get()));
        check(h, DisplaySource.BY_BLOCK_ENTITY.get(FmBlocks.APOTHECARY_VAT_BE.get()),
                List.of(FmDisplaySources.VAT_PROGRESS.get(), FmDisplaySources.VAT_STATUS.get()));
        check(h, DisplaySource.BY_BLOCK_ENTITY.get(CobblemonBlockEntities.HEALING_MACHINE), List.of(FmDisplaySources.HEALING_CHARGE.get(), FmDisplaySources.HEALING_POWER.get()));
        check(h, DisplaySource.BY_BLOCK_ENTITY.get(CobblemonBlockEntities.RESTORATION_TANK), List.of(FmDisplaySources.RESTORATION.get()));
        check(h, DisplaySource.BY_BLOCK_ENTITY.get(CobblemonBlockEntities.TM_MACHINE), List.of(FmDisplaySources.TM_STATUS.get(), FmDisplaySources.TM_PROGRESS.get()));
        check(h, DisplaySource.BY_BLOCK.get(CobblemonBlocks.PASTURE), List.of(FmDisplaySources.PASTURE.get()));
        h.succeed();
    }

    private static void check(GameTestHelper h, List<DisplaySource> actual, List<? extends DisplaySource> expected) {
        h.assertTrue(actual != null && actual.containsAll(expected), "sources " + actual + ", expected " + expected);
    }

    @GameTest(template = "empty")
    public static void calibratorAndVatProgressAreEmptyWhenIdle(GameTestHelper h) {
        h.setBlock(POS, FmBlocks.BALL_CALIBRATOR.getDefaultState());
        CalibratorBlockEntity calibrator = (CalibratorBlockEntity) h.getBlockEntity(POS);
        h.assertTrue(DisplayValues.calibratorProgress(calibrator) == null, "calibrator progress while idle");
        h.setBlock(POS, FmBlocks.APOTHECARY_VAT.getDefaultState());
        ApothecaryVatBlockEntity vat = (ApothecaryVatBlockEntity) h.getBlockEntity(POS);
        h.assertTrue(DisplayValues.vatProgress(vat) == null, "vat progress while idle");
        h.assertFalse(DisplayValues.vatStatus(vat).getString().isEmpty(), "vat status is empty");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void healingChargeValues(GameTestHelper h) {
        h.setBlock(POS, CobblemonBlocks.HEALING_MACHINE.defaultBlockState());
        HealingMachineBlockEntity machine = (HealingMachineBlockEntity) h.getBlockEntity(POS);
        machine.setInfinite(false);
        machine.setMaxCharge(6f);
        machine.setHealingCharge(3f);
        Float half = DisplayValues.healingCharge(machine);
        h.assertTrue(half != null && Math.abs(half - 0.5f) < 1e-4, "charge " + half);
        machine.setInfinite(true);
        h.assertTrue(Float.valueOf(1f).equals(DisplayValues.healingCharge(machine)), "infinite machine");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void pastureTopHalfResolvesBottom(GameTestHelper h) {
        h.setBlock(POS, CobblemonBlocks.PASTURE.defaultBlockState());
        var bottom = DisplayValues.pastureEntity(h.getLevel(), h.absolutePos(POS));
        h.assertTrue(bottom != null, "no pasture entity at the bottom");
        var fromTop = DisplayValues.pastureEntity(h.getLevel(), h.absolutePos(POS.above()));
        h.assertTrue(fromTop == bottom || fromTop == null, "the top half resolves to another entity");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "display_cobblemon_off")
    public static void cobblemonSourcesSilentWhenOff(GameTestHelper h) {
        FmConfig.COMMON.cobblemonDisplaySources.set(false);
        try {
            h.setBlock(POS, CobblemonBlocks.HEALING_MACHINE.defaultBlockState());
            HealingMachineBlockEntity machine = (HealingMachineBlockEntity) h.getBlockEntity(POS);
            machine.setInfinite(true);
            h.assertTrue(DisplayValues.healingCharge(machine) == null, "charge shown with the flag off");
            h.setBlock(POS, CobblemonBlocks.PASTURE.defaultBlockState());
            h.assertTrue(DisplayValues.pastureCount(h.getLevel(), h.absolutePos(POS)).getString().isEmpty(), "pasture shown with the flag off");
        } finally {
            FmConfig.COMMON.cobblemonDisplaySources.set(true);
        }
        h.succeed();
    }
}
