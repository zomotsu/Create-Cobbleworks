package dev.factoriomon.client.ponder;

import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.block.MonitorBlock;
import com.cobblemon.mod.common.entity.PoseType;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.Species;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.factoriomon.content.worker.PokeTreadmillBlock;
import dev.factoriomon.content.worker.PokeHearthBlock;
import dev.factoriomon.content.worker.WorkStation;
import dev.factoriomon.content.worker.WorkerMath;
import dev.factoriomon.content.worker.WorkerTankBlockEntity;
import dev.factoriomon.data.FmTexts;
import dev.factoriomon.registry.FmBlocks;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * 1.1.0: the blocks Pokémon work at. In all schematics the Pasture is at (3,1,2) and the block at (2,1,2);
 * the Pokémon stand in front of them.
 */
public final class WorkerScenes {
    private static final Vec3[] PLACES = {new Vec3(3.5, 1, 1), new Vec3(1.9, 1, 0.8), new Vec3(4.3, 1, 0.5), new Vec3(2.7, 1, 0.3)};

    private WorkerScenes() {
    }

    public static void dynamo(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_POKE_DYNAMO;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos dynamo = util.grid().at(2, 1, 2);
        Selection kinetic = util.select().fromTo(0, 1, 2, 2, 1, 2);
        begin(scene, util, texts);
        scene.world().showSection(util.select().fromTo(0, 1, 2, 1, 1, 2), Direction.EAST);
        scene.idle(10);
        Vec3 front = util.vector().blockSurface(dynamo, Direction.NORTH);
        Vec3 top = util.vector().topOf(dynamo);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.idle(100);

        // 1. A worker turns the shaft
        pokemon(scene, "machop", 0);
        scene.idle(10);
        scene.world().setKineticSpeed(kinetic, WorkerMath.RPM);
        scene.effects().indicateSuccess(dynamo);
        scene.overlay().showText(100).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(PLACES[0].add(0, 0.6, 0)).placeNearTarget();
        scene.idle(110);
        scene.overlay().showText(90).text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(util.grid().at(0, 1, 2), Direction.NORTH)).placeNearTarget();
        scene.idle(100);

        // 2. Berries
        scene.overlay().showText(100).attachKeyFrame().text(texts.text(next[0]++)).pointAt(top).placeNearTarget();
        scene.idle(10);
        scene.overlay().showControls(top, Pointing.DOWN, 50).rightClick().withItem(new ItemStack(CobblemonItems.ORAN_BERRY));
        scene.idle(100);
        scene.overlay().showText(90).text(texts.text(next[0]++)).pointAt(top).placeNearTarget();
        scene.idle(10);
        scene.overlay().showControls(top, Pointing.DOWN, 50).rightClick().withItem(new ItemStack(CobblemonItems.CHERI_BERRY));
        scene.idle(90);

        // 3. A full crew
        for (int i = 1; i < PLACES.length; i++) {
            pokemon(scene, "machop", i);
            scene.idle(5);
        }
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(PLACES[3].add(0, 0.6, 0)).placeNearTarget();
        scene.idle(100);

