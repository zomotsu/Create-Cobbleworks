package dev.factoriomon.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.logistics.funnel.FunnelBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.factoriomon.content.Ball;
import dev.factoriomon.content.calibrator.CalibratorBlockEntity;
import dev.factoriomon.data.FmTexts;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Three scenes of DESIGN.md 3.7. Every schematic: 5×5 base plate, Calibrator at (2,1,2) facing north, shaft
 * (2,1,3) and creative motor (2,1,4) behind it. Scene texts come from {@link FmTexts} in order, so the lang keys
 * {@code text_1…} written there match.
 */
public final class CalibratorScenes {
    private CalibratorScenes() {
    }

    /** Hands out the texts of one scene in order. */
    private static final class Texts {
        private final FmTexts.Scene scene;
        private int next;

        Texts(FmTexts.Scene scene) {
            this.scene = scene;
        }

        String next() {
            return scene.text(next++);
        }
    }


    // 1. Windows, input, output, goggles

    public static void basics(SceneBuilder builder, SceneBuildingUtil util) {
        Texts t = new Texts(FmTexts.PONDER_BASICS);
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(FmTexts.PONDER_BASICS.id(), FmTexts.PONDER_BASICS.titleEn());
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);

        BlockPos calibrator = util.grid().at(2, 1, 2);
        Selection calibratorSel = util.select().position(calibrator);
        Selection drive = util.select().fromTo(2, 1, 3, 2, 1, 4);
        Selection topFunnel = util.select().position(2, 2, 2);
        Selection sideFunnel = util.select().position(1, 1, 2);
        scene.world().setKineticSpeed(calibratorSel.add(drive), 0);
        scene.idle(10);

        scene.world().showSection(calibratorSel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).attachKeyFrame().text(t.next())
                .pointAt(util.vector().topOf(calibrator)).placeNearTarget();
        scene.idle(80);

        scene.world().showSection(drive, Direction.NORTH);
        scene.idle(10);
        scene.world().setKineticSpeed(calibratorSel.add(drive), 48);
        scene.effects().indicateSuccess(calibrator);
        scene.overlay().showText(60).text(t.next())
                .pointAt(util.vector().blockSurface(calibrator, Direction.SOUTH)).placeNearTarget();
        scene.idle(70);

        scene.world().showSection(topFunnel, Direction.DOWN);
        scene.idle(10);
        ItemStack ancient = FmItems.UNCALIBRATED.get(Ball.ANCIENT_POKE).asStack();
        scene.overlay().showControls(util.vector().topOf(calibrator.above()), Pointing.DOWN, 40).withItem(ancient);
        scene.world().modifyBlockEntity(calibrator, CalibratorBlockEntity.class, be -> be.inputHandler().setStackInSlot(0, ancient.copyWithCount(4)));
        scene.overlay().showText(60).attachKeyFrame().text(t.next())
                .pointAt(util.vector().topOf(calibrator.above())).placeNearTarget();
        scene.idle(70);

        scene.overlay().showText(70).attachKeyFrame().text(t.next())
                .pointAt(util.vector().centerOf(calibrator)).placeNearTarget();
        scene.idle(80);
        scene.overlay().showText(70).colored(PonderPalette.GREEN).text(t.next())
                .pointAt(util.vector().centerOf(calibrator)).placeNearTarget();
        scene.idle(80);

        scene.world().setKineticSpeed(calibratorSel.add(drive), 128);
        scene.effects().indicateRedstone(calibrator);
        scene.idle(20);
        scene.world().modifyBlockEntity(calibrator, CalibratorBlockEntity.class, be -> {
            be.inputHandler().setStackInSlot(0, ancient.copyWithCount(3));
            be.outputHandler().setStackInSlot(0, FmItems.SPLINTERED_ANCIENT_CASING.asStack());
        });
        scene.overlay().showText(70).attachKeyFrame().colored(PonderPalette.RED).text(t.next())
                .pointAt(util.vector().centerOf(calibrator)).placeNearTarget();
        scene.idle(80);

        scene.world().setKineticSpeed(calibratorSel.add(drive), 256);
        ItemStack sport = FmItems.UNCALIBRATED.get(Ball.SPORT).asStack();
        scene.world().modifyBlockEntity(calibrator, CalibratorBlockEntity.class, be -> be.inputHandler().setStackInSlot(0, sport.copyWithCount(4)));
        scene.overlay().showControls(util.vector().topOf(calibrator.above()), Pointing.DOWN, 40).withItem(sport);
        scene.overlay().showText(80).attachKeyFrame().text(t.next())
                .pointAt(util.vector().centerOf(calibrator)).placeNearTarget();
        scene.idle(90);

