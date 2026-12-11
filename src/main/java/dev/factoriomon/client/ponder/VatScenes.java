package dev.factoriomon.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.factoriomon.data.FmTexts;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * 0.7.1: the Ponder scene of the Apothecary Vat. Schematic {@code ponder/apothecary_vat.nbt} (see
 * {@code tools/PonderSchematics.java}): casing pedestal (2,1,2), the vat (2,2,2), a vertical shaft (2,3,2), a creative motor
 * (2,4,2) facing down, a fluid pipe line (3..4,2,2). Four steps, nine texts in the order of
 * {@link FmTexts#PONDER_APOTHECARY_VAT}: rotation, water, power (energy tiers and the Blaze Burner), ingredients and results.
 * Ponder numbers the texts by the order of the {@code text(...)} calls, so the calls below follow that order exactly.
 */
public final class VatScenes {
    private VatScenes() {
    }

    private static ItemStack cobblemon(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", path)));
    }

    public static void apothecaryVat(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_APOTHECARY_VAT;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(texts.id(), texts.titleEn());
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.85f);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos pedestal = util.grid().at(2, 1, 2);
        BlockPos vat = util.grid().at(2, 2, 2);
        Selection pedestalSel = util.select().position(pedestal);
        Selection vatSel = util.select().position(vat);
        Selection drive = util.select().fromTo(2, 3, 2, 2, 4, 2);
        Selection pipes = util.select().fromTo(3, 2, 2, 4, 2, 2);
        Selection kinetic = vatSel.copy().add(drive);

        scene.world().showSection(pedestalSel, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(vatSel, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(10);

        // 1. Rotation from above, from 32 RPM
        scene.world().setKineticSpeed(kinetic, 32);
        Vec3 top = util.vector().topOf(vat);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(top).placeNearTarget();
        scene.idle(60);
        scene.world().setKineticSpeed(kinetic, 128);
        scene.idle(20);
        scene.world().setKineticSpeed(kinetic, 256);
        scene.idle(30);
        scene.world().setKineticSpeed(kinetic, 64);

        // 2. Water: a bucket or a pipe, never from the top
        scene.world().showSection(pipes, Direction.WEST);
        scene.idle(10);
        Vec3 east = util.vector().blockSurface(vat, Direction.EAST);
        Vec3 north = util.vector().blockSurface(vat, Direction.NORTH);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(east).placeNearTarget();
        scene.idle(20);
        scene.overlay().showControls(north, Pointing.RIGHT, 40).rightClick().withItem(new ItemStack(Items.WATER_BUCKET));
        scene.idle(80);

        boolean newAge = dev.factoriomon.config.VatPowerSource.newAgeActive(); // 1.0.1: energy steps with New Age, the burner step without
        if (!newAge) {
            next[0] += 2;
        }
        // 3. Energy tiers I..VI
        if (newAge) {
        scene.overlay().showText(80).attachKeyFrame().text(texts.text(next[0]++))
                .pointAt(util.vector().blockSurface(vat, Direction.WEST)).placeNearTarget();
        scene.idle(10);
        scene.effects().indicateSuccess(vat);
        scene.idle(80);
        scene.overlay().showText(110).colored(PonderPalette.GREEN).text(texts.text(next[0]++))
                .pointAt(util.vector().blockSurface(vat, Direction.WEST)).placeNearTarget();
        scene.idle(120);
        next[0]++; // the burner text is not used here
        } else {
        // Without New Age: a Blaze Burner below runs the vat
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.FAST).text(texts.text(next[0]++))
                .pointAt(util.vector().blockSurface(pedestal, Direction.SOUTH)).placeNearTarget();
        scene.idle(10);
        scene.world().setBlock(pedestal, burner(HeatLevel.KINDLED), true);
        scene.idle(40);
        scene.world().setBlock(pedestal, burner(HeatLevel.SEETHING), true);
        scene.idle(60);
        }

        // 4. Ingredients: strict mix, Shift + right-click to take the extra back, the result
        Vec3 south = util.vector().blockSurface(vat, Direction.SOUTH);
        scene.overlay().showText(80).attachKeyFrame().text(texts.text(next[0]++)).pointAt(south).placeNearTarget();
        scene.idle(10);
        scene.overlay().showControls(south, Pointing.RIGHT, 30).rightClick().withItem(cobblemon("medicinal_brew"));
        scene.idle(30);
        scene.overlay().showControls(south, Pointing.RIGHT, 30).rightClick().withItem(cobblemon("sitrus_berry"));
        scene.idle(50);
        scene.overlay().showText(110).colored(PonderPalette.RED).text(texts.text(next[0]++)).pointAt(south).placeNearTarget();
        scene.idle(120);
        scene.overlay().showText(90).text(texts.text(next[0]++)).pointAt(south).placeNearTarget();
        scene.idle(10);
        scene.overlay().showControls(south, Pointing.RIGHT, 50).rightClick().whileSneaking();
        scene.idle(80);
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++))
                .pointAt(south).placeNearTarget();
        scene.idle(10);
        scene.overlay().showControls(south, Pointing.RIGHT, 40).rightClick().withItem(cobblemon("hyper_potion"));
        scene.idle(90);
    }

    /** 0.9.0: packages at the vat. Four texts in the order of {@link FmTexts#PONDER_VAT_LOGISTICS}; the schematic is the vat's. */
    public static void logistics(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_VAT_LOGISTICS;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(texts.id(), texts.titleEn());
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.85f);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);
        BlockPos vat = util.grid().at(2, 2, 2);
        scene.world().showSection(util.select().position(util.grid().at(2, 1, 2)), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(vat), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(3, 2, 2, 4, 2, 2), Direction.WEST);
        scene.idle(10);
        Vec3 south = util.vector().blockSurface(vat, Direction.SOUTH);
        scene.overlay().showText(100).attachKeyFrame().text(texts.text(next[0]++)).pointAt(south).placeNearTarget();
        scene.idle(110);
        scene.overlay().showText(100).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(south).placeNearTarget();
        scene.idle(10);
        scene.effects().indicateSuccess(vat);
        scene.idle(100);
        scene.overlay().showText(100).attachKeyFrame().colored(PonderPalette.RED).text(texts.text(next[0]++)).pointAt(south).placeNearTarget();
        scene.idle(10);
        scene.effects().indicateRedstone(vat);
        scene.idle(100);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++))
                .pointAt(util.vector().blockSurface(vat, Direction.WEST)).placeNearTarget();
        scene.idle(100);
    }

    private static net.minecraft.world.level.block.state.BlockState burner(HeatLevel level) {
        return AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, level);
    }
}
