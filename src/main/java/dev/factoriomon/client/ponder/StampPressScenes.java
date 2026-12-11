package dev.factoriomon.client.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.factoriomon.content.stamp.StampPressBlock;
import dev.factoriomon.content.stamp.StampPressBlockEntity;
import dev.factoriomon.data.FmTexts;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * 0.6.0: one scene for the Stamp Press (and the Ball Stamp). Schematic {@code ponder/stamp_press.nbt}: Depot at
 * (2,1,2), a plain Mechanical Press at (2,3,2) facing north, shaft (2,3,3), creative motor (2,3,4) on a casing pillar.
 * The stroke is driven like Create 6.0.10's {@code ProcessingScenes.pressing}: {@code PressingBehaviour.start(BELT)},
 * 30 ticks, particles, then the item on the Depot is swapped. Ponder levels are not Flywheel-visualised, so the head
 * is drawn by {@code StampPressRenderer}.
 */
public final class StampPressScenes {
    private StampPressScenes() {
    }

    public static void stampPress(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_STAMP_PRESS;
        int[] next = {0};
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(texts.id(), texts.titleEn());
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos depot = util.grid().at(2, 1, 2);
        BlockPos press = util.grid().at(2, 3, 2);
        Selection pressSel = util.select().position(press);
        Selection drive = util.select().fromTo(2, 1, 4, 2, 3, 4).add(util.select().position(2, 3, 3));
        Selection kinetic = pressSel.add(util.select().fromTo(2, 3, 3, 2, 3, 4));

        scene.world().showSection(util.select().position(depot), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(drive, Direction.NORTH);
        scene.idle(5);
        scene.world().showSection(pressSel, Direction.DOWN);
        scene.world().setKineticSpeed(kinetic, 32);
        scene.idle(20);

        // 1. Mechanical Press + Ball Stamp = Stamp Press
        Vec3 pressSide = util.vector().blockSurface(press, Direction.WEST);
        scene.overlay().showText(70).attachKeyFrame().text(texts.text(next[0]++))
                .pointAt(pressSide).placeNearTarget();
        scene.idle(30);
        scene.overlay().showControls(pressSide, Pointing.LEFT, 40).rightClick().withItem(FmItems.BALL_STAMP.asStack());
        scene.idle(10);
        scene.world().setBlock(press, FmBlocks.STAMP_PRESS.getDefaultState()
                .setValue(StampPressBlock.HORIZONTAL_FACING, Direction.NORTH), true);
        scene.world().setKineticSpeed(pressSel, 32);
        scene.effects().indicateSuccess(press);
        scene.idle(40);
        scene.overlay().showText(60).text(texts.text(next[0]++))
                .pointAt(pressSide).placeNearTarget();
        scene.idle(70);

        // 2. A copper ingot on the Depot becomes a stamped copper blank
        scene.overlay().showText(60).attachKeyFrame().text(texts.text(next[0]++))
                .pointAt(util.vector().topOf(depot)).placeNearTarget();
        scene.idle(30);
        stroke(scene, util, depot, press, new ItemStack(Items.COPPER_INGOT), FmItems.STAMPED_BLANKS.get(FmItems.Tier.COPPER).asStack());
        scene.overlay().showText(70).colored(PonderPalette.GREEN).text(texts.text(next[0]++))
                .pointAt(util.vector().topOf(depot)).placeNearTarget();
        scene.idle(80);

        // 3. Sheets of the higher tiers
        scene.world().removeItemsFromBelt(depot);
        scene.overlay().showText(80).attachKeyFrame().text(texts.text(next[0]++))
                .pointAt(util.vector().topOf(depot)).placeNearTarget();
        scene.idle(20);
        stroke(scene, util, depot, press, AllItems.IRON_SHEET.asStack(), FmItems.STAMPED_BLANKS.get(FmItems.Tier.IRON).asStack());
        scene.idle(40);

        // 4. Only stamping
        scene.overlay().showText(80).attachKeyFrame().colored(PonderPalette.RED).text(texts.text(next[0]++))
                .pointAt(util.vector().blockSurface(press, Direction.WEST)).placeNearTarget();
        scene.idle(90);
    }

    /** One press stroke over the Depot, timed like Create's pressing scene. */
    private static void stroke(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos depot, BlockPos press,
                               ItemStack input, ItemStack output) {
        scene.world().createItemOnBeltLike(depot, Direction.NORTH, input);
        scene.overlay().showControls(util.vector().topOf(depot), Pointing.DOWN, 30).withItem(input);
        scene.idle(10);
        scene.world().modifyBlockEntity(press, StampPressBlockEntity.class,
                be -> be.getPressingBehaviour().start(PressingBehaviour.Mode.BELT));
        scene.idle(30);
        Vec3 surface = util.vector().topOf(depot);
        scene.world().modifyBlockEntity(press, StampPressBlockEntity.class,
                be -> be.getPressingBehaviour().makePressingParticleEffect(surface, input));
        scene.world().removeItemsFromBelt(depot);
        scene.world().createItemOnBeltLike(depot, Direction.UP, output);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(depot), Pointing.DOWN, 40).withItem(output);
        scene.idle(20);
    }
}
