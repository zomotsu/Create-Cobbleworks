package dev.factoriomon.automation;

import com.simibubi.create.api.contraption.BlockMovementChecks;
import dev.factoriomon.content.worker.PokeTreadmillBlock;
import com.cobblemon.mod.common.CobblemonBlockEntities;
import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.block.chest.GildedChestBlock;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorageType;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.registry.FmDisplaySources;
import dev.factoriomon.config.FmConfig;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/**
 * Module 0.2.0 «Agro and logistics»: Create machines with Cobblemon blocks (DESIGN_0_2.md). Harvesters are handled
 * by {@link CobbleHarvest} through the one mixin; everything else here uses Create's and NeoForge's registries and
 * Create's movement checks.
 * Every provider reads its {@code automation.*} flag when asked, so a flag that is off behaves as without FactorioMon.
 */
public final class FmAutomation {
    private static final DeferredRegister<ArmInteractionPointType> ARM_POINTS =
            DeferredRegister.create(CreateRegistries.ARM_INTERACTION_POINT_TYPE, FactorioMon.ID);
    private static final DeferredRegister<MountedItemStorageType<?>> STORAGE =
            DeferredRegister.create(CreateRegistries.MOUNTED_ITEM_STORAGE_TYPE, FactorioMon.ID);

    /** Final balance: the global loot modifier of {@code automation.healingMachineRequiresWrench}. */
    private static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, FactorioMon.ID);
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>, com.mojang.serialization.MapCodec<HealingMachineLootModifier>> HEALING_MACHINE_LOOT =
            LOOT_MODIFIERS.register("healing_machine_requires_wrench", () -> HealingMachineLootModifier.CODEC);

    public static final DeferredHolder<MountedItemStorageType<?>, GildedChestStorage.Type> GILDED_CHEST_STORAGE =
            STORAGE.register("gilded_chest", GildedChestStorage.Type::new);

    static {
        ARM_POINTS.register("gilded_chest", CobbleArmPoints.GildedChest::new);
        ARM_POINTS.register("campfire_pot", CobbleArmPoints.CampfirePot::new);
        ARM_POINTS.register("fossil_analyzer", CobbleArmPoints.FossilAnalyzer::new);
        ARM_POINTS.register("restoration_tank", CobbleArmPoints.RestorationTank::new);
        ARM_POINTS.register("tm_machine", CobbleArmPoints.TmMachine::new);
    }

    private FmAutomation() {
    }

    public static void register(IEventBus modBus) {
        ARM_POINTS.register(modBus);
        STORAGE.register(modBus);
        LOOT_MODIFIERS.register(modBus);
        HealingMachineWrench.register();
        TrainConductors.register();
        modBus.addListener(FmAutomation::registerCapabilities);
        modBus.addListener(FmAutomation::commonSetup);
    }

    /** The real gilded chests (seven colours), without the Gimmighoul chest. */
    public static List<GildedChestBlock> gildedChests() {
        List<GildedChestBlock> chests = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof GildedChestBlock chest && !chest.isFake()) {
                chests.add(chest);
            }
        }
        return chests;
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            FmDisplaySources.associate();
            // 1.2.0: the halves of the treadmill travel on a contraption together
            BlockMovementChecks.registerAttachedCheck((state, level, pos, side) -> state.getBlock() instanceof PokeTreadmillBlock
                    && side == PokeTreadmillBlock.toOtherHalf(state) ? BlockMovementChecks.CheckResult.SUCCESS : BlockMovementChecks.CheckResult.PASS);
            gildedChests().forEach(chest -> MountedItemStorageType.REGISTRY.register(chest, GILDED_CHEST_STORAGE.get()));
            // 0.9.0: a Create 6 Packager gives the vat only a package of one recipe (PLAN_090 6.1)
            com.simibubi.create.api.packager.unpacking.UnpackingHandler.REGISTRY.register(
                    dev.factoriomon.registry.FmBlocks.APOTHECARY_VAT.get(), VatUnpackingHandler.INSTANCE);
            // Create leaves crops without a collision box where they are when a contraption assembles; apricorns have
            // one, so a harvester turned sideways took the apricorn in front of it into the contraption, off its
            // leaves. With the flag on they count as such crops (DESIGN_0_2.md, section 2). 1.1.0: so does tumblestone beside a harvester.
            BlockMovementChecks.registerMovementNecessaryCheck((state, level, pos) ->
                    CobbleHarvest.staysPut(state, level, pos) ? BlockMovementChecks.CheckResult.FAIL : BlockMovementChecks.CheckResult.PASS);
        });
    }

    /**
     * Cobblemon registers no item handlers, NeoForge gives fallbacks only to vanilla block entities and Create has
     * none: without these, funnels, chutes, arms and portable storage interfaces do not see Cobblemon blocks
     * (only the vanilla hopper does). Skipped where some other mod already registered one.
     */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.EnergyStorage.ITEM, (stack, context) -> new RadarEnergyStorage(stack),
                dev.factoriomon.registry.FmItems.RADAR.get());
        var items = Capabilities.ItemHandler.BLOCK;
        if (!event.isBlockRegistered(items, CobblemonBlocks.GILDED_CHEST)) {
            event.registerBlockEntity(items, CobblemonBlockEntities.GILDED_CHEST, (chest, side) -> {
                if (!FmConfig.on(FmConfig.COMMON.gildedChests) || !GildedChestStorage.isRealChest(chest.getBlockState())) {
                    return null;
                }
                return side == null ? new InvWrapper(chest) : new SidedInvWrapper(chest, side);
            });
        }
        if (!event.isBlockRegistered(items, CobblemonBlocks.CAMPFIRE)) {
            // The pot's own face rules: seasonings from above into 10..12, other items into the grid 1..9, only slot 0
            // (the dish) can be taken. No side means a side face.
            event.registerBlockEntity(items, CobblemonBlockEntities.CAMPFIRE, (pot, side) ->
                    FmConfig.on(FmConfig.COMMON.campfirePots) ? new SidedInvWrapper(pot, side == null ? Direction.NORTH : side) : null);
        }
        if (!event.isBlockRegistered(items, CobblemonBlocks.DISPLAY_CASE)) {
            // One item in while empty, taken out only from below. No side means below.
            event.registerBlockEntity(items, CobblemonBlockEntities.DISPLAY_CASE, (display, side) ->
                    FmConfig.on(FmConfig.COMMON.displayCases) ? new SidedInvWrapper(display, side == null ? Direction.DOWN : side) : null);
        }
        if (!event.isBlockRegistered(items, CobblemonBlocks.FOSSIL_ANALYZER)) {
            event.registerBlockEntity(items, CobblemonBlockEntities.FOSSIL_ANALYZER, (analyzer, side) ->
                    FmConfig.on(FmConfig.COMMON.fossilMachines) ? new FossilAnalyzerHandler(analyzer, side) : null);
        }
        if (!event.isBlockRegistered(items, CobblemonBlocks.TM_MACHINE)) {
            event.registerBlockEntity(items, CobblemonBlockEntities.TM_MACHINE, (machine, side) ->
                    FmConfig.on(FmConfig.COMMON.tmMachines) ? new TmMachineHandler(machine) : null);
        }
        // 0.9.0: the Healing Machine takes Forge Energy (receive only) with Create: New Age; null otherwise, as without us
        var energy = Capabilities.EnergyStorage.BLOCK;
        if (!event.isBlockRegistered(energy, CobblemonBlocks.HEALING_MACHINE)) {
            event.registerBlockEntity(energy, CobblemonBlockEntities.HEALING_MACHINE, (machine, side) -> {
                if (!HealingPower.enabled()) {
                    return null;
                }
                return new BufferedEnergyStorage(machine, () -> FmConfig.healing().buffer(), () -> FmConfig.healing().maxReceive());
            });
        }
        if (!event.isBlockRegistered(items, CobblemonBlocks.RESTORATION_TANK)) {
            event.registerBlockEntity(items, CobblemonBlockEntities.RESTORATION_TANK, (tank, side) ->
                    FmConfig.on(FmConfig.COMMON.fossilMachines) ? new RestorationTankHandler(tank, side) : null);
        }
        // 0.9.0: the Restoration Tank takes organic slurry (any part of the multiblock) and Forge Energy
        var fluids = Capabilities.FluidHandler.BLOCK;
        if (!event.isBlockRegistered(fluids, CobblemonBlocks.RESTORATION_TANK)) {
            // By block, not by block entity type: the top part carries a plain FossilMultiblockEntity (the Monitor's type, which is not
            // valid for the tank block), the bottom a RestorationTankBlockEntity; both lead to the same structure
            event.registerBlock(fluids, (level, pos, state, be, side) ->
                    be instanceof com.cobblemon.mod.common.block.entity.FossilMultiblockEntity part
                            && FmConfig.on(FmConfig.COMMON.restorationTankSlurry) ? new RestorationTankFluidHandler(part) : null,
                    CobblemonBlocks.RESTORATION_TANK);
        }
        if (!event.isBlockRegistered(energy, CobblemonBlocks.RESTORATION_TANK)) {
            event.registerBlockEntity(energy, CobblemonBlockEntities.RESTORATION_TANK, (tank, side) ->
                    RestorationPower.enabled() ? RestorationPower.energy(tank) : null);
        }
    }
}
