package dev.factoriomon.client.ponder;

import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.block.tmmachine.TMMachineBlock;
import com.cobblemon.mod.common.block.HealingMachineBlock;
import com.cobblemon.mod.common.block.HeartyGrainsBlock;
import com.cobblemon.mod.common.block.MonitorBlock;
import com.cobblemon.mod.common.block.entity.CampfireBlockEntity;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity.Phase;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.factoriomon.automation.CobbleHarvest;
import dev.factoriomon.data.FmTexts;
import dev.factoriomon.registry.FmFluids;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** 1.1.0: what Create does with the blocks of Cobblemon thanks to this mod; there is no block of ours to ask about it. */
public final class CobblemonScenes {
    private CobblemonScenes() {
    }

    private static CreateSceneBuilder begin(SceneBuilder builder, SceneBuildingUtil util, FmTexts.Scene texts) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(texts.id(), texts.titleEn());
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(10);
        return scene;
    }

    // Crops

    public static void harvest(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_HARVEST;
        int[] next = {0};
        CreateSceneBuilder scene = begin(builder, util, texts);
        scene.world().showSection(util.select().fromTo(3, 1, 0, 4, 2, 2), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(1, 1, 0, 1, 2, 2), Direction.DOWN);
        scene.idle(10);
        ElementLink<WorldSectionElement> machine = scene.world().showIndependentSection(util.select().fromTo(1, 2, 3, 3, 3, 4), Direction.DOWN);
        scene.idle(15);
        BlockPos low = util.grid().at(1, 2, 3);
        BlockPos high = util.grid().at(3, 2, 3);
        scene.overlay().showText(80).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(low, Direction.WEST)).placeNearTarget();
        scene.idle(90);

        // Two ripe rows, then an unripe one
        spin(scene, low, high, -360);
        for (int z = 2; z >= 0; z--) {
            scene.world().moveSection(machine, util.vector().of(0, 0, -1), 20);
            scene.idle(12);
            if (z > 0) {
                BlockPos apricorn = util.grid().at(3, 2, z);
                BlockPos grains = util.grid().at(1, 1, z);
                scene.world().modifyBlock(apricorn, s -> s.setValue(BlockStateProperties.AGE_3, 0), true);
                scene.world().destroyBlock(grains.above());
                scene.world().modifyBlock(grains, s -> s.setValue(HeartyGrainsBlock.Companion.getAGE(), CobbleHarvest.GRAINS_AFTER_HARVEST), false);
            }
            scene.idle(8);
        }
        spin(scene, low, high, 0);
        scene.idle(10);
        scene.world().moveSection(machine, util.vector().of(0, 0, 3), 20);
        scene.idle(25);
        scene.overlay().showText(100).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++))
                .pointAt(util.vector().centerOf(3, 2, 1)).placeNearTarget();
        scene.idle(110);
        scene.overlay().showText(100).colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(util.vector().centerOf(1, 1, 1)).placeNearTarget();
        scene.idle(110);
        Vec3 chest = util.vector().topOf(2, 3, 4);
        scene.overlay().showText(80).attachKeyFrame().text(texts.text(next[0]++)).pointAt(chest).placeNearTarget();
        scene.overlay().showControls(chest, Pointing.DOWN, 60).withItem(new ItemStack(CobblemonItems.RED_APRICORN));
        scene.idle(90);
        Vec3 ground = util.vector().topOf(2, 0, 2);
        scene.overlay().showText(100).text(texts.text(next[0]++)).pointAt(ground).placeNearTarget();
        scene.overlay().showControls(ground, Pointing.DOWN, 45).withItem(new ItemStack(CobblemonItems.ORAN_BERRY));
        scene.idle(50);
        scene.overlay().showControls(ground, Pointing.DOWN, 45).withItem(new ItemStack(CobblemonItems.REVIVAL_HERB));
        scene.idle(60);

        // Tumblestone on a magma block, off the way of the machine
        BlockPos magma = util.grid().at(0, 1, 0);
        BlockPos stone = magma.above();
        scene.world().showSection(util.select().fromTo(magma, stone), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(120).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().centerOf(stone)).placeNearTarget();
        scene.idle(30);
        scene.world().setBlock(stone, CobblemonBlocks.SMALL_BUDDING_TUMBLESTONE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP), true);
        scene.overlay().showControls(util.vector().topOf(stone), Pointing.DOWN, 45).withItem(new ItemStack(CobblemonItems.TUMBLESTONE));
        scene.idle(100);
    }

    private static void spin(CreateSceneBuilder scene, BlockPos low, BlockPos high, float speed) {
        for (BlockPos pos : new BlockPos[]{low, high}) {
            scene.world().modifyBlockEntity(pos, HarvesterBlockEntity.class, be -> be.setAnimatedSpeed(speed));
        }
    }

    // Items

    public static void logistics(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_LOGISTICS;
        int[] next = {0};
        CreateSceneBuilder scene = begin(builder, util, texts);
        BlockPos chest = util.grid().at(4, 2, 2);
        BlockPos arm = util.grid().at(2, 1, 2);
        BlockPos pot = util.grid().at(0, 1, 2);
        BlockPos analyzer = util.grid().at(2, 1, 0);
        ItemStack berry = new ItemStack(CobblemonItems.ORAN_BERRY);
        ItemStack fossil = new ItemStack(CobblemonItems.HELIX_FOSSIL);

        // The chest
        scene.world().showSection(util.select().position(chest), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(chest.above()), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(chest, Direction.WEST)).placeNearTarget();
        scene.world().createItemEntity(util.vector().topOf(chest.above()).add(0, 1, 0), Vec3.ZERO, berry);
        scene.idle(12);
        scene.world().modifyEntities(ItemEntity.class, Entity::discard);
        scene.world().flapFunnel(chest.above(), false);
        scene.idle(90);
        scene.world().showSection(util.select().position(chest.below()), Direction.UP);
        scene.idle(10);
        scene.overlay().showText(70).text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(chest.below(), Direction.WEST)).placeNearTarget();
        scene.idle(80);

        // The arm
        Selection cogs = util.select().fromTo(2, 1, 3, 2, 2, 4);
        scene.world().showSection(cogs.add(util.select().position(arm)), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(2, 1, 3), -32);
        scene.world().setKineticSpeed(util.select().fromTo(2, 1, 4, 2, 2, 4), 32);
        scene.world().setKineticSpeed(util.select().position(arm), 32);
        scene.idle(15);
        scene.overlay().showText(70).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(arm, Direction.WEST)).placeNearTarget();
        scene.world().instructArm(arm, Phase.MOVE_TO_INPUT, ItemStack.EMPTY, 0);
        scene.idle(30);
        scene.world().instructArm(arm, Phase.SEARCH_OUTPUTS, berry, -1);
        scene.idle(50);

        // The pot
        scene.world().modifyBlockEntity(pot, CampfireBlockEntity.class, be -> be.setPotItem(new ItemStack(CobblemonItems.CAMPFIRE_POT_RED)));
        scene.world().showSection(util.select().position(pot), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(110).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().centerOf(pot)).placeNearTarget();
        scene.world().instructArm(arm, Phase.MOVE_TO_OUTPUT, berry, 0);
        scene.idle(30);
        scene.world().instructArm(arm, Phase.SEARCH_INPUTS, ItemStack.EMPTY, -1);
        scene.idle(90);

        // The analyzer
        scene.world().showSection(util.select().position(analyzer), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(80).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().centerOf(analyzer)).placeNearTarget();
        scene.world().instructArm(arm, Phase.MOVE_TO_INPUT, ItemStack.EMPTY, 0);
        scene.idle(30);
        scene.world().instructArm(arm, Phase.MOVE_TO_OUTPUT, fossil, 1);
        scene.idle(30);
        scene.world().instructArm(arm, Phase.SEARCH_INPUTS, ItemStack.EMPTY, -1);
        scene.idle(40);
    }

    // Machines

    /** The TM Machine at (1,1,2) with a lever, a funnel and a Display Link; the arm at (3,1,2) takes from a depot. */
    public static void tmMachine(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_TM_MACHINE;
        int[] next = {0};
        CreateSceneBuilder scene = begin(builder, util, texts);
        BlockPos machine = util.grid().at(1, 1, 2);
        BlockPos lever = util.grid().at(1, 1, 3);
        BlockPos arm = util.grid().at(3, 1, 2);
        BlockPos depot = util.grid().at(3, 1, 0);
        BlockPos funnel = util.grid().at(1, 1, 1);
        BlockPos link = util.grid().at(0, 1, 2);
        ItemStack blank = new ItemStack(CobblemonItems.BLANK_TM);
        Vec3 top = util.vector().topOf(machine);

        scene.world().showSection(util.select().position(machine), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(80).attachKeyFrame().text(texts.text(next[0]++)).pointAt(top).placeNearTarget();
        scene.overlay().showControls(top, Pointing.DOWN, 50).rightClick();
        scene.idle(90);
        scene.world().showSection(util.select().position(lever), Direction.NORTH);
        scene.idle(10);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.effects().indicateRedstone(lever);
        scene.overlay().showText(110).attachKeyFrame().colored(PonderPalette.RED).text(texts.text(next[0]++)).pointAt(util.vector().centerOf(lever)).placeNearTarget();
        scene.idle(120);

        // The arm
        Selection cogs = util.select().fromTo(3, 1, 3, 3, 2, 4);
        scene.world().showSection(cogs.add(util.select().position(arm)), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(3, 1, 3), -32);
        scene.world().setKineticSpeed(util.select().fromTo(3, 1, 4, 3, 2, 4), 32);
        scene.world().setKineticSpeed(util.select().position(arm), 32);
        scene.world().showSection(util.select().position(depot), Direction.DOWN);
        scene.idle(10);
        scene.world().createItemOnBeltLike(depot, Direction.UP, blank);
        scene.idle(10);
        scene.overlay().showText(110).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().blockSurface(arm, Direction.WEST)).independent(20);
        scene.world().instructArm(arm, Phase.MOVE_TO_INPUT, ItemStack.EMPTY, 0);
        scene.idle(25);
        scene.world().removeItemsFromBelt(depot);
        scene.world().instructArm(arm, Phase.SEARCH_OUTPUTS, blank, -1);
        scene.idle(20);
        scene.world().instructArm(arm, Phase.MOVE_TO_OUTPUT, blank, 0);
        scene.idle(25);
        scene.world().instructArm(arm, Phase.SEARCH_INPUTS, ItemStack.EMPTY, -1);
        tm(scene, machine, false, true, false);
        scene.idle(60);

        // Out
        tm(scene, machine, true, false, true);
        scene.effects().indicateSuccess(machine);
        scene.world().showSection(util.select().position(funnel), Direction.SOUTH);
        scene.idle(10);
        scene.overlay().showText(80).attachKeyFrame().colored(PonderPalette.GREEN).text(texts.text(next[0]++)).pointAt(util.vector().centerOf(funnel)).placeNearTarget();
        scene.idle(10);
        scene.world().flapFunnel(funnel, true);
        tm(scene, machine, true, false, false);
        scene.world().createItemEntity(util.vector().centerOf(funnel).add(0, -.2, -.3), Vec3.ZERO, new ItemStack(CobblemonItems.TECHNICAL_MACHINE));
        scene.idle(80);

        scene.world().showSection(util.select().position(link), Direction.EAST);
        scene.idle(10);
        scene.world().flashDisplayLink(link);
        scene.overlay().showText(80).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().centerOf(link)).placeNearTarget();
        scene.idle(90);
    }

    private static void tm(CreateSceneBuilder scene, BlockPos machine, boolean empty, boolean active, boolean dispensed) {
        scene.world().modifyBlock(machine, s -> s.setValue(TMMachineBlock.Companion.getEMPTY(), empty)
                .setValue(TMMachineBlock.Companion.getACTIVE(), active).setValue(TMMachineBlock.Companion.getDISPENSED(), dispensed), false);
    }

    public static void machines(SceneBuilder builder, SceneBuildingUtil util) {
        FmTexts.Scene texts = FmTexts.PONDER_MACHINES;
        int[] next = {0};
        CreateSceneBuilder scene = begin(builder, util, texts);
        BlockPos basin = util.grid().at(4, 1, 4);
        BlockPos tank = util.grid().at(3, 1, 2);
        BlockPos monitor = util.grid().at(2, 2, 2);
        BlockPos healer = util.grid().at(0, 1, 2);

        // Slurry
        scene.world().showSection(util.select().position(basin), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(100).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().topOf(basin)).placeNearTarget();
        scene.overlay().showControls(util.vector().topOf(basin), Pointing.DOWN, 35).withItem(new ItemStack(CobblemonItems.ORAN_BERRY));
        scene.idle(45);
        scene.world().modifyBlockEntity(basin, BasinBlockEntity.class,
                be -> be.inputTank.getPrimaryHandler().fill(new FluidStack(FmFluids.ORGANIC_SLURRY.get(), 1000), FluidAction.EXECUTE));
        scene.overlay().showControls(util.vector().topOf(basin), Pointing.DOWN, 40).withItem(new ItemStack(Items.BONE_MEAL));
        scene.idle(65);

        // The tank
        scene.world().showSection(util.select().fromTo(2, 1, 2, 3, 2, 2), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(4, 1, 2, 4, 1, 3), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(4, 1, 3), 32);
        scene.idle(10);
        Vec3 tankFront = util.vector().blockSurface(tank, Direction.NORTH);
        scene.overlay().showText(110).attachKeyFrame().text(texts.text(next[0]++)).pointAt(tankFront).placeNearTarget();
        scene.idle(120);
        scene.overlay().showText(90).colored(PonderPalette.FAST).text(texts.text(next[0]++)).pointAt(tankFront).placeNearTarget();
        MonitorBlock.MonitorScreen[] screens = {MonitorBlock.MonitorScreen.BLUE_PROGRESS_1, MonitorBlock.MonitorScreen.BLUE_PROGRESS_3,
                MonitorBlock.MonitorScreen.BLUE_PROGRESS_5, MonitorBlock.MonitorScreen.BLUE_PROGRESS_7, MonitorBlock.MonitorScreen.GREEN_PROGRESS_9};
        for (MonitorBlock.MonitorScreen screen : screens) {
            scene.world().setBlock(monitor, CobblemonBlocks.MONITOR.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(MonitorBlock.Companion.getSCREEN(), screen), false);
            scene.idle(15);
        }
        scene.effects().indicateSuccess(tank);
        scene.idle(25);

        // The Healing Machine
        scene.world().showSection(util.select().position(healer), Direction.DOWN);
        scene.idle(10);
        Vec3 healerTop = util.vector().topOf(healer);
        scene.overlay().showText(120).attachKeyFrame().text(texts.text(next[0]++)).pointAt(healerTop).placeNearTarget();
        for (int charge = 1; charge <= HealingMachineBlock.MAX_CHARGE_LEVEL; charge++) {
            int level = charge;
            scene.world().modifyBlock(healer, s -> s.setValue(HealingMachineBlock.Companion.getCHARGE_LEVEL(), level), false);
            scene.idle(12);
        }
        scene.idle(130 - 12 * HealingMachineBlock.MAX_CHARGE_LEVEL);
        BlockPos link = healer.south();
        scene.world().showSection(util.select().position(link), Direction.NORTH);
        scene.idle(10);
        scene.overlay().showText(90).attachKeyFrame().text(texts.text(next[0]++)).pointAt(util.vector().centerOf(link)).placeNearTarget();
        scene.world().flashDisplayLink(link);
        scene.idle(100);
    }
}