        // 4. Direction and redstone
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(top).placeNearTarget();
        scene.idle(40);
        scene.world().setKineticSpeed(kinetic, -WorkerMath.RPM);
        scene.idle(60);
        scene.overlay().showText(70).colored(PonderPalette.RED).text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.effects().indicateRedstone(dynamo);
        scene.world().setKineticSpeed(kinetic, 0);
        scene.idle(80);
    }

    public static void treadmill(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_POKE_TREADMILL;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos rear = util.grid().at(2, 1, 2);
        Selection kinetic = util.select().fromTo(2, 1, 0, 2, 1, 2);
        scene.title(texts.id(), texts.titleEn());
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(3, 1, 2, 3, 2, 2), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(1, 1, 2, 2, 1, 2), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(2, 1, 0, 2, 1, 1), Direction.SOUTH);
        scene.idle(10);
        Vec3 shaft = util.vector().blockSurface(rear, Direction.NORTH);
        Vec3 belt = new Vec3(2, 1 + PokeTreadmillBlock.BELT, 2.5);
        scene.overlay().showText(100).attachKeyFrame().text(texts.text(next[0]++)).pointAt(shaft).placeNearTarget();
        scene.idle(110);

        // 1. The runner
        ElementLink<EntityElement> runner = pokemon(scene, "jolteon", belt, 90);
        stride(scene, runner, WorkStation.RUN);
        scene.world().setKineticSpeed(kinetic, -WorkerMath.RPM);
        scene.effects().indicateSuccess(rear);
        scene.idle(10);
        scene.overlay().showText(100).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(belt.add(0, 0.5, 0)).placeNearTarget();
        scene.idle(110);
        scene.overlay().showText(90).text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(util.grid().at(2, 1, 1), Direction.WEST)).placeNearTarget();
        scene.idle(100);

        // 2. Berries
        stride(scene, runner, WorkStation.WALK);
        scene.overlay().showText(100).attachKeyFrame().text(texts.text(next[0]++)).pointAt(belt).placeNearTarget();
        scene.idle(60);
        scene.overlay().showControls(util.vector().topOf(1, 1, 2), Pointing.DOWN, 40).rightClick().withItem(new ItemStack(CobblemonItems.ORAN_BERRY));
        scene.idle(10);
        stride(scene, runner, WorkStation.RUN);
        scene.idle(50);

        // 3. Redstone
        scene.overlay().showText(70).attachKeyFrame().colored(PonderPalette.RED).text(texts.text(next[0]++)).pointAt(shaft).placeNearTarget();
        scene.effects().indicateRedstone(rear);
        scene.world().setKineticSpeed(kinetic, 0);
        stride(scene, runner, 0);
        scene.idle(80);
    }

    private static void stride(CreateSceneBuilder scene, ElementLink<EntityElement> runner, float stride) {
        scene.world().modifyEntity(runner, entity -> {
            ((WorkStation.Worker) entity).factoriomon$stride(stride, Long.MAX_VALUE);
            entity.getEntityData().set(PokemonEntity.Companion.getPOSE_TYPE(), stride == 0 ? PoseType.STAND : PoseType.WALK);
        });
    }

    public static void hearth(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_POKE_HEARTH;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos hearth = util.grid().at(2, 1, 2);
        BlockPos above = hearth.above();
        begin(scene, util, texts);
        scene.world().showSection(util.select().position(above), Direction.DOWN);
        scene.idle(10);
        Vec3 front = util.vector().blockSurface(hearth, Direction.NORTH);
        Vec3 heated = util.vector().blockSurface(above, Direction.WEST);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.idle(100);
        scene.overlay().showText(100).text(texts.text(next[0]++)).pointAt(heated).placeNearTarget();
        scene.idle(35);
        scene.world().setBlock(above, FmBlocks.APOTHECARY_VAT.getDefaultState(), true);
        scene.idle(35);
        scene.world().setBlock(above, AllBlocks.FLUID_TANK.getDefaultState(), true);
        scene.idle(40);

        // Embers, fire, blue fire
        pokemon(scene, "charmander", 0);
        scene.idle(10);
        scene.world().setBlock(hearth, heat(HeatLevel.SMOULDERING), false);
        scene.overlay().showText(80).attachKeyFrame().text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.idle(90);
        pokemon(scene, "charmander", 1);
        pokemon(scene, "charmander", 3);
        scene.idle(10);
        scene.world().setBlock(hearth, heat(HeatLevel.KINDLED), false);
        scene.effects().indicateSuccess(hearth);
        scene.overlay().showText(90).colored(PonderPalette.FAST).text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.idle(100);
        scene.overlay().showText(100).attachKeyFrame().text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.idle(30);
        scene.overlay().showControls(front, Pointing.RIGHT, 60).rightClick().withItem(AllBlocks.BLAZE_BURNER.asStack());
        scene.idle(10);
        scene.world().setBlock(hearth, burnerHeat(HeatLevel.KINDLED), false);
        scene.idle(70);
        pokemon(scene, "charmander", 2);
        scene.idle(10);
        scene.world().setBlock(hearth, burnerHeat(HeatLevel.SEETHING), false);
        scene.overlay().showText(110).colored(PonderPalette.BLUE).text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.idle(120);

        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.idle(10);
        scene.overlay().showControls(front, Pointing.RIGHT, 50).rightClick().withItem(new ItemStack(CobblemonItems.ORAN_BERRY));
        scene.idle(90);
        scene.overlay().showText(70).colored(PonderPalette.RED).text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.effects().indicateRedstone(hearth);
        scene.world().setBlock(hearth, burnerHeat(HeatLevel.NONE), false);
        scene.idle(80);
    }

    /** Heat pipes of Create: New Age at (2..1,2,2), its Stirling Engine at (1,3,2) and a fan at (0,3,2). */
    public static void hearthPipes(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_POKE_HEARTH_PIPES;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos hearth = util.grid().at(2, 1, 2);
        BlockPos pipe = hearth.above();
        BlockPos engine = util.grid().at(1, 3, 2);
        Selection kinetic = util.select().fromTo(0, 3, 2, 1, 3, 2);
        begin(scene, util, texts);
        scene.world().showSection(util.select().position(pipe), Direction.DOWN);
        scene.idle(10);
        Vec3 front = util.vector().blockSurface(hearth, Direction.NORTH);
        Vec3 piped = util.vector().centerOf(pipe);
        scene.overlay().showText(100).attachKeyFrame().text(texts.text(next[0]++)).pointAt(piped).placeNearTarget();
        scene.idle(110);

        // Warm, hot, blue
        pokemon(scene, "charmander", 0);
        pokemon(scene, "charmander", 1);
        scene.idle(10);
        scene.world().setBlock(hearth, heat(HeatLevel.KINDLED), false);
        scene.overlay().showText(100).attachKeyFrame().text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.idle(110);
        scene.overlay().showControls(front, Pointing.RIGHT, 50).rightClick().withItem(AllBlocks.BLAZE_BURNER.asStack());
        scene.idle(10);
        scene.world().setBlock(hearth, burnerHeat(HeatLevel.KINDLED), false);
        scene.effects().indicateSuccess(pipe);
        scene.idle(50);
        scene.overlay().showText(80).attachKeyFrame().colored(PonderPalette.FAST).text(texts.text(next[0]++)).pointAt(piped).placeNearTarget();
        scene.idle(90);
        pokemon(scene, "charmander", 2);
        pokemon(scene, "charmander", 3);
        scene.idle(10);
        scene.world().setBlock(hearth, burnerHeat(HeatLevel.SEETHING), false);
        scene.overlay().showText(80).colored(PonderPalette.BLUE).text(texts.text(next[0]++)).pointAt(piped).placeNearTarget();
        scene.idle(90);

        // The engine
        scene.world().showSection(util.select().position(pipe.west()), Direction.EAST);
        scene.idle(10);
        scene.world().showSection(kinetic, Direction.DOWN);
        scene.idle(15);
        Vec3 engineFront = util.vector().blockSurface(engine, Direction.NORTH);
        scene.overlay().showText(100).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().centerOf(pipe.west())).placeNearTarget();
        scene.idle(110);
        scene.world().setKineticSpeed(kinetic, 16);
        scene.effects().indicateSuccess(engine);
        scene.overlay().showText(120).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(engineFront).placeNearTarget();
        scene.idle(130);
    }

    public static void water(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_POKE_WATER;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos spring = util.grid().at(2, 1, 2);
        BlockPos freezer = util.grid().at(4, 1, 2);
        begin(scene, util, texts);
        Vec3 springFront = util.vector().blockSurface(spring, Direction.NORTH);
        Vec3 freezerFront = util.vector().blockSurface(freezer, Direction.NORTH);

        // The spring
        pokemon(scene, "squirtle", 1);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(springFront).placeNearTarget();
        fill(scene, spring, 80);
        scene.idle(20);
        scene.world().showSection(util.select().position(spring.above()), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.BLUE).text(texts.text(next[0]++))
                .pointAt(util.vector().blockSurface(spring.above(), Direction.WEST)).placeNearTarget();
        for (int i = 0; i < 16; i++) {
            scene.world().modifyBlockEntity(spring.above(), FluidTankBlockEntity.class,
                    be -> be.getTankInventory().fill(new FluidStack(Fluids.WATER, 400), FluidAction.EXECUTE));
            scene.idle(5);
        }
        scene.idle(20);

        // The freezer
        scene.world().showSection(util.select().position(freezer), Direction.DOWN);
        scene.idle(10);
        scene.world().modifyBlockEntity(freezer, WorkerTankBlockEntity.class, be -> be.tank().fill(new FluidStack(Fluids.WATER, 4000), FluidAction.EXECUTE));
        pokemon(scene, "vanillite", 2);
        scene.overlay().showText(100).attachKeyFrame().text(texts.text(next[0]++)).pointAt(freezerFront).placeNearTarget();
        for (int i = 0; i < 2; i++) {
            scene.idle(50);
            scene.world().modifyBlockEntity(freezer, WorkerTankBlockEntity.class, be -> be.tank().drain(1000, FluidAction.EXECUTE));
        }
        scene.idle(10);
        scene.overlay().showText(70).colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(freezerFront).placeNearTarget();
        scene.idle(10);
        scene.overlay().showControls(freezerFront, Pointing.RIGHT, 50).rightClick().withItem(new ItemStack(Items.ICE));
        scene.idle(70);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(springFront).placeNearTarget();
        scene.idle(100);
    }

    /** The generator beside a Restoration Tank at (1,1,2) with its monitor at (0,2,2). */
    public static void generator(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_POKE_GENERATOR;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos generator = util.grid().at(2, 1, 2);
        BlockPos tank = util.grid().at(1, 1, 2);
        BlockPos monitor = util.grid().at(0, 2, 2);
        begin(scene, util, texts);
        Vec3 front = util.vector().blockSurface(generator, Direction.NORTH);
        Vec3 tankFront = util.vector().blockSurface(tank, Direction.NORTH);

        pokemon(scene, "pikachu", 0);
        pokemon(scene, "pikachu", 2);
        scene.idle(10);
        scene.effects().indicateSuccess(generator);
        scene.overlay().showText(100).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.idle(110);
        scene.overlay().showText(90).text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.idle(100);

        // A fossil comes back to life
        scene.world().showSection(util.select().fromTo(0, 1, 2, 1, 2, 2), Direction.EAST);
        scene.idle(10);
        scene.overlay().showText(110).attachKeyFrame().colored(PonderPalette.FAST).text(texts.text(next[0]++)).pointAt(tankFront).placeNearTarget();
        for (MonitorBlock.MonitorScreen screen : new MonitorBlock.MonitorScreen[]{MonitorBlock.MonitorScreen.BLUE_PROGRESS_1,
                MonitorBlock.MonitorScreen.BLUE_PROGRESS_3, MonitorBlock.MonitorScreen.BLUE_PROGRESS_5,
                MonitorBlock.MonitorScreen.BLUE_PROGRESS_7, MonitorBlock.MonitorScreen.GREEN_PROGRESS_9}) {
            scene.world().setBlock(monitor, CobblemonBlocks.MONITOR.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(MonitorBlock.Companion.getSCREEN(), screen), false);
            scene.idle(20);
        }
        scene.effects().indicateSuccess(tank);
        scene.idle(25);
        scene.overlay().showText(90).text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.idle(100);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.overlay().showControls(util.vector().topOf(generator), Pointing.DOWN, 50).rightClick().withItem(new ItemStack(CobblemonItems.ORAN_BERRY));
        scene.idle(100);
    }

    /** A 6x6 plate: the Pasture at (4,1,2), hearth and boiler on its right hand (3,1..5,2), spring on its left (5,1,2). */
    public static void farm(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_POKE_FARM;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos hearth = util.grid().at(3, 1, 2);
        BlockPos spring = util.grid().at(5, 1, 2);
        BlockPos boiler = util.grid().at(3, 2, 2);
        BlockPos engine = util.grid().at(2, 4, 2);
        Selection shafts = util.select().fromTo(0, 4, 2, 0, 4, 3);
        scene.title(texts.id(), texts.titleEn());
        scene.configureBasePlate(0, 0, 6);
        scene.scaleSceneView(0.75f);
        scene.setSceneOffsetY(-0.5f);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(4, 1, 2, 4, 2, 2), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(hearth), Direction.EAST);
        scene.world().showSection(util.select().position(spring), Direction.WEST);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(3, 2, 2, 3, 5, 2), Direction.DOWN);
        scene.idle(10);
        Vec3 hearthFront = util.vector().blockSurface(hearth, Direction.NORTH);
        Vec3 springFront = util.vector().blockSurface(spring, Direction.NORTH);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(util.grid().at(4, 1, 2), Direction.NORTH)).placeNearTarget();
        scene.idle(100);

        // Berries
        scene.world().showSection(util.select().position(3, 1, 1).add(util.select().position(5, 1, 1)), Direction.SOUTH);
        scene.idle(10);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(util.grid().at(3, 1, 1), Direction.NORTH)).placeNearTarget();
        scene.overlay().showControls(util.vector().centerOf(3, 1, 0), Pointing.DOWN, 60).withItem(new ItemStack(CobblemonItems.ORAN_BERRY));
        scene.idle(100);

        // Water
        pokemon(scene, "squirtle", new Vec3(4.4, 1, 0.5), 190);
        fill(scene, spring, 40);
        scene.world().showSection(util.select().fromTo(4, 3, 2, 5, 3, 2).add(util.select().position(5, 2, 2)), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(5, 1, 3, 5, 2, 3), Direction.NORTH);
        scene.world().setKineticSpeed(util.select().fromTo(5, 1, 3, 5, 2, 3), 32);
        scene.world().setKineticSpeed(util.select().position(5, 2, 2), -32);
        scene.idle(10);
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.BLUE).text(texts.text(next[0]++)).pointAt(springFront).placeNearTarget();
        for (int i = 0; i < 16; i++) {
            scene.world().modifyBlockEntity(boiler, FluidTankBlockEntity.class,
                    be -> be.getTankInventory().fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE));
            scene.idle(5);
        }
        scene.idle(20);

        // Fire
        pokemon(scene, "charmander", new Vec3(2.4, 1, 0.9), 165);
        pokemon(scene, "charmander", new Vec3(1.5, 1, 1.6), 150);
        pokemon(scene, "charmander", new Vec3(1.4, 1, 0.4), 160);
        scene.idle(10);
        scene.world().setBlock(hearth, burnerHeat(HeatLevel.KINDLED), false);
        scene.effects().indicateSuccess(hearth);
        scene.overlay().showText(100).attachKeyFrame().colored(PonderPalette.FAST).text(texts.text(next[0]++)).pointAt(hearthFront).placeNearTarget();
        scene.idle(110);
        scene.overlay().showText(120).text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(boiler.above(), Direction.WEST)).placeNearTarget();
        scene.idle(130);
        scene.world().showSection(util.select().position(engine), Direction.EAST);
        scene.world().showSection(shafts, Direction.EAST);
        scene.idle(10);
        scene.world().setKineticSpeed(shafts, 64);
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(engine, Direction.WEST)).placeNearTarget();
        scene.idle(100);
    }

    /** A train of one bogey on tracks along x; it drives two blocks towards +x. */
    public static void conductor(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_TRAIN_CONDUCTOR;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(texts.id(), texts.titleEn());
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(.75f);
        scene.setSceneOffsetY(-1.5f);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(10);
        BlockPos bogey = util.grid().at(2, 2, 3);
        BlockPos seat = util.grid().at(2, 4, 3);
        BlockPos controls = util.grid().at(3, 4, 3);
        scene.world().showSection(util.select().fromTo(0, 1, 3, 6, 1, 3), Direction.DOWN);
        scene.idle(10);
        ElementLink<WorldSectionElement> train = scene.world().showIndependentSection(util.select().fromTo(1, 2, 3, 3, 4, 3), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(controls, Direction.WEST)).placeNearTarget();
        scene.idle(90);

        Vec3 place = new Vec3(2.5, 4.45, 3.5);
        ElementLink<EntityElement> pikachu = pokemon(scene, "pikachu", place, 270);
        scene.effects().indicateSuccess(seat);
        scene.overlay().showControls(util.vector().topOf(seat).add(0, .6, 0), Pointing.DOWN, 70).rightClick().withItem(new ItemStack(Items.LEAD));
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(seat, Direction.WEST)).placeNearTarget();
        scene.idle(100);

        scene.overlay().showControls(util.vector().topOf(seat).add(0, .6, 0), Pointing.DOWN, 50).rightClick().withItem(AllItems.SCHEDULE.asStack());
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(seat, Direction.WEST)).placeNearTarget();
        scene.idle(60);
        int ticks = 40;
        scene.world().moveSection(train, util.vector().of(2, 0, 0), ticks);
        scene.world().animateBogey(bogey, -2, ticks);
        for (int i = 1; i <= ticks; i++) {
            double x = place.x + 2d * i / ticks;
            scene.world().modifyEntity(pikachu, entity -> {
                entity.xo = entity.getX();
                entity.xOld = entity.getX();
                entity.setPosRaw(x, place.y, place.z);
            });
            scene.idle(1);
        }
        scene.world().modifyEntity(pikachu, entity -> entity.xo = entity.xOld = entity.getX());
        scene.idle(15);
        scene.overlay().showText(110).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(place.add(2, .4, 0)).placeNearTarget();
        scene.idle(120);
    }

    private static void fill(CreateSceneBuilder scene, BlockPos pos, int ticks) {
        for (int i = 0; i < ticks; i += 5) {
            scene.world().modifyBlockEntity(pos, WorkerTankBlockEntity.class,
                    be -> be.tank().fill(new FluidStack(Fluids.WATER, WorkerTankBlockEntity.CAPACITY * 5 / ticks), FluidAction.EXECUTE));
            scene.idle(5);
        }
    }

    private static void begin(CreateSceneBuilder scene, SceneBuildingUtil util, FmTexts.Scene texts) {
        scene.title(texts.id(), texts.titleEn());
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(3, 1, 2, 3, 2, 2), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(2, 1, 2), Direction.DOWN);
        scene.idle(10);
    }

    private static BlockState heat(HeatLevel level) {
        return FmBlocks.POKE_HEARTH.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, level);
    }

    private static BlockState burnerHeat(HeatLevel level) {
        return heat(level).setValue(PokeHearthBlock.BURNER, true);
    }

    private static void pokemon(CreateSceneBuilder scene, String name, int place) {
        pokemon(scene, name, PLACES[place], 150 + place * 15);
    }

    /** A Pokémon that only stands there, looking at the viewer. */
    private static ElementLink<EntityElement> pokemon(CreateSceneBuilder scene, String name, Vec3 pos, float yaw) {
        return scene.world().createEntity(level -> {
            Pokemon pokemon = new Pokemon();
            Species species = PokemonSpecies.getByName(name);
            if (species != null) {
                pokemon.setSpecies(species);
            }
            PokemonEntity entity = new PokemonEntity(level, pokemon, CobblemonEntities.POKEMON);
            entity.setPosRaw(pos.x, pos.y, pos.z);
            entity.xo = pos.x;
            entity.yo = pos.y;
            entity.zo = pos.z;
            entity.setYRot(yaw);
            entity.yRotO = yaw;
            entity.setYBodyRot(yaw);
            entity.yBodyRotO = yaw;
            entity.setYHeadRot(yaw);
            entity.yHeadRotO = yaw;
            entity.setNoGravity(true);
            return entity;
        });
    }
}
