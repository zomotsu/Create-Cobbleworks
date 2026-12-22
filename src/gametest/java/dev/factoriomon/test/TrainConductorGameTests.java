package dev.factoriomon.test;

import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsBlock;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.schedule.Schedule;
import com.simibubi.create.content.trains.schedule.ScheduleEntry;
import com.simibubi.create.content.trains.schedule.condition.ScheduledDelay;
import com.simibubi.create.content.trains.schedule.destination.DestinationInstruction;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackShape;
import dev.factoriomon.automation.TrainConductors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 1.1.0 (PLAN_110 18): a wild Pokémon on a seat in front of the Train Controls drives a train by a schedule. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class TrainConductorGameTests {
    private TrainConductorGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void wildPokemonTakesTheSchedule(GameTestHelper h) {
        BlockPos stationPos = new BlockPos(0, 2, 4), bogey = new BlockPos(1, 3, 2), seat = bogey.above(2);
        for (int x = 0; x < 5; x++) {
            h.setBlock(new BlockPos(x, 2, 2), AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, TrackShape.XO));
        }
        PokemonEntity[] pokemon = new PokemonEntity[1];
        UUID[] train = new UUID[1];
        h.startSequence().thenIdle(10).thenExecute(() -> {
            h.setBlock(stationPos, AllBlocks.TRACK_STATION.getDefaultState());
            StationBlockEntity station = (StationBlockEntity) h.getBlockEntity(stationPos);
            CompoundTag tag = station.saveWithoutMetadata(h.getLevel().registryAccess());
            tag.put("TargetTrack", NbtUtils.writeBlockPos(new BlockPos(0, 0, -2)));
            tag.putBoolean("TargetDirection", true);
            station.loadWithComponents(tag, h.getLevel().registryAccess());
        }).thenIdle(20).thenExecute(() -> {
            StationBlockEntity station = (StationBlockEntity) h.getBlockEntity(stationPos);
            h.assertTrue(station.tryEnterAssemblyMode(), "no assembly mode");
            h.setBlock(bogey, AllBlocks.SMALL_BOGEY.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            for (int x = 0; x <= 2; x++) {
                h.setBlock(new BlockPos(x, 4, 2), AllBlocks.RAILWAY_CASING.getDefaultState());
            }
            h.setBlock(seat, AllBlocks.SEATS.get(DyeColor.RED).getDefaultState());
            // The front of the train is at the station marker, to the west
            h.setBlock(seat.west(), AllBlocks.TRAIN_CONTROLS.getDefaultState().setValue(ControlsBlock.FACING, Direction.EAST));
            h.getLevel().addFreshEntity(new SuperGlueEntity(h.getLevel(), SuperGlueEntity.span(h.absolutePos(bogey.west()), h.absolutePos(seat.east()))));
            pokemon[0] = new PokemonEntity(h.getLevel(), PokemonProperties.Companion.parse("pikachu level=20").create(), CobblemonEntities.POKEMON);
            pokemon[0].moveTo(Vec3.atBottomCenterOf(h.absolutePos(seat.above())));
            h.getLevel().addFreshEntity(pokemon[0]);
            h.assertTrue(SeatBlock.canBePickedUp(pokemon[0]), "a seat refuses Pokémon");
            SeatBlock.sitDown(h.getLevel(), h.absolutePos(seat), pokemon[0]);
        }).thenIdle(5).thenExecute(() -> {
            StationBlockEntity station = (StationBlockEntity) h.getBlockEntity(stationPos);
            List<UUID> before = new ArrayList<>(Create.RAILWAYS.trains.keySet());
            station.assemble(UUID.randomUUID());
            train[0] = Create.RAILWAYS.trains.keySet().stream().filter(id -> !before.contains(id)).findAny().orElse(null);
            h.assertTrue(train[0] != null, "no train: " + station.saveWithoutMetadata(h.getLevel().registryAccess()).get("LastException"));
        }).thenIdle(10).thenExecute(() -> {
            // Create saves and reloads the passengers here, so this is another entity of the same Pokémon
            Entity conductor = h.getLevel().getEntity(pokemon[0].getUUID());
            h.assertTrue(conductor != null && conductor.getVehicle() instanceof CarriageContraptionEntity, "the Pokémon is not on the train: " + conductor);
            h.assertFalse(TrainConductors.drivesBySchedule(conductor), "drives without a schedule");
            Player player = h.makeMockPlayer(GameType.SURVIVAL);
            player.setPos(conductor.position());
            player.setItemInHand(InteractionHand.MAIN_HAND, schedule(h));
            CommonHooks.onInteractEntityAt(player, conductor, Vec3.ZERO, InteractionHand.MAIN_HAND);
            h.assertTrue(player.getMainHandItem().isEmpty(), "the Pokémon did not take the schedule");
            h.assertTrue(TrainConductors.drivesBySchedule(conductor), "has the schedule but does not drive");
            Train made = Create.RAILWAYS.trains.get(train[0]);
            made.carriages.forEach(carriage -> carriage.forEachPresentEntity(Entity::discard));
            Create.RAILWAYS.removeTrain(train[0]);
            conductor.discard();
        }).thenSucceed();
    }

    private static ItemStack schedule(GameTestHelper h) {
        Schedule schedule = new Schedule();
        DestinationInstruction stop = new DestinationInstruction();
        stop.getData().putString("Text", "Nowhere");
        schedule.entries.add(new ScheduleEntry(stop, new ArrayList<>(List.of(new ArrayList<>(List.of(new ScheduledDelay()))))));
        ItemStack stack = AllItems.SCHEDULE.asStack();
        stack.set(AllDataComponents.TRAIN_SCHEDULE, schedule.write(h.getLevel().registryAccess()));
        return stack;
    }
}
