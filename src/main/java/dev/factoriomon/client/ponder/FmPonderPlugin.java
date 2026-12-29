package dev.factoriomon.client.ponder;

import com.cobblemon.mod.common.CobblemonItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.automation.FmAutomation;
import dev.factoriomon.config.CookingMode;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.LidColor;
import dev.factoriomon.data.FmTexts;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmItems;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;

/**
 * Ponder scenes of the Ball Calibrator (DESIGN.md 3.7) since 0.6.0 of the Stamp Press (also on the Ball Stamp) and since 0.7.1 of the Apothecary Vat. Schematics: {@code assets/factoriomon/ponder/*.nbt},
 * written by {@code tools/PonderSchematics.java}. Registered with {@code PonderIndex.addPlugin} from the client setup.
 */
public final class FmPonderPlugin implements PonderPlugin {
    private static final String NEW_AGE = "create_new_age";
    public static final ResourceLocation COBBLEWORKS = FactorioMon.id("cobbleworks");

    @Override
    public String getModId() {
        return FactorioMon.ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(FmBlocks.BALL_CALIBRATOR.getId())
                .addStoryBoard(FmTexts.PONDER_BASICS.id(), CalibratorScenes::basics)
                .addStoryBoard(FmTexts.PONDER_LEVERS.id(), CalibratorScenes::levers)
                .addStoryBoard(FmTexts.PONDER_SCRAP_LOOP.id(), CalibratorScenes::scrapLoop);
        helper.forComponents(FmBlocks.STAMP_PRESS.getId(), FmItems.BALL_STAMP.getId())
                .addStoryBoard(FmTexts.PONDER_STAMP_PRESS.id(), StampPressScenes::stampPress);
        // 1.1.0: the way of a ball, from every part of it; after the Calibrator's own scenes
        helper.forComponents(FmBlocks.BALL_CALIBRATOR.getId(), FmBlocks.STAMP_PRESS.getId(), FmItems.BLANK_BALL_LID.getId(), FmItems.WASHED_APRICORN.getId(),
                        FmItems.LIDS.get(LidColor.RED).getId(), FmItems.LIDS.get(LidColor.WHITE).getId(), FmItems.MECHANISMS.get(FmItems.Tier.COPPER).getId(),
                        FactorioMon.id("wet_ball_lid"), FactorioMon.id("unfinished_poke_ball"), cobblemon("poke_ball"))
                .addStoryBoard(FmTexts.PONDER_BALL_LINE.id(), ProductionScenes::ballLine);
        helper.forComponents(AllBlocks.MECHANICAL_HARVESTER.getId(), cobblemon("red_apricorn"), cobblemon("yellow_apricorn"), cobblemon("green_apricorn"),
                        cobblemon("blue_apricorn"), cobblemon("pink_apricorn"), cobblemon("black_apricorn"), cobblemon("white_apricorn"),
                        cobblemon("oran_berry"), cobblemon("hearty_grains"), cobblemon("revival_herb"),
                        cobblemon("tumblestone"), cobblemon("sky_tumblestone"), cobblemon("black_tumblestone"))
                .addStoryBoard(FmTexts.PONDER_HARVEST.id(), CobblemonScenes::harvest);
        List<ResourceLocation> logistics = new ArrayList<>(List.of(cobblemon("fossil_analyzer")));
        FmAutomation.gildedChests().forEach(chest -> logistics.add(BuiltInRegistries.BLOCK.getKey(chest)));
        CobblemonItems.INSTANCE.getCampfire_pots().forEach(pot -> logistics.add(BuiltInRegistries.ITEM.getKey(pot)));
        helper.forComponents(logistics).addStoryBoard(FmTexts.PONDER_LOGISTICS.id(), CobblemonScenes::logistics);
        helper.forComponents(cobblemon("restoration_tank"), cobblemon("fossil_analyzer"), cobblemon("monitor"), cobblemon("healing_machine"),
                        FmFluids.ORGANIC_SLURRY.getBucket().orElseThrow().builtInRegistryHolder().key().location())
                .addStoryBoard(FmTexts.PONDER_MACHINES.id(), CobblemonScenes::machines);
        helper.forComponents(cobblemon("tm_machine"), cobblemon("blank_tm")).addStoryBoard(FmTexts.PONDER_TM_MACHINE.id(), CobblemonScenes::tmMachine);
        helper.forComponents(AllItems.SCHEDULE.getId(), AllBlocks.TRAIN_CONTROLS.getId()).addStoryBoard(FmTexts.PONDER_TRAIN_CONDUCTOR.id(), WorkerScenes::conductor);
        // 0.7.1: the vat. Not in a Ponder tag: the scene is reached from the block, and the block is hidden in mode POT.
        helper.forComponents(FmBlocks.APOTHECARY_VAT.getId())
                .addStoryBoard(FmTexts.PONDER_APOTHECARY_VAT.id(), VatScenes::apothecaryVat)
                .addStoryBoard(FmTexts.PONDER_VAT_LOGISTICS.id(), VatScenes::logistics);
        helper.forComponents(FmBlocks.POKE_DYNAMO.getId())
                .addStoryBoard(FmTexts.PONDER_POKE_DYNAMO.id(), WorkerScenes::dynamo);
        helper.forComponents(FmBlocks.POKE_TREADMILL.getId())
                .addStoryBoard(FmTexts.PONDER_POKE_TREADMILL.id(), WorkerScenes::treadmill);
        helper.forComponents(FmBlocks.POKE_HEARTH.getId())
                .addStoryBoard(FmTexts.PONDER_POKE_HEARTH.id(), WorkerScenes::hearth);
        if (ModList.get().isLoaded(NEW_AGE)) { // the scene shows its blocks
            helper.forComponents(FmBlocks.POKE_HEARTH.getId(), newAge("heat_pipe"), newAge("stirling_engine"))
                    .addStoryBoard(FmTexts.PONDER_POKE_HEARTH_PIPES.id(), WorkerScenes::hearthPipes);
        }
        helper.forComponents(FmBlocks.POKE_SPRING.getId(), FmBlocks.POKE_FREEZER.getId())
                .addStoryBoard(FmTexts.PONDER_POKE_WATER.id(), WorkerScenes::water);
        helper.forComponents(FmBlocks.POKE_GENERATOR.getId())
                .addStoryBoard(FmTexts.PONDER_POKE_GENERATOR.id(), WorkerScenes::generator);
        helper.forComponents(FmItems.RADAR.getId(), FmBlocks.POKE_GENERATOR.getId())
                .addStoryBoard(FmTexts.PONDER_POKEMON_RADAR.id(), RadarScenes::radar);
        if (ModList.get().isLoaded(NEW_AGE)) {
            helper.forComponents(FmItems.RADAR.getId(), newAge("basic_energiser"), newAge("advanced_energiser"), newAge("reinforced_energiser"))
                    .addStoryBoard(FmTexts.PONDER_RADAR_ENERGISER.id(), RadarScenes::energiser);
        }
        helper.forComponents(FmBlocks.POKE_HEARTH.getId(), FmBlocks.POKE_SPRING.getId(), FmBlocks.POKE_DYNAMO.getId(), cobblemon("pasture"))
                .addStoryBoard(FmTexts.PONDER_POKE_FARM.id(), WorkerScenes::farm);
    }

