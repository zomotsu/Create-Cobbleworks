package dev.factoriomon.test;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.storage.PokemonStoreManager;
import com.cobblemon.mod.common.api.storage.factory.FileBackedPokemonStoreFactory;
import com.cobblemon.mod.common.api.storage.pc.PCStore;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity;
import com.cobblemon.mod.common.block.entity.PokemonPastureBlockEntity.Tethering;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.calibrator.CalibratorBlock;
import dev.factoriomon.content.worker.PokeDynamoBlock;
import dev.factoriomon.content.worker.PokeDynamoBlockEntity;
import dev.factoriomon.content.worker.WorkerCrew;
import dev.factoriomon.content.worker.WorkerMath;
import dev.factoriomon.display.DisplayValues;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 1.1.0 (PLAN_110): the Poké Dynamo, its feed, and the risks of section 8. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class PokeDynamoGameTests {
    static final BlockPos PASTURE = new BlockPos(1, 2, 1);
    /** Longer than a check of the Pasture plus a check of the dynamo. */
    static final int SETTLE = 2 * WorkerCrew.CHECK_TICKS + 10;

    private PokeDynamoGameTests() {
    }

    // Setup

    static PokemonPastureBlockEntity pasture(GameTestHelper h) {
        h.setBlock(PASTURE, CobblemonBlocks.PASTURE.defaultBlockState());
        return (PokemonPastureBlockEntity) h.getBlockEntity(PASTURE);
    }

    /** A dynamo with berries at that side of the Pasture, its shaft pointing away. */
    static PokeDynamoBlockEntity dynamo(GameTestHelper h, Direction side) {
        PokeDynamoBlockEntity dynamo = hungryDynamo(h, side);
        h.assertTrue(dynamo.crew().insertFeed(berries(16), false).isEmpty(), "berries refused");
        return dynamo;
    }

    private static ItemStack berries(int count) {
        return new ItemStack(CobblemonItems.ORAN_BERRY, count);
    }

    private static PokeDynamoBlockEntity hungryDynamo(GameTestHelper h, Direction side) {
        BlockPos pos = PASTURE.relative(side);
        h.setBlock(pos, FmBlocks.POKE_DYNAMO.getDefaultState().setValue(PokeDynamoBlock.HORIZONTAL_FACING, side));
        return (PokeDynamoBlockEntity) h.getBlockEntity(pos);
    }

    private static PCStore pc(GameTestHelper h, UUID owner) {
        return Cobblemon.INSTANCE.getStorage().getPC(owner, h.getLevel().registryAccess());
    }

    /** Puts a Pokémon into the PC of a player who is not on the server and ties it to the Pasture. */
    static Pokemon send(GameTestHelper h, PokemonPastureBlockEntity pasture, UUID owner, String properties) {
        Pokemon pokemon = PokemonProperties.Companion.parse(properties).create();
        h.assertTrue(pc(h, owner).add(pokemon), "the PC refused " + properties);
        UUID tethering = UUID.randomUUID();
        pokemon.setTetheringId(tethering);
        BlockPos pos = pasture.getBlockPos();
        pasture.getTetheredPokemon().add(new Tethering(pos.offset(-8, -8, -8), pos.offset(8, 8, 8), owner, "Offline",
                tethering, pokemon.getUuid(), owner, -1, pos));
        return pokemon;
    }

    private static void stress(GameTestHelper h, PokeDynamoBlockEntity dynamo, int expected) {
        h.assertTrue(dynamo.totalStress() == expected, "SU " + dynamo.totalStress() + ", expected " + expected);
        float speed = Math.abs(dynamo.getSpeed());
        h.assertTrue(speed == (expected == 0 ? 0 : WorkerMath.RPM), "speed " + speed + " at " + expected + " SU");
        if (expected > 0) {
            float capacity = dynamo.getOrCreateNetwork().calculateCapacity();
            h.assertTrue(Math.abs(capacity - expected) < 0.5f, "network capacity " + capacity + ", expected " + expected);
        }
    }

    // Behaviour

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void dynamoFollowsThePasture(GameTestHelper h) {
        UUID owner = UUID.randomUUID();
        PokemonPastureBlockEntity pasture = pasture(h);
        PokeDynamoBlockEntity dynamo = dynamo(h, Direction.EAST);
        h.startSequence()
                .thenIdle(5).thenExecute(() -> {
                    stress(h, dynamo, 0);
                    send(h, pasture, owner, "machamp level=50");
                    send(h, pasture, owner, "charizard level=100");
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    stress(h, dynamo, 313);
                    send(h, pasture, owner, "machop level=50");
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    stress(h, dynamo, 556);
                    // Recalled by the player
                    pasture.getTetheredPokemon().removeIf(t -> t.getPokemon().getSpecies().getName().equals("Machamp"));
                })
                .thenIdle(SETTLE).thenExecute(() -> {
                    stress(h, dynamo, 243);
                    h.setBlock(PASTURE.relative(Direction.EAST).above(), Blocks.REDSTONE_BLOCK);
                })
                .thenIdle(3).thenExecute(() -> {
                    stress(h, dynamo, 0);
                    h.setBlock(PASTURE.relative(Direction.EAST).above(), Blocks.AIR);
                })
                .thenIdle(3).thenExecute(() -> {
                    stress(h, dynamo, 243);
                    h.setBlock(PASTURE, Blocks.AIR);
                })
                .thenIdle(SETTLE).thenExecute(() -> stress(h, dynamo, 0))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dynamosNeverShareAWorker(GameTestHelper h) {
        UUID owner = UUID.randomUUID();
        PokemonPastureBlockEntity pasture = pasture(h);
        PokeDynamoBlockEntity north = dynamo(h, Direction.NORTH);
        PokeDynamoBlockEntity west = dynamo(h, Direction.WEST);
        for (int i = 0; i < 6; i++) {
            send(h, pasture, owner, "machop level=" + (50 + i));
        }
        h.startSequence().thenIdle(SETTLE).thenExecute(() -> {
            Set<UUID> ids = new HashSet<>();
            north.crew().workers().forEach(w -> ids.add(w.id()));
            west.crew().workers().forEach(w -> ids.add(w.id()));
            h.assertTrue(north.crew().workers().size() == 4 && west.crew().workers().size() == 2 && ids.size() == 6,
                    "workers " + north.crew().workers().size() + " + " + west.crew().workers().size() + ", different " + ids.size());
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void crewSurvivesSaving(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = pasture(h);
        PokeDynamoBlockEntity dynamo = dynamo(h, Direction.EAST);
        send(h, pasture, UUID.randomUUID(), "machamp level=50");
        h.startSequence().thenIdle(SETTLE).thenExecute(() -> {
            CompoundTag tag = dynamo.saveWithFullMetadata(h.getLevel().registryAccess());
            PokeDynamoBlockEntity copy = new PokeDynamoBlockEntity(dynamo.getType(), dynamo.getBlockPos(), dynamo.getBlockState());
            copy.loadWithComponents(tag, h.getLevel().registryAccess());
            h.assertTrue(copy.crew().workers().equals(dynamo.crew().workers()) && copy.totalStress() == 313, "loaded crew " + copy.crew().workers());
            h.assertTrue(copy.crew().isFed() && copy.crew().berries() == 15 && dynamo.crew().berries() == 15, "berries " + copy.crew().berries() + " of " + dynamo.crew().berries());
        }).thenSucceed();
    }

    // Feed and the small features

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void hungryCrewWorksAtHalf(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = pasture(h);
        PokeDynamoBlockEntity dynamo = hungryDynamo(h, Direction.EAST);
        send(h, pasture, UUID.randomUUID(), "machamp level=50");
        var handler = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, dynamo.getBlockPos(), Direction.UP);
        // Loaded with the rest of a last berry, as from a save
        CompoundTag tag = dynamo.saveWithFullMetadata(h.getLevel().registryAccess());
        tag.putInt("FoodTicks", 2 * SETTLE);
        dynamo.loadWithComponents(tag, h.getLevel().registryAccess());
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> stress(h, dynamo, 313))
                .thenIdle(2 * SETTLE).thenExecute(() -> {
                    stress(h, dynamo, 157);
                    h.assertTrue(dynamo.getBlockState().getAnalogOutputSignal(h.getLevel(), dynamo.getBlockPos()) == 0, "comparator on an empty store");
                    h.assertTrue(handler.insertItem(0, new ItemStack(Items.APPLE), false).getCount() == 1, "an apple went in");
                    h.assertTrue(handler.insertItem(0, berries(1), false).isEmpty(), "automation could not insert a berry");
                })
                .thenIdle(3).thenExecute(() -> {
                    stress(h, dynamo, 313);
                    h.assertTrue(dynamo.crew().berries() == 0, "the berry was not eaten");
                    handler.insertItem(0, berries(2), false);
                    h.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "automation took a berry out");
                    h.assertTrue(dynamo.getBlockState().getAnalogOutputSignal(h.getLevel(), dynamo.getBlockPos()) > 0, "no comparator signal");
                })
                .thenSucceed();
    }

    /** A hungry crew too weak for the load stops the network; a berry must bring it back. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void berriesWakeAnOverstressedDynamo(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = pasture(h);
        BlockPos pos = PASTURE.relative(Direction.EAST);
        h.setBlock(pos, FmBlocks.POKE_DYNAMO.getDefaultState().setValue(PokeDynamoBlock.HORIZONTAL_FACING, Direction.SOUTH));
        PokeDynamoBlockEntity dynamo = (PokeDynamoBlockEntity) h.getBlockEntity(pos);
        // The shaft of the Calibrator is at its back
        h.setBlock(pos.south(), FmBlocks.BALL_CALIBRATOR.getDefaultState().setValue(CalibratorBlock.HORIZONTAL_FACING, Direction.SOUTH));
        double load = FmConfig.calibrator().stressLight() * WorkerMath.RPM;
        send(h, pasture, UUID.randomUUID(), "machamp level=" + (int) Math.ceil(load * 1.2 / 6.25)); // 6.25 SU per level when fed
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    h.assertTrue(dynamo.isOverStressed() && dynamo.getSpeed() == 0, "not overstressed: " + dynamo.totalStress() + " SU for " + load);
                    dynamo.crew().insertFeed(berries(1), false);
                })
                .thenIdle(5).thenExecute(() -> {
                    h.assertTrue(!dynamo.isOverStressed() && Math.abs(dynamo.getSpeed()) == WorkerMath.RPM, "still stopped at " + dynamo.totalStress() + " SU");
                    h.assertTrue(dynamo.crew().berries() == 0, "the berry was not eaten");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void teamworkDirectionAndDisplay(GameTestHelper h) {
        UUID owner = UUID.randomUUID();
        PokemonPastureBlockEntity pasture = pasture(h);
        PokeDynamoBlockEntity dynamo = dynamo(h, Direction.EAST);
        for (int i = 0; i < 4; i++) {
            send(h, pasture, owner, "machamp level=50");
        }
        float[] before = new float[1];
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    stress(h, dynamo, 1377);
                    Object[] args = ((TranslatableContents) DisplayValues.workers(dynamo).getContents()).getArgs();
                    h.assertTrue(args[0].equals(1377) && args[1].equals(4), "display " + List.of(args));
                    before[0] = dynamo.getSpeed();
                    dynamo.direction().setValue(1);
                })
                .thenIdle(5).thenExecute(() -> {
                    h.assertTrue(dynamo.getSpeed() == -before[0], "speed " + dynamo.getSpeed() + " after " + before[0]);
                    stress(h, dynamo, 1377);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void berriesByHandAndDrops(GameTestHelper h) {
        PokeDynamoBlockEntity dynamo = hungryDynamo(h, Direction.EAST);
        BlockPos pos = PASTURE.relative(Direction.EAST);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, berries(10));
        BlockHitResult hit = new BlockHitResult(dynamo.getBlockPos().getCenter(), Direction.UP, dynamo.getBlockPos(), false);
        h.getBlockState(pos).useItemOn(player.getMainHandItem(), h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(player.getMainHandItem().isEmpty() && dynamo.crew().berries() == 10, "berries " + dynamo.crew().berries());
        ArmInteractionPoint point = ArmInteractionPoint.create(h.getLevel(), dynamo.getBlockPos(), dynamo.getBlockState());
        h.assertTrue(point != null, "the Mechanical Arm does not see the dynamo");
        h.setBlock(pos, Blocks.AIR);
        h.assertItemEntityCountIs(CobblemonItems.ORAN_BERRY, pos, 2, 10);
        h.succeed();
    }

    /** The settings: off, and no work without the owner. */
    @GameTest(template = "empty", batch = "poke_dynamo_config", timeoutTicks = 100)
    public static void settingsAreRead(GameTestHelper h) {
        PokemonPastureBlockEntity pasture = pasture(h);
        PokeDynamoBlockEntity dynamo = dynamo(h, Direction.EAST);
        send(h, pasture, UUID.randomUUID(), "machamp level=50");
        try {
            dynamo.crew().refresh();
            h.assertTrue(dynamo.crew().workers().size() == 1, "workers by default " + dynamo.crew().workers().size());
            FmConfig.SERVER.workersOffline.set(false);
            dynamo.crew().refresh();
            h.assertTrue(dynamo.crew().workers().isEmpty(), "works without its owner");
            FmConfig.SERVER.workersOffline.set(true);
            dynamo.crew().refresh();
            h.assertTrue(dynamo.crew().workers().size() == 1, "did not come back");
            FmConfig.SERVER.workersEnabled.set(false);
            dynamo.crew().refresh();
            h.assertTrue(dynamo.crew().workers().isEmpty(), "works while switched off");
        } finally {
            FmConfig.SERVER.workersOffline.set(true);
            FmConfig.SERVER.workersEnabled.set(true);
        }
        h.succeed();
    }

    // Risks of PLAN_110 8

    /**
     * The owner has never been online here. The PC is written to disk and dropped from memory, as a server restart
     * does; the Pokémon must come back from the file, stay in the Pasture and keep working.
     */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void offlineOwnerAfterReload(GameTestHelper h) {
        UUID owner = UUID.randomUUID();
        PokemonPastureBlockEntity pasture = pasture(h);
        PokeDynamoBlockEntity dynamo = dynamo(h, Direction.EAST);
        Pokemon before = send(h, pasture, owner, "machamp level=50");
        FileBackedPokemonStoreFactory<?> factory = fileFactory(h);
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    stress(h, dynamo, 313);
                    factory.save(pc(h, owner), h.getLevel().registryAccess());
                })
                .thenIdle(60).thenExecute(() -> {
                    evict(h, factory, owner);
                    dynamo.crew().refresh();
                    h.assertTrue(!inMemory(factory, owner), "the dynamo opened the PC of an offline owner");
                    stress(h, dynamo, 313);
                    Pokemon after = pasture.getTetheredPokemon().getFirst().getPokemon();
                    h.assertTrue(after != null, "the PC of an offline owner did not load");
                    h.assertTrue(after != before, "still the object from memory, the test proves nothing");
                    h.assertTrue(after.getUuid().equals(before.getUuid()) && after.getLevel() == 50, "another Pokémon: " + after);
                })
                .thenIdle(3 * SETTLE).thenExecute(() -> {
                    h.assertTrue(pasture.getTetheredPokemon().size() == 1, "the Pasture let the Pokémon go");
                    stress(h, dynamo, 313);
                })
                .thenSucceed();
    }

    /** The way of a real player: Cobblemon's own tether() with the entity, then what Cobblemon's storage does at logout. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void realTetherAndLogout(GameTestHelper h) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 2, 1, 2)) {
            h.setBlock(pos, Blocks.STONE);
        }
        PokemonPastureBlockEntity pasture = pasture(h);
        h.setBlock(PASTURE.above(), CobblemonBlocks.PASTURE.defaultBlockState().setValue(
                com.cobblemon.mod.common.block.PastureBlock.Companion.getPART(), com.cobblemon.mod.common.block.PastureBlock.PasturePart.TOP));
        PokeDynamoBlockEntity dynamo = dynamo(h, Direction.EAST);
        ServerPlayer player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "Tamer"));
        player.moveTo(h.absolutePos(PASTURE.above()).getCenter());
        Pokemon pokemon = PokemonProperties.Companion.parse("diglett level=100").create();
        h.assertTrue(Cobblemon.INSTANCE.getStorage().getPC(player).add(pokemon), "the PC refused the Pokémon");
        h.assertTrue(pasture.tether(player, pokemon, Direction.NORTH), "tether() refused");
        h.startSequence()
                .thenIdle(SETTLE).thenExecute(() -> {
                    stress(h, dynamo, 417);
                    Cobblemon.INSTANCE.getStorage().onPlayerDisconnect(player);
                    // Cobblemon writes the PC in the background; test ticks have no pauses, a real server does
                    sleep(1000);
                })
                .thenIdle(2 * SETTLE).thenExecute(() -> {
                    h.assertTrue(pasture.getTetheredPokemon().size() == 1, "released at logout");
                    stress(h, dynamo, 417);
                    pasture.onBroken();
                })
                .thenSucceed();
    }

    /** 16 Pokémon at the end of a full PC: the slowest lookup. The number goes to the log. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void refreshIsCheap(GameTestHelper h) {
        UUID owner = UUID.randomUUID();
        PokemonPastureBlockEntity pasture = pasture(h);
        PokeDynamoBlockEntity dynamo = dynamo(h, Direction.EAST);
        PCStore pc = pc(h, owner);
        int filler = 0;
        while (filler < 800 && pc.add(PokemonProperties.Companion.parse("magikarp level=5").create())) {
            filler++;
        }
        for (int i = 0; i < 16; i++) {
            send(h, pasture, owner, "machop level=50");
        }
        for (int i = 0; i < 2000; i++) {
            dynamo.crew().refresh();
        }
        long start = System.nanoTime();
        for (int i = 0; i < 2000; i++) {
            dynamo.crew().refresh();
        }
        double micros = (System.nanoTime() - start) / 2000 / 1000.0;
        LogUtils.getLogger().info("[PokeDynamo] refresh with 16 Pokémon, PC of {}: {} us; 80 dynamos: {} us per tick",
                filler + 16, micros, micros * 80 / WorkerCrew.CHECK_TICKS);
        h.assertTrue(dynamo.crew().workers().size() == 4, "workers " + dynamo.crew().workers().size());
        h.assertTrue(micros < 1000, "refresh takes " + micros + " us");
        h.succeed();
    }

    private static FileBackedPokemonStoreFactory<?> fileFactory(GameTestHelper h) {
        try {
            var field = PokemonStoreManager.class.getDeclaredField("factories");
            field.setAccessible(true);
            for (Object factory : (Iterable<?>) field.get(Cobblemon.INSTANCE.getStorage())) {
                if (factory instanceof FileBackedPokemonStoreFactory<?> file) {
                    return file;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        h.fail("Cobblemon does not keep the PCs in files");
        return null;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean inMemory(FileBackedPokemonStoreFactory<?> factory, UUID owner) {
        try {
            var field = FileBackedPokemonStoreFactory.class.getDeclaredField("storeCaches");
            field.setAccessible(true);
            for (Object cache : ((Map<?, ?>) field.get(factory)).values()) {
                if (((Map<?, ?>) cache.getClass().getMethod("getCacheMap").invoke(cache)).get(owner) instanceof PCStore) {
                    return true;
                }
            }
            return false;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void evict(GameTestHelper h, FileBackedPokemonStoreFactory<?> factory, UUID owner) {
        try {
            var field = FileBackedPokemonStoreFactory.class.getDeclaredField("storeCaches");
            field.setAccessible(true);
            boolean removed = false;
            for (Object cache : ((Map<?, ?>) field.get(factory)).values()) {
                var getter = cache.getClass().getMethod("getCacheMap");
                Object store = ((Map<?, ?>) getter.invoke(cache)).get(owner);
                if (store instanceof PCStore) {
                    ((Map<?, ?>) getter.invoke(cache)).remove(owner);
                    removed = true;
                }
            }
            h.assertTrue(removed, "the PC was not in memory");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
