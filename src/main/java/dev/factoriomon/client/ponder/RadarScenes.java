package dev.factoriomon.client.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.factoriomon.automation.RadarEnergyStorage;
import dev.factoriomon.data.FmTexts;
import dev.factoriomon.registry.FmComponents;
import dev.factoriomon.registry.FmItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** 1.4.0: how the Pokémon Radar gets its energy and what it is for. */
public final class RadarScenes {
    private RadarScenes() {
    }

    /** The Pasture and the generator stand as in WorkerScenes, the Depot at (1,1,2). */
    public static void radar(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_POKEMON_RADAR;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos generator = util.grid().at(2, 1, 2);
        BlockPos depot = util.grid().at(1, 1, 2);
        Vec3 front = util.vector().blockSurface(generator, Direction.NORTH);
        Vec3 onDepot = util.vector().topOf(depot);
        WorkerScenes.begin(scene, util, texts);
        WorkerScenes.pokemon(scene, "pikachu", 0);
        WorkerScenes.pokemon(scene, "pikachu", 2);
        scene.world().showSection(util.select().position(depot), Direction.EAST);
        scene.idle(10);

        // 1. On the Depot
        scene.overlay().showControls(onDepot, Pointing.DOWN, 40).rightClick().withItem(radar(0));
        scene.idle(10);
        scene.world().createItemOnBeltLike(depot, Direction.UP, radar(0));
        scene.overlay().showText(100).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(onDepot).placeNearTarget();
        sparks(scene, onDepot, 11);
        scene.overlay().showControls(front, Pointing.UP, 70).withItem(AllItems.GOGGLES.asStack());
        scene.overlay().showText(80).text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        sparks(scene, onDepot, 8);
        scene.effects().indicateSuccess(depot);
        scene.world().removeItemsFromBelt(depot);
        scene.overlay().showControls(onDepot, Pointing.DOWN, 40).withItem(radar(RadarEnergyStorage.CAPACITY));
        scene.idle(50);

        // 2. By hand
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(front).placeNearTarget();
        scene.overlay().showControls(util.vector().topOf(generator), Pointing.DOWN, 60).rightClick().withItem(radar(RadarEnergyStorage.CAPACITY / 2));
        scene.idle(100);

        // 3. The map and the beam
        Vec3 wild = new Vec3(0.8, 1, 3.9);
        scene.world().hideSection(util.select().position(depot), Direction.UP);
        scene.idle(15);
        WorkerScenes.pokemon(scene, "mew", wild, 200);
        scene.overlay().showControls(new Vec3(1.2, 2.4, 1), Pointing.RIGHT, 80).rightClick().withItem(radar(RadarEnergyStorage.CAPACITY));
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).independent(20);
        scene.idle(100);
        scene.overlay().showBigLine(PonderPalette.OUTPUT, wild.add(0, 1.1, 0), wild.add(0, 6, 0), 200);
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.OUTPUT).text(texts.text(next[0]++)).pointAt(wild.add(0, 0.8, 0)).placeNearTarget();
        scene.idle(100);
        scene.overlay().showText(90).text(texts.text(next[0]++)).independent(20);
        scene.idle(100);
    }

    /** Only with Create: New Age. The Energiser is reached through its base class: the mod does not need New Age to load. */
    public static void energiser(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_RADAR_ENERGISER;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BlockPos depot = util.grid().at(2, 1, 2);
        BlockPos energiser = util.grid().at(2, 3, 2);
        Selection drive = util.select().fromTo(2, 1, 4, 2, 3, 4).add(util.select().position(2, 3, 3));
        BlockPos generator = util.grid().at(3, 3, 2);
        Selection top = util.select().fromTo(2, 3, 2, 2, 3, 4);
        Vec3 side = util.vector().blockSurface(energiser, Direction.WEST);
        Vec3 onDepot = util.vector().topOf(depot);
        scene.title(texts.id(), texts.titleEn());
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);
        scene.world().showSection(util.select().position(depot), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(drive, Direction.NORTH);
        scene.idle(5);
        scene.world().showSection(util.select().position(energiser), Direction.DOWN);
        scene.world().setKineticSpeed(top, 64);
        scene.world().setKineticSpeed(util.select().position(2, 2, 4), -64);
        scene.world().setKineticSpeed(util.select().position(2, 1, 4), 64);
        scene.idle(15);

        scene.overlay().showControls(onDepot, Pointing.DOWN, 30).rightClick().withItem(radar(0));
        scene.idle(10);
        scene.world().createItemOnBeltLike(depot, Direction.UP, radar(0));
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(onDepot).placeNearTarget();
        charge(scene, util.select().position(energiser), 0, 10);
        scene.overlay().showText(90).text(texts.text(next[0]++)).pointAt(side).placeNearTarget();
        charge(scene, util.select().position(energiser), 10, 15);
        scene.world().showSection(util.select().fromTo(3, 1, 2, 3, 3, 2), Direction.WEST);
        charge(scene, util.select().position(energiser), 15, 20);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(generator, Direction.NORTH)).placeNearTarget();
        sparks(scene, util.vector().blockSurface(generator, Direction.WEST), 2);
        charge(scene, util.select().position(energiser), 12, 20);
        energy(scene, util.select().position(energiser), 0, 0);
        scene.effects().indicateSuccess(depot);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(onDepot).placeNearTarget();
        scene.overlay().showControls(onDepot, Pointing.DOWN, 60).withItem(radar(RadarEnergyStorage.CAPACITY));
        scene.idle(100);
    }

    private static void charge(CreateSceneBuilder scene, Selection energiser, int from, int to) {
        for (int i = from; i < to; i++) {
            energy(scene, energiser, 1 + i, 20);
            scene.idle(10);
        }
    }

    /** What the Energiser draws its light by. */
    private static void energy(CreateSceneBuilder scene, Selection energiser, long charged, long needed) {
        scene.world().modifyBlockEntityNBT(energiser, KineticBlockEntity.class, tag -> {
            tag.putLong("charged", charged);
            tag.putLong("needed", needed);
        });
    }

    private static void sparks(CreateSceneBuilder scene, Vec3 at, int times) {
        for (int i = 0; i < times; i++) {
            scene.effects().emitParticles(at, scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, new Vec3(0, 0.04, 0)), 1.5f, 6);
            scene.idle(10);
        }
    }

    private static ItemStack radar(int energy) {
        ItemStack stack = FmItems.RADAR.asStack();
        stack.set(FmComponents.RADAR_FE.get(), energy);
        return stack;
    }
}