        scene.world().showSection(sideFunnel, Direction.EAST);
        scene.idle(10);
        ItemStack ball = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobblemon", "sport_ball")), 2);
        scene.world().createItemEntity(util.vector().centerOf(calibrator.west(2)), util.vector().of(-0.05, 0.1, 0), ball);
        scene.overlay().showText(70).attachKeyFrame().text(t.next())
                .pointAt(util.vector().blockSurface(calibrator.west(), Direction.WEST)).placeNearTarget();
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(calibrator), Pointing.DOWN, 60).withItem(AllItems.GOGGLES.asStack());
        scene.overlay().showText(70).text(t.next())
                .pointAt(util.vector().topOf(calibrator)).placeNearTarget();
        scene.idle(80);
    }

    // 2. Levers: die, enamel, exact window

    public static void levers(SceneBuilder builder, SceneBuildingUtil util) {
        Texts t = new Texts(FmTexts.PONDER_LEVERS);
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(FmTexts.PONDER_LEVERS.id(), FmTexts.PONDER_LEVERS.titleEn());
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);

        BlockPos calibrator = util.grid().at(2, 1, 2);
        Selection kinetic = util.select().fromTo(2, 1, 2, 2, 1, 4);
        Selection pipes = util.select().fromTo(3, 1, 2, 4, 1, 2);
        scene.world().showSection(kinetic, Direction.DOWN);
        scene.world().setKineticSpeed(kinetic, 256);
        // Sport ball: iron tier, high window (the Great ball is a copper, low-window ball since 0.3.0)
        ItemStack sport = FmItems.UNCALIBRATED.get(Ball.SPORT).asStack();
        scene.world().modifyBlockEntity(calibrator, CalibratorBlockEntity.class, be -> be.inputHandler().setStackInSlot(0, sport.copyWithCount(8)));
        scene.idle(20);

        scene.world().modifyBlockEntity(calibrator, CalibratorBlockEntity.class,
                be -> be.outputHandler().setStackInSlot(0, FmItems.DEFORMED_IRON_CASING.asStack()));
        scene.overlay().showText(60).attachKeyFrame().colored(PonderPalette.RED).text(t.next())
                .pointAt(util.vector().centerOf(calibrator)).placeNearTarget();
        scene.idle(70);
        scene.overlay().showText(60).text(t.next())
                .pointAt(util.vector().topOf(calibrator)).placeNearTarget();
        scene.idle(70);
        scene.overlay().showText(90).text(t.next())
                .pointAt(util.vector().topOf(calibrator)).placeNearTarget();
        scene.idle(100);

        ItemStack die = FmItems.PRECISION_CALIBRATION_DIE.asStack();
        scene.overlay().showControls(util.vector().blockSurface(calibrator, Direction.NORTH), Pointing.RIGHT, 50).rightClick().withItem(die);
        scene.idle(10);
        scene.world().modifyBlockEntity(calibrator, CalibratorBlockEntity.class, be -> be.setDie(die));
        scene.overlay().showText(80).attachKeyFrame().colored(PonderPalette.GREEN).text(t.next())
                .pointAt(util.vector().blockSurface(calibrator, Direction.NORTH)).placeNearTarget();
        scene.idle(90);

        scene.world().showSection(pipes, Direction.WEST);
        scene.idle(10);
        scene.world().modifyBlockEntity(calibrator, CalibratorBlockEntity.class,
                be -> be.getTank().fill(new net.neoforged.neoforge.fluids.FluidStack((net.minecraft.world.level.material.Fluid) FmFluids.BOILED_ENAMEL.getSource(), 1000),
                        net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE));
        FmFluids.BOILED_ENAMEL.getBucket().ifPresent(bucket -> scene.overlay()
                .showControls(util.vector().topOf(calibrator.east(2)), Pointing.DOWN, 50).withItem(new ItemStack(bucket)));
        scene.overlay().showText(80).attachKeyFrame().colored(PonderPalette.GREEN).text(t.next())
                .pointAt(util.vector().blockSurface(calibrator, Direction.EAST)).placeNearTarget();
        scene.idle(90);

        scene.overlay().showControls(util.vector().topOf(calibrator.south(2)), Pointing.DOWN, 60)
                .withItem(AllBlocks.ROTATION_SPEED_CONTROLLER.asStack());
        scene.world().setKineticSpeed(kinetic, 224);
        scene.effects().indicateSuccess(calibrator);
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.GREEN).text(t.next())
                .pointAt(util.vector().topOf(calibrator.south(2))).placeNearTarget();
        scene.idle(100);

        scene.world().modifyBlockEntity(calibrator, CalibratorBlockEntity.class, be -> {
            be.outputHandler().setStackInSlot(0, ItemStack.EMPTY);
        });
        scene.overlay().showText(70).attachKeyFrame().colored(PonderPalette.GREEN).text(t.next())
                .pointAt(util.vector().centerOf(calibrator)).placeNearTarget();
        scene.idle(80);
        ItemStack master = FmItems.UNCALIBRATED.get(Ball.MASTER).asStack();
        scene.overlay().showControls(util.vector().topOf(calibrator), Pointing.DOWN, 50).withItem(master);
        scene.overlay().showText(60).text(t.next())
                .pointAt(util.vector().topOf(calibrator)).placeNearTarget();
        scene.idle(70);
    }

    // 3. Scrap loop

    public static void scrapLoop(SceneBuilder builder, SceneBuildingUtil util) {
        Texts t = new Texts(FmTexts.PONDER_SCRAP_LOOP);
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(FmTexts.PONDER_SCRAP_LOOP.id(), FmTexts.PONDER_SCRAP_LOOP.titleEn());
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);

        BlockPos calibrator = util.grid().at(2, 1, 2);
        Selection kinetic = util.select().fromTo(2, 1, 2, 2, 1, 4);
        BlockPos scrapFunnel = util.grid().at(1, 1, 2);
        BlockPos ballFunnel = util.grid().at(3, 1, 2);
        scene.world().showSection(kinetic, Direction.DOWN);
        scene.world().setKineticSpeed(kinetic, 256);
        scene.idle(15);

        ItemStack casing = FmItems.DEFORMED_IRON_CASING.asStack();
        ItemStack ball = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobblemon", "sport_ball")), 3);
        scene.world().modifyBlockEntity(calibrator, CalibratorBlockEntity.class, be -> {
            be.outputHandler().setStackInSlot(0, ball.copy());
            be.outputHandler().setStackInSlot(1, casing.copy());
        });
        scene.overlay().showText(60).attachKeyFrame().text(t.next())
                .pointAt(util.vector().centerOf(calibrator)).placeNearTarget();
        scene.idle(70);

        scene.world().showSection(util.select().position(scrapFunnel), Direction.EAST);
        scene.world().setFilterData(util.select().position(scrapFunnel), FunnelBlockEntity.class, casing);
        scene.idle(10);
        Vec3 filter = util.vector().topOf(scrapFunnel).add(0, -0.25, 0);
        scene.overlay().showFilterSlotInput(filter, Direction.WEST, 50);
        scene.overlay().showText(70).attachKeyFrame().text(t.next())
                .pointAt(util.vector().blockSurface(scrapFunnel, Direction.WEST)).placeNearTarget();
        scene.idle(30);
        scene.world().modifyBlockEntity(calibrator, CalibratorBlockEntity.class,
                be -> be.outputHandler().setStackInSlot(1, ItemStack.EMPTY));
        scene.world().createItemEntity(util.vector().centerOf(scrapFunnel.west()), util.vector().of(-0.05, 0.1, 0), casing);
        scene.idle(50);

        scene.overlay().showControls(util.vector().topOf(scrapFunnel.west()), Pointing.DOWN, 60)
                .withItem(AllBlocks.CRUSHING_WHEEL.asStack());
        scene.overlay().showText(80).text(t.next())
                .pointAt(util.vector().topOf(scrapFunnel.west())).placeNearTarget();
        scene.idle(90);

        scene.world().showSection(util.select().position(ballFunnel), Direction.WEST);
        scene.idle(10);
        scene.world().modifyBlockEntity(calibrator, CalibratorBlockEntity.class,
                be -> be.outputHandler().setStackInSlot(0, ItemStack.EMPTY));
        scene.world().createItemEntity(util.vector().centerOf(ballFunnel.east()), util.vector().of(0.05, 0.1, 0), ball);
        scene.overlay().showText(60).attachKeyFrame().text(t.next())
                .pointAt(util.vector().blockSurface(ballFunnel, Direction.EAST)).placeNearTarget();
        scene.idle(70);
    }
}
