package dev.factoriomon.registry;

import com.cobblemon.mod.common.CobblemonBlockEntities;
import com.cobblemon.mod.common.CobblemonBlocks;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.display.CalibratorProgressSource;
import dev.factoriomon.display.CalibratorStatusSource;
import dev.factoriomon.display.HealingChargeSource;
import dev.factoriomon.display.HealingPowerSource;
import dev.factoriomon.display.PastureSource;
import dev.factoriomon.display.RestorationSource;
import dev.factoriomon.display.TmMachineProgressSource;
import dev.factoriomon.display.TmMachineStatusSource;
import dev.factoriomon.display.VatProgressSource;
import dev.factoriomon.display.VatStatusSource;
import dev.factoriomon.display.WorkersSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Create Display Link sources of 0.8.0 (DESIGN.md 22). Create 6 keeps them in a registry; the blocks they read are
 * bound in {@link #associate()}, for ours and Cobblemon's alike. The registry is static, so the Cobblemon switch
 * ({@code automation.cobblemonDisplaySources}) makes those three sources empty instead of unregistering them.
 */
public final class FmDisplaySources {
    public static final DeferredRegister<DisplaySource> SOURCES = DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, FactorioMon.ID);

    public static final DeferredHolder<DisplaySource, CalibratorProgressSource> CALIBRATOR_PROGRESS = SOURCES.register("calibrator_progress", CalibratorProgressSource::new);
    public static final DeferredHolder<DisplaySource, CalibratorStatusSource> CALIBRATOR_STATUS = SOURCES.register("calibrator_status", CalibratorStatusSource::new);
    public static final DeferredHolder<DisplaySource, VatProgressSource> VAT_PROGRESS = SOURCES.register("apothecary_vat_progress", VatProgressSource::new);
    public static final DeferredHolder<DisplaySource, VatStatusSource> VAT_STATUS = SOURCES.register("apothecary_vat_status", VatStatusSource::new);
    public static final DeferredHolder<DisplaySource, WorkersSource> WORKERS = SOURCES.register("workers", WorkersSource::new);
    public static final DeferredHolder<DisplaySource, HealingChargeSource> HEALING_CHARGE = SOURCES.register("healing_machine_charge", HealingChargeSource::new);
    public static final DeferredHolder<DisplaySource, HealingPowerSource> HEALING_POWER = SOURCES.register("healing_machine_power", HealingPowerSource::new);
    public static final DeferredHolder<DisplaySource, RestorationSource> RESTORATION = SOURCES.register("restoration_tank_progress", RestorationSource::new);
    public static final DeferredHolder<DisplaySource, PastureSource> PASTURE = SOURCES.register("pasture_count", PastureSource::new);

    public static final DeferredHolder<DisplaySource, TmMachineProgressSource> TM_PROGRESS = SOURCES.register("tm_machine_progress", TmMachineProgressSource::new);
    public static final DeferredHolder<DisplaySource, TmMachineStatusSource> TM_STATUS = SOURCES.register("tm_machine_status", TmMachineStatusSource::new);

    private FmDisplaySources() {
    }

    public static void register(IEventBus modBus) {
        SOURCES.register(modBus);
    }

    /** From FMLCommonSetupEvent.enqueueWork. */
    public static void associate() {
        DisplaySource.BY_BLOCK_ENTITY.add(FmBlocks.CALIBRATOR_BE.get(), CALIBRATOR_PROGRESS.get());
        DisplaySource.BY_BLOCK_ENTITY.add(FmBlocks.CALIBRATOR_BE.get(), CALIBRATOR_STATUS.get());
        DisplaySource.BY_BLOCK_ENTITY.add(FmBlocks.APOTHECARY_VAT_BE.get(), VAT_PROGRESS.get());
        DisplaySource.BY_BLOCK_ENTITY.add(FmBlocks.APOTHECARY_VAT_BE.get(), VAT_STATUS.get());
        DisplaySource.BY_BLOCK_ENTITY.add(FmBlocks.POKE_DYNAMO_BE.get(), WORKERS.get());
        DisplaySource.BY_BLOCK_ENTITY.add(FmBlocks.POKE_TREADMILL_BE.get(), WORKERS.get());
        DisplaySource.BY_BLOCK_ENTITY.add(FmBlocks.POKE_HEARTH_BE.get(), WORKERS.get());
        DisplaySource.BY_BLOCK_ENTITY.add(FmBlocks.POKE_SPRING_BE.get(), WORKERS.get());
        DisplaySource.BY_BLOCK_ENTITY.add(FmBlocks.POKE_GENERATOR_BE.get(), WORKERS.get());
        DisplaySource.BY_BLOCK_ENTITY.add(FmBlocks.POKE_FREEZER_BE.get(), WORKERS.get());
        DisplaySource.BY_BLOCK_ENTITY.add(CobblemonBlockEntities.HEALING_MACHINE, HEALING_CHARGE.get());
        DisplaySource.BY_BLOCK_ENTITY.add(CobblemonBlockEntities.HEALING_MACHINE, HEALING_POWER.get());
        DisplaySource.BY_BLOCK_ENTITY.add(CobblemonBlockEntities.RESTORATION_TANK, RESTORATION.get());
        DisplaySource.BY_BLOCK_ENTITY.add(CobblemonBlockEntities.TM_MACHINE, TM_STATUS.get());
        DisplaySource.BY_BLOCK_ENTITY.add(CobblemonBlockEntities.TM_MACHINE, TM_PROGRESS.get());
        DisplaySource.BY_BLOCK.add(CobblemonBlocks.PASTURE, PASTURE.get());
    }
}
