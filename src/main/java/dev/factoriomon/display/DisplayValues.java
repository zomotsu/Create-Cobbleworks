package dev.factoriomon.display;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.api.moves.Moves;
import com.cobblemon.mod.common.api.tms.TechnicalMachine;
import com.cobblemon.mod.common.api.tms.TechnicalMachineRecipe;
import com.cobblemon.mod.common.api.tms.TechnicalMachines;
import com.cobblemon.mod.common.block.PastureBlock;
import com.cobblemon.mod.common.block.entity.HealingMachineBlockEntity;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.cobblemon.mod.common.block.entity.RestorationTankBlockEntity;
import com.cobblemon.mod.common.block.entity.TMMachineBlockEntity;
import com.cobblemon.mod.common.block.multiblock.FossilMultiblockStructure;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.automation.FeBuffer;
import dev.factoriomon.automation.HealingPower;
import dev.factoriomon.registry.FmAttachments;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.worker.WorkerCrew;
import dev.factoriomon.content.calibrator.CalibratorBlockEntity;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

import org.jetbrains.annotations.Nullable;

/**
 * What the Display Link sources of 0.8.0 show (DESIGN.md 22): the pure part, so game tests can read the values without a
 * Display Link. Progress values are {@code 0..1} or {@code null} (an empty line); the sources only format them.
 */
public final class DisplayValues {
    private DisplayValues() {
    }

    private static boolean cobblemonOn() {
        return FmConfig.on(FmConfig.COMMON.cobblemonDisplaySources);
    }

    @Nullable
    public static Float calibratorProgress(@Nullable BlockEntity be) {
        return be instanceof CalibratorBlockEntity c && c.isRunning() ? c.progress() : null;
    }

    public static MutableComponent calibratorStatus(@Nullable BlockEntity be) {
        if (!(be instanceof CalibratorBlockEntity c)) {
            return Component.empty();
        }
        if (c.isDestroying()) {
            return Component.translatable(FactorioMon.ID + ".display.calibrator.overspeed");
        }
        if (!c.hasDie()) {
            return Component.translatable(FactorioMon.ID + ".display.calibrator.no_die");
        }
        var holder = c.isRunning() ? c.currentRecipe() : null;
        if (holder == null) {
            return Component.translatable(FactorioMon.ID + ".display.calibrator.idle");
        }
        var window = holder.value().window();
        var w = window.resolve(FmConfig.calibrator());
        return Component.translatable(FactorioMon.ID + ".goggles.calibrator.window",
                CalibratorBlockEntity.windowName(window), w.min(), w.max());
    }

    public static MutableComponent workers(@Nullable BlockEntity be) {
        return be instanceof WorkerCrew.Site site
                ? Component.translatable(FactorioMon.ID + ".display.workers." + site.job().id(),
                        site.crew().power(), site.crew().workers().size())
                : Component.empty();
    }

    @Nullable
    public static Float vatProgress(@Nullable BlockEntity be) {
        if (!(be instanceof ApothecaryVatBlockEntity vat)) {
            return null;
        }
        var recipe = vat.currentRecipe();
        if (recipe == null || vat.status() != ApothecaryVatBlockEntity.Status.RUNNING) {
            return null;
        }
        return (float) Math.min(1.0, vat.progress() / recipe.value().processingTime());
    }

    public static MutableComponent vatStatus(@Nullable BlockEntity be) {
        if (!(be instanceof ApothecaryVatBlockEntity vat)) {
            return Component.empty();
        }
        MutableComponent line = Component.translatable(
                FactorioMon.ID + ".goggles.apothecary_vat.status." + vat.status().key());
        if (vat.batches() > 0) {
            line.append(" ×" + vat.batches());
        }
        if (vat.tier() > 0) {
            line.append(" " + ApothecaryVatBlockEntity.roman(vat.tier()));
        }
        return line;
    }

    @Nullable
    public static Float healingCharge(@Nullable BlockEntity be) {
        if (!cobblemonOn() || !(be instanceof HealingMachineBlockEntity machine)) {
            return null;
        }
        if (machine.getInfinite()) {
            return 1f;
        }
        float max = machine.getMaxCharge();
        return max <= 0 ? null : Math.min(1f, machine.getHealingCharge() / max);
    }

