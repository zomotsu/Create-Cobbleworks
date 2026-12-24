package dev.factoriomon.registry;

import net.createmod.catnip.lang.FontHelper;
import net.minecraft.world.item.Item;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import com.simibubi.create.content.processing.AssemblyOperatorBlockItem;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.client.CalibratorRenderer;
import dev.factoriomon.client.CalibratorVisual;
import dev.factoriomon.client.PokeDynamoRenderer;
import dev.factoriomon.client.PokeDynamoVisual;
import dev.factoriomon.client.PokeTreadmillRenderer;
import dev.factoriomon.client.WorkerTankRenderer;
import dev.factoriomon.client.StampPressRenderer;
import dev.factoriomon.client.StampPressVisual;
import dev.factoriomon.client.ApothecaryVatRenderer;
import dev.factoriomon.client.ApothecaryVatVisual;
import dev.factoriomon.content.vat.ApothecaryVatArmPoint;
import dev.factoriomon.content.vat.ApothecaryVatBlock;
import dev.factoriomon.content.vat.ApothecaryVatBlockEntity;
import dev.factoriomon.content.vat.VatMath;
import dev.factoriomon.content.worker.PokeDynamoBlock;
import dev.factoriomon.content.worker.PokeDynamoBlockEntity;
import dev.factoriomon.content.worker.PokeTreadmillBlock;
import dev.factoriomon.content.worker.PokeTreadmillBlockEntity;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import dev.factoriomon.content.worker.PokeGeneratorBlock;
import dev.factoriomon.content.worker.PokeGeneratorBlockEntity;
import dev.factoriomon.content.worker.PokeHearthBlock;
import dev.factoriomon.content.worker.PokeFreezerBlock;
import dev.factoriomon.content.worker.PokeFreezerBlockEntity;
import dev.factoriomon.content.worker.PokeHearthBlockEntity;
import dev.factoriomon.content.worker.PokeSpringBlock;
import dev.factoriomon.content.worker.PokeSpringBlockEntity;
import dev.factoriomon.content.worker.WorkerArmPoint;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.calibrator.CalibratorArmPoint;
import dev.factoriomon.content.calibrator.CalibratorBlock;
import dev.factoriomon.content.calibrator.CalibratorBlockEntity;
import dev.factoriomon.data.FmLang;
import dev.factoriomon.content.stamp.StampPressBlock;
import dev.factoriomon.content.stamp.StampPressBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks of the mod: the Ball Calibrator (DESIGN.md 2.1, 3), the Stamp Press (0.6.0) and the Apothecary Vat (0.7.0). */
public final class FmBlocks {
    private static final CreateRegistrate R = FactorioMon.REGISTRATE;