    private static ResourceLocation newAge(String path) {
        return ResourceLocation.fromNamespaceAndPath(NEW_AGE, path);
    }

    private static ResourceLocation cobblemon(String path) {
        return ResourceLocation.fromNamespaceAndPath("cobblemon", path);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES).add(FmBlocks.BALL_CALIBRATOR.getId())
                .add(FmBlocks.STAMP_PRESS.getId());
        // 1.1.0: everything with a scene of ours in one place of the Ponder index; Cobblemon's blocks stand for the scenes about them
        helper.registerTag(COBBLEWORKS).addToIndex().item(FmBlocks.BALL_CALIBRATOR.get(), true, false)
                .title("Create: Cobbleworks").description("Poké Ball production, Pokémon at work, and Create together with the blocks of Cobblemon").register();
        var tag = helper.addToTag(COBBLEWORKS);
        tag.add(FmBlocks.BALL_CALIBRATOR.getId()).add(FmBlocks.STAMP_PRESS.getId()).add(FmItems.BLANK_BALL_LID.getId())
                .add(FmBlocks.POKE_DYNAMO.getId()).add(FmBlocks.POKE_TREADMILL.getId()).add(FmBlocks.POKE_HEARTH.getId()).add(FmBlocks.POKE_SPRING.getId()).add(FmBlocks.POKE_FREEZER.getId())
                .add(FmBlocks.POKE_GENERATOR.getId()).add(FmItems.RADAR.getId())
                .add(cobblemon("pasture")).add(cobblemon("red_apricorn")).add(cobblemon("gilded_chest")).add(cobblemon("restoration_tank")).add(cobblemon("tm_machine"))
                .add(AllItems.SCHEDULE.getId());
        if (FmConfig.COMMON.cookingMode.get() == CookingMode.CREATE) { // hidden in mode POT
            tag.add(FmBlocks.APOTHECARY_VAT.getId());
        }
        helper.addToTag(AllCreatePonderTags.KINETIC_SOURCES).add(FmBlocks.POKE_DYNAMO.getId()).add(FmBlocks.POKE_TREADMILL.getId());
    }
}