    /**
     * The Healing Machine on energy (0.9.0): {@code ∞} for an infinite one, {@code ⚡ N FE/t · charge a/m} while energy came in during
     * the last 40 ticks, the emergency mode otherwise. Empty when the flag is off or Create: New Age is missing.
     */
    public static MutableComponent healingPower(@Nullable BlockEntity be) {
        if (!cobblemonOn() || !HealingPower.enabled() || !(be instanceof HealingMachineBlockEntity machine)) {
            return Component.empty();
        }
        if (machine.getInfinite()) {
            return Component.literal("∞");
        }
        FeBuffer buffer = machine.getData(FmAttachments.FE_BUFFER);
        long now = machine.getLevel() == null ? 0 : machine.getLevel().getGameTime();
        if (buffer.fedRecently(now)) {
            return Component.translatable(FactorioMon.ID + ".display.healing_power.powered", Math.round(buffer.perTick(now)),
                    String.format(java.util.Locale.ROOT, "%.1f", machine.getHealingCharge()),
                    String.format(java.util.Locale.ROOT, "%.0f", machine.getMaxCharge()));
        }
        if (buffer.energy() > 0) {
            // 1.0.1: the cable is gone but the buffer still pays for the charge; no stale intake, no error
            return Component.translatable(FactorioMon.ID + ".display.healing_power.buffer", buffer.energy());
        }
        return Component.translatable(FactorioMon.ID + ".display.healing_power.emergency", HealingPower.emergencySecondsText());
    }

    @Nullable
    public static Float restorationProgress(@Nullable BlockEntity be) {
        if (!cobblemonOn() || !(be instanceof RestorationTankBlockEntity tank)
                || !(tank.getMultiblockStructure() instanceof FossilMultiblockStructure structure)) {
            return null;
        }
        if (!structure.isRunning()) {
            return Math.min(1f, structure.getOrganicMaterialInside() / (float) FossilMultiblockStructure.MATERIAL_TO_START);
        }
        return Math.max(0f, Math.min(1f, 1f - structure.getTimeRemaining() / (float) FossilMultiblockStructure.TIME_TO_TAKE));
    }

    @Nullable
    public static Float tmMachineProgress(@Nullable BlockEntity be) {
        return cobblemonOn() && be instanceof TMMachineBlockEntity machine && machine.getBurnActive()
                ? Math.min(1f, machine.getBurnProgress() / (float) TMMachineBlockEntity.BURN_TOTAL_TIME) : null;
    }

    /** 1.1.0: what the TM Machine prints, or the first thing it waits for: a move, room for the TM, an item, a signal. */
    public static MutableComponent tmMachineStatus(@Nullable BlockEntity be) {
        if (!cobblemonOn() || !(be instanceof TMMachineBlockEntity machine) || machine.getLevel() == null) {
            return Component.empty();
        }
        String key = FactorioMon.ID + ".display.tm_machine.";
        MoveTemplate move = machine.getActiveMove() == null ? null : Moves.getByName(machine.getActiveMove());
        TechnicalMachine tm = move == null ? null : TechnicalMachines.INSTANCE.getMoveToTM().get(move);
        if (tm == null) {
            return Component.translatable(key + "no_move");
        }
        if (machine.getBurnActive()) {
            return Component.translatable(key + "printing", tm.translatedMoveName());
        }
        if (machine.isOutputBlocked()) {
            return Component.translatable(key + "full", tm.translatedMoveName());
        }
        if (!machine.getItem(1).is(CobblemonItems.BLANK_TM)) {
            return Component.translatable(key + "missing", tm.translatedMoveName(), CobblemonItems.BLANK_TM.getDescription(), 1);
        }
        List<TechnicalMachineRecipe> recipe = tm.getClampedRecipe(3);
        for (int i = 0; recipe != null && i < recipe.size(); i++) {
            ItemStack inside = machine.getItem(2 + i);
            int has = recipe.get(i).getIngredient().test(inside) ? inside.getCount() : 0;
            ItemStack[] fits = recipe.get(i).getIngredient().getItems();
            if (has < recipe.get(i).getCount() && fits.length > 0) {
                return Component.translatable(key + "missing", tm.translatedMoveName(), fits[0].getHoverName(), recipe.get(i).getCount() - has);
            }
        }
        return Component.translatable(key + "ready", tm.translatedMoveName());
    }

    /** The pasture block entity lives in the bottom half; a source pointing at the top half reads the one below. */
    @Nullable
    public static PokemonPastureBlockEntity pastureEntity(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof PastureBlock
                && state.getValue(PastureBlock.Companion.getPART()) == PastureBlock.PasturePart.TOP) {
            pos = pos.below();
        }
        return level.getBlockEntity(pos) instanceof PokemonPastureBlockEntity pasture ? pasture : null;
    }

    public static MutableComponent pastureCount(Level level, BlockPos pos) {
        if (!cobblemonOn()) {
            return Component.empty();
        }
        PokemonPastureBlockEntity pasture = pastureEntity(level, pos);
        return pasture == null ? Component.empty()
                : Component.literal(pasture.getTetheredPokemon().size() + "/" + pasture.getMaxTethered());
    }
}