    /** What the machine is for, under Shift: the keys {@code <block>.tooltip.*} of {@code FmTexts}, in the way of Create. */
    private static TooltipModifier about(Item item) {
        return new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE);
    }

    public static final BlockEntry<CalibratorBlock> BALL_CALIBRATOR = R.block("ball_calibrator", CalibratorBlock::new)
            .initialProperties(SharedProperties::stone)
            .properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).sound(SoundType.NETHERITE_BLOCK).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((c, p) -> p.getVariantBuilder(c.getEntry()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(p.models().getExistingFile(FactorioMon.id("block/ball_calibrator/block")))
                    .rotationY(((int) state.getValue(CalibratorBlock.HORIZONTAL_FACING).toYRot() + 180) % 360)
                    .build()))
            // Base impact, used by Create's tooltips and goggles; the block entity switches to the heavy value itself.
            .onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> FmConfig.calibrator().stressLight()))
            .lang("Ball Calibrator")
            .item()
            .model((c, p) -> p.withExistingParent(c.getName(), FactorioMon.id("block/ball_calibrator/item")))
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, about(item).andThen(KineticStats.create(item))))
            .build()
            .register();

    public static final BlockEntityEntry<CalibratorBlockEntity> CALIBRATOR_BE = R
            .blockEntity("ball_calibrator", CalibratorBlockEntity::new)
            .visual(() -> CalibratorVisual::new, true)
            .validBlocks(BALL_CALIBRATOR)
            .renderer(() -> CalibratorRenderer::new)
            .register();

    /** 0.6.0: the Stamp Press, a Mechanical Press with the ball stamp in its head (StampPressBlock). */
    public static final BlockEntry<StampPressBlock> STAMP_PRESS = R.block("stamp_press", StampPressBlock::new)
            .initialProperties(SharedProperties::stone)
            .properties(p -> p.mapColor(MapColor.PODZOL).noOcclusion())
            .transform(TagGen.axeOrPickaxe())
            .blockstate((c, p) -> p.getVariantBuilder(c.getEntry()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(p.models().getExistingFile(FactorioMon.id("block/stamp_press/block")))
                    .rotationY(((int) state.getValue(StampPressBlock.HORIZONTAL_FACING).toYRot() + 180) % 360)
                    .build()))
            .onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> FmBlocks.STAMP_PRESS_STRESS))
            .lang("Stamp Press")
            .item(AssemblyOperatorBlockItem::new)
            .model((c, p) -> p.withExistingParent(c.getName(), FactorioMon.id("block/stamp_press/item")))
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, about(item).andThen(KineticStats.create(item))))
            .build()
            .register();

    /** Stress of the Stamp Press, SU per RPM: the Mechanical Press's default. */
    public static final double STAMP_PRESS_STRESS = 8.0;

    public static final BlockEntityEntry<StampPressBlockEntity> STAMP_PRESS_BE = R
            .blockEntity("stamp_press", StampPressBlockEntity::new)
            .visual(() -> StampPressVisual::new)
            .validBlocks(STAMP_PRESS)
            .renderer(() -> StampPressRenderer::new)
            .register();

    /** 0.7.0: the Apothecary Vat (DESIGN.md 22), driven from the top; its model only points at Create textures. */
    public static final BlockEntry<ApothecaryVatBlock> APOTHECARY_VAT = R.block("apothecary_vat", ApothecaryVatBlock::new)
            .initialProperties(SharedProperties::copperMetal)
            .properties(p -> p.mapColor(MapColor.COLOR_ORANGE).sound(SoundType.COPPER).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((c, p) -> p.simpleBlock(c.getEntry(), p.models().getExistingFile(FactorioMon.id("block/apothecary_vat/block"))))
            .onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> VatMath.STRESS))
            .lang("Apothecary Vat")
            .item()
            .model((c, p) -> p.withExistingParent(c.getName(), FactorioMon.id("block/apothecary_vat/block")))
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, about(item).andThen(KineticStats.create(item))))
            .build()
            .register();

    public static final BlockEntityEntry<ApothecaryVatBlockEntity> APOTHECARY_VAT_BE = R
            .blockEntity("apothecary_vat", ApothecaryVatBlockEntity::new)
            .visual(() -> ApothecaryVatVisual::new, true)
            .validBlocks(APOTHECARY_VAT)
            .renderer(() -> ApothecaryVatRenderer::new)
            .register();

    /** 1.1.0 (PLAN_110): Pokémon of a Pasture turn the shaft. */
    public static final BlockEntry<PokeDynamoBlock> POKE_DYNAMO = R.block("poke_dynamo", PokeDynamoBlock::new)
            .initialProperties(SharedProperties::stone)
            .properties(p -> p.mapColor(MapColor.PODZOL).noOcclusion())
            .transform(TagGen.axeOrPickaxe())
            .blockstate((c, p) -> p.getVariantBuilder(c.getEntry()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(p.models().getExistingFile(FactorioMon.id("block/poke_dynamo/block")))
                    .rotationY(((int) state.getValue(PokeDynamoBlock.HORIZONTAL_FACING).toYRot() + 180) % 360)
                    .build()))
            .lang("Poké Dynamo")
            .item()
            .model((c, p) -> p.withExistingParent(c.getName(), FactorioMon.id("block/poke_dynamo/item")))
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, about(item)))
            .build()
            .register();

    public static final BlockEntityEntry<PokeDynamoBlockEntity> POKE_DYNAMO_BE = R
            .blockEntity("poke_dynamo", PokeDynamoBlockEntity::new)
            .visual(() -> PokeDynamoVisual::new, false)
            .validBlocks(POKE_DYNAMO)
            .renderer(() -> PokeDynamoRenderer::new)
            .register();

    /** 1.2.0 (PLAN_120): one Pokémon of a Pasture runs on it and turns the shaft. Two blocks long. */
    public static final BlockEntry<PokeTreadmillBlock> POKE_TREADMILL = R.block("poke_treadmill", PokeTreadmillBlock::new)
            .initialProperties(SharedProperties::stone)
            .properties(p -> p.mapColor(MapColor.PODZOL).noOcclusion())
            .transform(TagGen.axeOrPickaxe())
            .blockstate((c, p) -> p.getVariantBuilder(c.getEntry()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(p.models().getExistingFile(FactorioMon.id("block/poke_treadmill/" + (state.getValue(PokeTreadmillBlock.FRONT) ? "front" : "rear"))))
                    .rotationY(((int) state.getValue(PokeTreadmillBlock.HORIZONTAL_FACING).toYRot() + 180) % 360)
                    .build()))
            .loot((tables, block) -> tables.add(block, LootTable.lootTable().withPool(LootPool.lootPool()
                    .add(LootItem.lootTableItem(block))
                    .when(ExplosionCondition.survivesExplosion())
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(
                            StatePropertiesPredicate.Builder.properties().hasProperty(PokeTreadmillBlock.FRONT, false))))))
            .lang("Poké Treadmill")
            .item()
            .model((c, p) -> p.withExistingParent(c.getName(), FactorioMon.id("block/poke_treadmill/item")))
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, about(item)))
            .build()
            .register();

    public static final BlockEntityEntry<PokeTreadmillBlockEntity> POKE_TREADMILL_BE = R
            .blockEntity("poke_treadmill", PokeTreadmillBlockEntity::new)
            .visual(() -> SingleAxisRotatingVisual::shaft, true)
            .validBlocks(POKE_TREADMILL)
            .renderer(() -> PokeTreadmillRenderer::new)
            .register();

    /** 1.1.0 (PLAN_110 14): Fire Pokémon of a Pasture heat a boiler, a Basin or the Apothecary Vat above. */
    public static final BlockEntry<PokeHearthBlock> POKE_HEARTH = R.block("poke_hearth", PokeHearthBlock::new)
            .initialProperties(SharedProperties::stone)
            .properties(p -> p.mapColor(MapColor.COLOR_RED).lightLevel(PokeHearthBlock::light).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((c, p) -> p.getVariantBuilder(c.getEntry()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(p.models().getExistingFile(FactorioMon.id("block/poke_hearth/" + switch (state.getValue(BlazeBurnerBlock.HEAT_LEVEL)) {
                        case NONE -> "block";
                        case SMOULDERING -> "embers";
                        case FADING, KINDLED -> "lit";
                        case SEETHING -> "seething";
                    } + (state.getValue(PokeHearthBlock.BURNER) ? "_burner" : ""))))
                    .build()))
            .onRegister(block -> BoilerHeater.REGISTRY.register(block, PokeHearthBlock::boilerHeat))
            .lang("Poké Hearth")
            .item()
            .model((c, p) -> p.withExistingParent(c.getName(), FactorioMon.id("block/poke_hearth/lit")))
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, about(item)))
            .build()
            .register();

    public static final BlockEntityEntry<PokeHearthBlockEntity> POKE_HEARTH_BE = R
            .blockEntity("poke_hearth", PokeHearthBlockEntity::new)
            .validBlocks(POKE_HEARTH)
            .register();

    /** 1.1.0 (PLAN_110 15): Water Pokémon fill its tank. */
    public static final BlockEntry<PokeSpringBlock> POKE_SPRING = R.block("poke_spring", PokeSpringBlock::new)
            .initialProperties(SharedProperties::stone)
            .properties(p -> p.mapColor(MapColor.COLOR_ORANGE).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((c, p) -> p.simpleBlock(c.getEntry(), p.models().getExistingFile(FactorioMon.id("block/poke_spring/block"))))
            .lang("Poké Spring")
            .item()
            .model((c, p) -> p.withExistingParent(c.getName(), FactorioMon.id("block/poke_spring/block")))
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, about(item)))
            .build()
            .register();

    public static final BlockEntityEntry<PokeSpringBlockEntity> POKE_SPRING_BE = R
            .blockEntity("poke_spring", PokeSpringBlockEntity::new)
            .validBlocks(POKE_SPRING)
            .renderer(() -> WorkerTankRenderer::new)
            .register();

    /** 1.1.0 (PLAN_110 18): Electric Pokémon make Forge Energy. */
    public static final BlockEntry<PokeGeneratorBlock> POKE_GENERATOR = R.block("poke_generator", PokeGeneratorBlock::new)
            .initialProperties(SharedProperties::stone)
            .properties(p -> p.mapColor(MapColor.COLOR_YELLOW).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((c, p) -> p.simpleBlock(c.getEntry(), p.models().getExistingFile(FactorioMon.id("block/poke_generator/block"))))
            .lang("Poké Generator")
            .item()
            .model((c, p) -> p.withExistingParent(c.getName(), FactorioMon.id("block/poke_generator/block")))
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, about(item)))
            .build()
            .register();

    public static final BlockEntityEntry<PokeGeneratorBlockEntity> POKE_GENERATOR_BE = R
            .blockEntity("poke_generator", PokeGeneratorBlockEntity::new)
            .validBlocks(POKE_GENERATOR)
            .register();

    /** 1.1.0 (PLAN_110 15): Ice Pokémon turn water into ice. */
    public static final BlockEntry<PokeFreezerBlock> POKE_FREEZER = R.block("poke_freezer", PokeFreezerBlock::new)
            .initialProperties(SharedProperties::stone)
            .properties(p -> p.mapColor(MapColor.ICE).noOcclusion())
            .transform(TagGen.pickaxeOnly())
            .blockstate((c, p) -> p.simpleBlock(c.getEntry(), p.models().getExistingFile(FactorioMon.id("block/poke_freezer/block"))))
            .lang("Poké Freezer")
            .item()
            .model((c, p) -> p.withExistingParent(c.getName(), FactorioMon.id("block/poke_freezer/block")))
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, about(item)))
            .build()
            .register();

    public static final BlockEntityEntry<PokeFreezerBlockEntity> POKE_FREEZER_BE = R
            .blockEntity("poke_freezer", PokeFreezerBlockEntity::new)
            .validBlocks(POKE_FREEZER)
            .renderer(() -> WorkerTankRenderer::new)
            .register();

    private static final DeferredRegister<ArmInteractionPointType> ARM_POINTS =
            DeferredRegister.create(CreateRegistries.ARM_INTERACTION_POINT_TYPE, FactorioMon.ID);

    static {
        ARM_POINTS.register("ball_calibrator", CalibratorArmPoint.Type::new);
        ARM_POINTS.register("apothecary_vat", ApothecaryVatArmPoint.Type::new);
        ARM_POINTS.register("workers", WorkerArmPoint.Type::new);
        FmLang.ru("block." + FactorioMon.ID + ".ball_calibrator", "Калибратор шаров");
        FmLang.ru("block." + FactorioMon.ID + ".stamp_press", "Штамп-пресс");
        FmLang.ru("block." + FactorioMon.ID + ".apothecary_vat", "Аптечный чан");
        FmLang.ru("block." + FactorioMon.ID + ".poke_dynamo", "Поке-динамо");
        FmLang.ru("block." + FactorioMon.ID + ".poke_treadmill", "Поке-дорожка");
        FmLang.ru("block." + FactorioMon.ID + ".poke_hearth", "Поке-очаг");
        FmLang.ru("block." + FactorioMon.ID + ".poke_spring", "Поке-родник");
        FmLang.ru("block." + FactorioMon.ID + ".poke_generator", "Поке-генератор");
        FmLang.ru("block." + FactorioMon.ID + ".poke_freezer", "Поке-морозильник");
    }

    private FmBlocks() {
    }

    public static void register(IEventBus modBus) {
        ARM_POINTS.register(modBus);
        modBus.addListener(FmBlocks::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CALIBRATOR_BE.get(), CalibratorBlockEntity::itemCapability);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CALIBRATOR_BE.get(), CalibratorBlockEntity::fluidCapability);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, POKE_DYNAMO_BE.get(), (be, side) -> be.crew().automation());
        // Both halves take berries, only the rear one has a block entity
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, be, side) -> {
            PokeTreadmillBlockEntity treadmill = PokeTreadmillBlock.treadmill(level, pos, state);
            return treadmill == null ? null : treadmill.crew().automation();
        }, POKE_TREADMILL.get());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, POKE_HEARTH_BE.get(), PokeHearthBlockEntity::itemCapability);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, POKE_SPRING_BE.get(), PokeSpringBlockEntity::itemCapability);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, POKE_FREEZER_BE.get(), PokeFreezerBlockEntity::itemCapability);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, POKE_GENERATOR_BE.get(), PokeGeneratorBlockEntity::itemCapability);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, POKE_GENERATOR_BE.get(), PokeGeneratorBlockEntity::energyCapability);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, POKE_SPRING_BE.get(), (be, side) -> be.tank());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, POKE_FREEZER_BE.get(), (be, side) -> be.tank());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, APOTHECARY_VAT_BE.get(), ApothecaryVatBlockEntity::itemCapability);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, APOTHECARY_VAT_BE.get(), ApothecaryVatBlockEntity::fluidCapability);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, APOTHECARY_VAT_BE.get(), ApothecaryVatBlockEntity::energyCapability);
    }
}
