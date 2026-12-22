package dev.factoriomon.client.ponder;

import com.cobblemon.mod.common.CobblemonItems;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.factoriomon.content.Coat;
import dev.factoriomon.content.Coating;
import dev.factoriomon.content.LidColor;
import dev.factoriomon.content.WetBallLidItem;
import dev.factoriomon.data.FmTexts;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * 1.1.0: the whole way of a Poké Ball, two rows of stations: mixer, saw and spout at the back, campfire, press and
 * Calibrator in front, both from the viewer's left (high x) to the right.
 */
public final class ProductionScenes {
    private ProductionScenes() {
    }

    public static void ballLine(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_BALL_LINE;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(texts.id(), texts.titleEn());
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.8f);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(10);

        // 1. Sap
        BlockPos mixer = util.grid().at(5, 3, 5);
        BlockPos sapBasin = util.grid().at(5, 1, 5);
        ItemStack apricorn = new ItemStack(CobblemonItems.RED_APRICORN);
        ItemStack washed = FmItems.WASHED_APRICORN.asStack();
        scene.world().showSection(util.select().fromTo(sapBasin, mixer), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(mixer), 64);
        scene.world().modifyBlockEntity(sapBasin, BasinBlockEntity.class,
                be -> be.inputTank.getPrimaryHandler().fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE));
        scene.idle(10);
        Vec3 basinSide = util.vector().blockSurface(sapBasin, Direction.WEST);
        scene.overlay().showText(100).attachKeyFrame().text(texts.text(next[0]++)).pointAt(basinSide).placeNearTarget();
        scene.overlay().showControls(util.vector().topOf(sapBasin), Pointing.RIGHT, 40).withItem(apricorn);
        scene.idle(10);
        scene.world().modifyBlockEntity(mixer, MechanicalMixerBlockEntity.class, MechanicalMixerBlockEntity::startProcessingBasin);
        scene.idle(45);
        scene.world().modifyBlockEntity(sapBasin, BasinBlockEntity.class, be -> {
            be.inputTank.getPrimaryHandler().drain(1000, FluidAction.EXECUTE);
            be.inputTank.getPrimaryHandler().fill(new FluidStack(FmFluids.APRICORN_SAP.get(LidColor.RED).get(), 1000), FluidAction.EXECUTE);
        });
        scene.overlay().showControls(util.vector().topOf(sapBasin), Pointing.RIGHT, 40).withItem(washed);
        scene.idle(55);

        // 2. Lids
        BlockPos saw = util.grid().at(3, 1, 5);
        scene.world().showSection(util.select().position(saw), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(saw), 64);
        scene.idle(10);
        scene.overlay().showText(80).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().topOf(saw)).placeNearTarget();
        scene.overlay().showControls(util.vector().topOf(saw), Pointing.DOWN, 30).withItem(washed);
        scene.idle(40);
        scene.overlay().showControls(util.vector().topOf(saw), Pointing.DOWN, 40).withItem(FmItems.BLANK_BALL_LID.asStack(2));
        scene.idle(50);

        // 3. Sap on the lids
        BlockPos depot = util.grid().at(1, 1, 5);
        BlockPos spout = util.grid().at(1, 3, 5);
        ItemStack wet = WetBallLidItem.withCoating(FmItems.WET_BALL_LID.get(), Coating.of(FmItems.BLANK_BALL_LID.get(), Coat.of(LidColor.RED)), 1);
        scene.world().showSection(util.select().fromTo(depot, spout), Direction.DOWN);
        scene.world().modifyBlockEntity(spout, SpoutBlockEntity.class, be -> be.getBehaviour(SmartFluidTankBehaviour.TYPE)
                .getPrimaryHandler().fill(new FluidStack(FmFluids.APRICORN_SAP.get(LidColor.RED).get(), 1000), FluidAction.EXECUTE));
        scene.idle(10);
        scene.world().createItemOnBeltLike(depot, Direction.NORTH, FmItems.BLANK_BALL_LID.asStack());
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(spout, Direction.WEST)).placeNearTarget();
        scene.idle(20);
        scene.world().modifyBlockEntity(spout, SpoutBlockEntity.class, be -> be.processingTicks = SpoutBlockEntity.FILLING_TIME);
        scene.idle(20);
        scene.world().removeItemsFromBelt(depot);
        scene.world().createItemOnBeltLike(depot, Direction.UP, wet);
        scene.overlay().showControls(util.vector().topOf(depot), Pointing.RIGHT, 40).withItem(wet);
        scene.idle(60);

        // 4. Firing
        BlockPos fire = util.grid().at(5, 1, 1);
        ItemStack red = FmItems.LIDS.get(LidColor.RED).asStack();
        ItemStack white = FmItems.LIDS.get(LidColor.WHITE).asStack();
        scene.world().showSection(util.select().position(fire), Direction.DOWN);
        scene.idle(10);
        Vec3 fireTop = util.vector().topOf(fire).subtract(0, 0.4, 0);
        scene.overlay().showText(110).attachKeyFrame().text(texts.text(next[0]++)).pointAt(fireTop).placeNearTarget();
        scene.overlay().showControls(fireTop, Pointing.DOWN, 40).rightClick().withItem(wet);
        scene.idle(50);
        scene.overlay().showControls(fireTop, Pointing.DOWN, 50).withItem(red);
        scene.idle(70);

        // 5. The mechanism, 6. the ball put together
        BlockPos basin = util.grid().at(3, 1, 1);
        BlockPos press = util.grid().at(3, 3, 1);
        ItemStack mechanism = FmItems.MECHANISMS.get(FmItems.Tier.COPPER).asStack();
        ItemStack unfinished = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("factoriomon", "unfinished_poke_ball")));
        Vec3 basinTop = util.vector().topOf(basin);
        scene.world().showSection(util.select().position(basin), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(110).attachKeyFrame().text(texts.text(next[0]++)).pointAt(basinTop).placeNearTarget();
        scene.overlay().showControls(basinTop, Pointing.DOWN, 90).withItem(mechanism);
        scene.idle(120);
        scene.world().showSection(util.select().position(press), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(press), 64);
        scene.idle(10);
        scene.overlay().showText(100).text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(basin, Direction.WEST)).placeNearTarget();
        scene.overlay().showControls(basinTop, Pointing.LEFT, 30).withItem(red);
        scene.overlay().showControls(basinTop, Pointing.RIGHT, 30).withItem(white);
        scene.idle(30);
        scene.world().modifyBlockEntity(press, MechanicalPressBlockEntity.class, be -> be.getPressingBehaviour().start(PressingBehaviour.Mode.BASIN));
        scene.idle(35);
        scene.overlay().showControls(basinTop, Pointing.RIGHT, 40).withItem(unfinished);
        scene.idle(45);

        // 7. Calibrating
        BlockPos calibrator = util.grid().at(1, 1, 1);
        ItemStack ball = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", "poke_ball")), 2);
        scene.world().showSection(util.select().position(calibrator), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(calibrator), 64);
        scene.idle(10);
        Vec3 top = util.vector().topOf(calibrator);
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++))
                .pointAt(top).placeNearTarget();
        scene.overlay().showControls(top, Pointing.DOWN, 30).withItem(unfinished);
        scene.idle(45);
        scene.effects().indicateSuccess(calibrator);
        scene.overlay().showControls(top, Pointing.DOWN, 45).withItem(ball);
        scene.idle(55);
        scene.overlay().showText(80).text(texts.text(next[0]++)).independent(20);
        scene.idle(90);
    }
}
