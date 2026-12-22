package dev.factoriomon.client.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.data.FmTexts;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmItems;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * Ponder scenes of the Ball Calibrator (DESIGN.md 3.7) since 0.6.0 of the Stamp Press (also on the Ball Stamp) and since 0.7.1 of the Apothecary Vat. Schematics: {@code assets/factoriomon/ponder/*.nbt},
 * written by {@code tools/PonderSchematics.java}. Registered with {@code PonderIndex.addPlugin} from the client setup.
 */
public final class FmPonderPlugin implements PonderPlugin {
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
        // 0.7.1: the vat. Not in a Ponder tag: the scene is reached from the block, and the block is hidden in mode POT.
        helper.forComponents(FmBlocks.APOTHECARY_VAT.getId())
                .addStoryBoard(FmTexts.PONDER_APOTHECARY_VAT.id(), VatScenes::apothecaryVat)
                .addStoryBoard(FmTexts.PONDER_VAT_LOGISTICS.id(), VatScenes::logistics);
        helper.forComponents(FmBlocks.POKE_DYNAMO.getId())
                .addStoryBoard(FmTexts.PONDER_POKE_DYNAMO.id(), WorkerScenes::dynamo);
        helper.forComponents(FmBlocks.POKE_HEARTH.getId())
                .addStoryBoard(FmTexts.PONDER_POKE_HEARTH.id(), WorkerScenes::hearth);
        helper.forComponents(FmBlocks.POKE_SPRING.getId(), FmBlocks.POKE_FREEZER.getId())
                .addStoryBoard(FmTexts.PONDER_POKE_WATER.id(), WorkerScenes::water);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES).add(FmBlocks.BALL_CALIBRATOR.getId())
                .add(FmBlocks.STAMP_PRESS.getId());
        helper.addToTag(AllCreatePonderTags.KINETIC_SOURCES).add(FmBlocks.POKE_DYNAMO.getId());
    }
}
