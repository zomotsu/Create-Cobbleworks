package dev.factoriomon.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * 0.6.0: the Stamp Press. A real one over a Depot stamps a copper ingot into the stamped copper blank and leaves an iron
 * ingot alone (a Mechanical Press would flatten it into a sheet); a ball stamp applied by hand to a placed Mechanical
 * Press turns it into a Stamp Press facing the same way and is used up.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class StampPressGameTests {
    private StampPressGameTests() {
    }

    @GameTest(template = "field", timeoutTicks = 400)
    public static void stampPressOverDepotStampsOnlyItsRecipes(GameTestHelper h) {
        BlockPos copper = new BlockPos(3, 1, 6), iron = new BlockPos(8, 1, 6);
        for (BlockPos depot : new BlockPos[]{copper, iron}) {
            h.setBlock(depot, AllBlocks.DEPOT.getDefaultState());
            BlockPos press = depot.above(2);
            h.setBlock(press, northShaft(h, FmBlocks.STAMP_PRESS.getDefaultState(), press));
            h.setBlock(press.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.SOUTH));
        }
        h.runAfterDelay(2, () -> {
            for (BlockPos depot : new BlockPos[]{copper, iron}) {
                if (h.getBlockEntity(depot.above(2).north()) instanceof CreativeMotorBlockEntity motor) {
                    motor.generatedSpeed.setValue(64);
                } else {
                    h.fail("no creative motor over " + depot);
                }
            }
            put(h, copper, new ItemStack(Items.COPPER_INGOT));
            put(h, iron, new ItemStack(Items.IRON_INGOT));
        });
        h.runAfterDelay(300, () -> {
            check(h, holds(h, copper, FmItems.STAMPED_BLANKS.get(FmItems.Tier.COPPER).get()), "no stamped copper blank: " + contents(h, copper));
            check(h, holds(h, iron, Items.IRON_INGOT), "the Stamp Press pressed an iron ingot: " + contents(h, iron));
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void stampOnPlacedPressKeepsFacing(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 2, 2);
        BlockState press = AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.EAST);
        h.setBlock(pos, press);
        // The right click as the server posts it (ServerPlayerGameMode.useItemOn -> CommonHooks.onRightClickBlock); Create's
        // ManualApplicationRecipe listens to this event
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FmItems.BALL_STAMP.get(), 2));
        BlockPos abs = h.absolutePos(pos);
        PlayerInteractEvent.RightClickBlock event = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, abs,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        NeoForge.EVENT_BUS.post(event);
        check(h, event.isCanceled(), "nobody handled the right click");
        BlockState now = h.getLevel().getBlockState(abs);
        check(h, now.is(FmBlocks.STAMP_PRESS.get()), "the press became " + now);
        check(h, now.getValue(HorizontalKineticBlock.HORIZONTAL_FACING) == Direction.EAST, "facing changed: " + now);
        check(h, player.getMainHandItem().getCount() == 1, "stamps left: " + player.getMainHandItem());
        check(h, h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(abs).inflate(3)).isEmpty(), "something dropped");
        h.succeed();
    }

    /** The item is Create's AssemblyOperatorBlockItem: a click on a Depot's top face places the press 2 blocks up (1 air gap). */
    @GameTest(template = "empty")
    public static void stampPressItemPlacesWithOneBlockGapOverDepot(GameTestHelper h) {
        BlockPos depot = new BlockPos(2, 2, 2);
        h.setBlock(depot, AllBlocks.DEPOT.getDefaultState());
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(FmBlocks.STAMP_PRESS.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = h.absolutePos(depot);
        net.minecraft.world.item.context.UseOnContext ctx = new net.minecraft.world.item.context.UseOnContext(
                h.getLevel(), player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false));
        stack.useOn(ctx);
        check(h, h.getLevel().getBlockState(abs.above(2)).is(FmBlocks.STAMP_PRESS.get()),
                "no press 2 above the depot: " + h.getLevel().getBlockState(abs.above()) + " / " + h.getLevel().getBlockState(abs.above(2)));
        check(h, h.getLevel().getBlockState(abs.above()).isAir(), "the gap above the depot is not empty");
        h.succeed();
    }

    private static void put(GameTestHelper h, BlockPos depot, ItemStack stack) {
        IItemHandler handler = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(depot), Direction.UP);
        check(h, handler != null, "depot has no item handler");
        ItemStack rest = handler.insertItem(0, stack, false);
        check(h, rest.isEmpty(), "depot refused " + stack);
    }

    private static boolean holds(GameTestHelper h, BlockPos depot, Item item) {
        IItemHandler handler = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(depot), Direction.UP);
        if (handler == null) {
            return false;
        }
        for (int i = 0; i < handler.getSlots(); i++) {
            if (handler.getStackInSlot(i).is(item)) {
                return true;
            }
        }
        return false;
    }

    private static String contents(GameTestHelper h, BlockPos depot) {
        IItemHandler handler = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(depot), Direction.UP);
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; handler != null && i < handler.getSlots(); i++) {
            b.append(handler.getStackInSlot(i)).append(' ');
        }
        return b.append(']').toString();
    }

    private static BlockState northShaft(GameTestHelper h, BlockState any, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState s = any.setValue(HorizontalKineticBlock.HORIZONTAL_FACING, d);
            if (((IRotate) s.getBlock()).hasShaftTowards(h.getLevel(), h.absolutePos(pos), s, Direction.NORTH)) {
                return s;
            }
        }
        h.fail("no state of " + any + " with a shaft to the north");
        return any;
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            h.fail(message);
        }
    }
}
