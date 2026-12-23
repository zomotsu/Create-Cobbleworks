package dev.factoriomon.test;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import dev.factoriomon.content.worker.PokeDynamoBlockEntity;
import dev.factoriomon.content.worker.PokeTreadmillBlock;
import dev.factoriomon.content.worker.PokeTreadmillBlockEntity;
import dev.factoriomon.content.worker.WorkerMath;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** 1.2.0 (PLAN_120 5): the Poké Treadmill without its runner in the world; that one is in {@link WorkStationGameTests}. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class PokeTreadmillGameTests {
    private static final BlockPos PASTURE = PokeDynamoGameTests.PASTURE;
    private static final int SETTLE = PokeDynamoGameTests.SETTLE;
    private static final BlockPos REAR = PASTURE.east();
    private static final BlockPos FRONT = REAR.east();

    private PokeTreadmillGameTests() {
    }

    private static PokeTreadmillBlockEntity hungry(GameTestHelper h, Direction side) {
        BlockPos rear = PASTURE.relative(side);
        BlockState state = FmBlocks.POKE_TREADMILL.getDefaultState().setValue(PokeTreadmillBlock.HORIZONTAL_FACING, side);
        // The front half first and without updates, as it cannot stand alone
        h.getLevel().setBlock(h.absolutePos(rear.relative(side)), state.setValue(PokeTreadmillBlock.FRONT, true), 2 | 16);
        h.setBlock(rear, state);
        return (PokeTreadmillBlockEntity) h.getBlockEntity(rear);
    }

    /** With berries, running away from the Pasture. */
    static PokeTreadmillBlockEntity treadmill(GameTestHelper h, Direction side) {
        PokeTreadmillBlockEntity treadmill = hungry(h, side);
        h.assertTrue(treadmill.crew().insertFeed(berries(16), false).isEmpty(), "berries refused");
        return treadmill;
    }

    private static ItemStack berries(int count) {
        return new ItemStack(CobblemonItems.ORAN_BERRY, count);
    }

    private static void stress(GameTestHelper h, PokeTreadmillBlockEntity treadmill, int expected) {
        float speed = Math.abs(treadmill.getSpeed());
        h.assertTrue(treadmill.totalStress() == expected && speed == (expected == 0 ? 0 : WorkerMath.RPM),
                "SU " + treadmill.totalStress() + " at " + speed + " RPM, expected " + expected);
        if (expected > 0) {
            float capacity = treadmill.getOrCreateNetwork().calculateCapacity();
            h.assertTrue(Math.abs(capacity - expected) < 0.5f, "network capacity " + capacity + ", expected " + expected);
        }
    }

    // Who runs

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void oneRunnerTurnsTheShaft(GameTestHelper h) {
        UUID owner = UUID.randomUUID();
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeTreadmillBlockEntity treadmill = treadmill(h, Direction.EAST);
        h.setBlock(REAR.south(), AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.Z));
        PokeDynamoGameTests.send(h, pasture, owner, "jolteon level=40");
        PokeDynamoGameTests.send(h, pasture, owner, "jolteon level=50");
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    stress(h, treadmill, 250);
                    h.assertTrue(treadmill.crew().workers().size() == 1, "runners " + treadmill.crew().workers().size());
                    KineticBlockEntity shaft = (KineticBlockEntity) h.getBlockEntity(REAR.south());
                    h.assertTrue(Math.abs(shaft.getSpeed()) == WorkerMath.RPM, "the shaft turns at " + shaft.getSpeed());
                    pasture.getTetheredPokemon().removeIf(t -> t.getPokemon().getLevel() == 50);
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    stress(h, treadmill, 200);
                    // Redstone at the front half counts too
                    h.setBlock(FRONT.above(), Blocks.REDSTONE_BLOCK);
                })
                .thenIdle(3).thenExecute(() -> {
                    stress(h, treadmill, 0);
                    h.setBlock(FRONT.above(), Blocks.AIR);
                })
                .thenIdle(3).thenExecute(() -> {
                    stress(h, treadmill, 200);
                    h.setBlock(PASTURE, Blocks.AIR);
                })
                .thenIdle(SETTLE).thenExecute(() -> stress(h, treadmill, 0))
                .thenSucceed();
    }

    /** A fish and a giant stay in the Pasture. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void swimmersAndGiantsAreRefused(GameTestHelper h) {
        UUID owner = UUID.randomUUID();
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeTreadmillBlockEntity treadmill = treadmill(h, Direction.EAST);
        PokeDynamoGameTests.send(h, pasture, owner, "magikarp level=90");
        PokeDynamoGameTests.send(h, pasture, owner, "copperajah level=90");
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    h.assertTrue(treadmill.crew().workers().isEmpty(), "runs: " + treadmill.crew().workers());
                    stress(h, treadmill, 0);
                    PokeDynamoGameTests.send(h, pasture, owner, "jolteon level=50");
                })
                .thenIdle(SETTLE).thenExecute(() -> stress(h, treadmill, 250))
                .thenSucceed();
    }

    /** The dynamo keeps what it had in 1.1.0; the treadmill takes from the rest. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void theDynamoChoosesFirst(GameTestHelper h) {
        UUID owner = UUID.randomUUID();
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeTreadmillBlockEntity treadmill = treadmill(h, Direction.EAST);
        PokeDynamoBlockEntity dynamo = PokeDynamoGameTests.dynamo(h, Direction.WEST);
        PokeDynamoGameTests.send(h, pasture, owner, "machamp level=50");
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    h.assertTrue(dynamo.totalStress() == 250, "dynamo " + dynamo.totalStress());
                    stress(h, treadmill, 0);
                    PokeDynamoGameTests.send(h, pasture, owner, "jolteon level=50");
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    h.assertTrue(dynamo.totalStress() == 250, "dynamo " + dynamo.totalStress());
                    stress(h, treadmill, 250);
                })
                .thenSucceed();
    }

    // Feed and saving

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void bothHalvesTakeBerries(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = PokeDynamoGameTests.pasture(h);
        PokeTreadmillBlockEntity treadmill = hungry(h, Direction.EAST);
        PokeDynamoGameTests.send(h, pasture, UUID.randomUUID(), "jolteon level=50");
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    stress(h, treadmill, 125);
                    BlockPos front = h.absolutePos(FRONT);
                    var handler = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, front, Direction.UP);
                    h.assertTrue(handler != null && handler.insertItem(0, berries(3), false).isEmpty(), "the front half refused berries");
                    Player player = h.makeMockPlayer(GameType.SURVIVAL);
                    player.setItemInHand(InteractionHand.MAIN_HAND, berries(5));
                    h.getBlockState(FRONT).useItemOn(player.getMainHandItem(), h.getLevel(), player, InteractionHand.MAIN_HAND,
                            new BlockHitResult(front.getCenter(), Direction.UP, front, false));
                    h.assertTrue(player.getMainHandItem().isEmpty() && treadmill.crew().berries() == 8, "berries " + treadmill.crew().berries());
                    h.assertTrue(h.getBlockState(FRONT).getAnalogOutputSignal(h.getLevel(), front) > 0, "no comparator signal at the front");
                    h.assertTrue(ArmInteractionPoint.create(h.getLevel(), h.absolutePos(REAR), h.getBlockState(REAR)) != null, "no arm at the rear");
                    h.assertTrue(ArmInteractionPoint.create(h.getLevel(), front, h.getBlockState(FRONT)) != null, "no arm at the front");
                })
                .thenIdle(3).thenExecute(() -> {
                    stress(h, treadmill, 250);
                    CompoundTag tag = treadmill.saveWithFullMetadata(h.getLevel().registryAccess());
                    PokeTreadmillBlockEntity copy = new PokeTreadmillBlockEntity(treadmill.getType(), treadmill.getBlockPos(), treadmill.getBlockState());
                    copy.loadWithComponents(tag, h.getLevel().registryAccess());
                    h.assertTrue(copy.crew().workers().equals(treadmill.crew().workers()) && copy.totalStress() == 250 && copy.crew().berries() == 7,
                            "loaded " + copy.crew().workers() + ", berries " + copy.crew().berries());
                    h.assertTrue(!tag.contains("Runner"), "the runner was saved");
                })
                .thenSucceed();
    }

    // Two halves

    private static boolean place(GameTestHelper h, BlockPos pos) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(0); // looks south
        ItemStack stack = FmBlocks.POKE_TREADMILL.asStack();
        BlockPos floor = h.absolutePos(pos.below());
        return ((BlockItem) stack.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(floor.getCenter().add(0, 0.5, 0), Direction.UP, floor, false))).consumesAction();
    }

    private static boolean isHalf(GameTestHelper h, BlockPos pos, Direction facing, boolean front) {
        BlockState state = h.getBlockState(pos);
        return FmBlocks.POKE_TREADMILL.has(state) && state.getValue(PokeTreadmillBlock.HORIZONTAL_FACING) == facing
                && state.getValue(PokeTreadmillBlock.FRONT) == front;
    }

    @GameTest(template = "empty")
    public static void placedAwayFromThePasture(GameTestHelper h) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 4, 1, 4)) {
            h.setBlock(pos, Blocks.STONE);
        }
        PokeDynamoGameTests.pasture(h);
        h.assertTrue(place(h, REAR), "not placed beside the Pasture");
        h.assertTrue(isHalf(h, REAR, Direction.EAST, false) && isHalf(h, FRONT, Direction.EAST, true),
                "halves " + h.getBlockState(REAR) + ", " + h.getBlockState(FRONT));
        h.assertTrue(h.getLevel().getBlockEntity(h.absolutePos(FRONT)) == null, "two block entities");
        // Somewhere else: the way the player looks, if there is room
        BlockPos alone = new BlockPos(0, 2, 3);
        h.assertTrue(place(h, alone) && isHalf(h, alone, Direction.SOUTH, false) && isHalf(h, alone.south(), Direction.SOUTH, true), "not placed southwards");
        BlockPos tight = new BlockPos(2, 2, 3);
        h.setBlock(tight.south(), Blocks.STONE);
        h.assertTrue(!place(h, tight) && h.getBlockState(tight).isAir(), "placed without room");
        h.succeed();
    }

    /** Whichever half goes, both go, and there is one item. */
    @GameTest(template = "empty")
    public static void breaksAsOne(GameTestHelper h) {
        for (BlockPos half : new BlockPos[]{REAR, FRONT}) {
            hungry(h, Direction.EAST).crew().insertFeed(berries(4), false);
            h.getLevel().destroyBlock(h.absolutePos(half), true);
            h.assertTrue(h.getBlockState(REAR).isAir() && h.getBlockState(FRONT).isAir(), "a half is left after " + half);
        }
        h.assertItemEntityCountIs(FmBlocks.POKE_TREADMILL.asItem(), REAR, 3, 2);
        h.assertItemEntityCountIs(CobblemonItems.ORAN_BERRY, REAR, 3, 8);
        h.succeed();
    }

    /** Creative: nothing drops from the front half either. */
    @GameTest(template = "empty")
    public static void creativeLeavesNothing(GameTestHelper h) {
        hungry(h, Direction.EAST);
        Player player = h.makeMockPlayer(GameType.CREATIVE);
        BlockPos front = h.absolutePos(FRONT);
        h.getBlockState(FRONT).getBlock().playerWillDestroy(h.getLevel(), front, h.getBlockState(FRONT), player);
        h.getLevel().removeBlock(front, false);
        h.assertTrue(h.getBlockState(REAR).isAir() && h.getBlockState(FRONT).isAir(), "a half is left");
        h.assertItemEntityNotPresent(FmBlocks.POKE_TREADMILL.asItem(), REAR, 3);
        h.succeed();
    }
}
