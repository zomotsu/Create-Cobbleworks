package dev.factoriomon.test;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.storage.party.PartyStore;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.mojang.authlib.GameProfile;
import dev.factoriomon.automation.RadarEnergyStorage;
import dev.factoriomon.radar.RadarServer;
import dev.factoriomon.registry.FmItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Map;
import java.util.UUID;

@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class RadarBeamGameTests {
    @GameTest(template = "empty")
    public static void beamSurvivesBattleStart(GameTestHelper h) throws ReflectiveOperationException {
        checkBattle(h, false, false);
    }

    @GameTest(template = "empty")
    public static void beamSurvivesBattleEndWithoutCapture(GameTestHelper h) throws ReflectiveOperationException {
        checkBattle(h, true, false);
    }

    @GameTest(template = "empty")
    public static void beamEndsOnCapture(GameTestHelper h) throws ReflectiveOperationException {
        checkBattle(h, true, true);
    }

    /** The game test server has no Notifier: the map must open there and show the rare kinds only. */
    @GameTest(template = "empty")
    public static void mapWorksWithoutNotifier(GameTestHelper h) throws ReflectiveOperationException {
        h.assertTrue(!net.neoforged.fml.ModList.get().isLoaded("cobblemon_ultimate_notifier"), "This test needs a game without Notifier");
        var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "RadarMap"));
        var pos = h.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(pos.getCenter());
        player.setChunkTrackingView(ChunkTrackingView.of(player.chunkPosition(), 2));
        var radar = FmItems.RADAR.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, radar);
        new RadarEnergyStorage(radar).receiveEnergy(10_000, false);
        var field = RadarServer.class.getDeclaredField("sessions");
        var tick = RadarServer.class.getDeclaredMethod("tick", ServerPlayer.class);
        field.setAccessible(true);
        tick.setAccessible(true);
        var sessions = (Map<?, ?>) field.get(null);
        PokemonEntity rare = PokemonProperties.Companion.parse("mewtwo").createEntity(h.getLevel());
        PokemonEntity common = PokemonProperties.Companion.parse("pikachu shiny=no").createEntity(h.getLevel());
        try {
            for (var pokemon : new PokemonEntity[]{rare, common}) {
                pokemon.moveTo(pos.getCenter());
                pokemon.setNoAi(true);
                h.assertTrue(h.getLevel().addFreshEntity(pokemon), "Could not spawn");
            }
            RadarServer.open(player, InteractionHand.MAIN_HAND);
            Object session = sessions.get(player.getUUID());
            h.assertTrue(session != null, "The map did not open without Notifier");
            var filter = dev.factoriomon.compat.NotifierCompat.filter();
            h.assertTrue(!dev.factoriomon.compat.NotifierCompat.configurable() && filter.species().isEmpty()
                    && dev.factoriomon.compat.NotifierCompat.outlineColor(net.minecraft.resources.ResourceLocation.parse("cobblemon:mewtwo"),
                            java.util.Set.of("legendary")) == 0xffaa00, "Defaults without Notifier");
            var select = session.getClass().getDeclaredField("filter");
            var visible = session.getClass().getDeclaredField("visible");
            select.setAccessible(true);
            visible.setAccessible(true);
            select.set(session, new dev.factoriomon.radar.RadarData.Select(1, filter.mask(), filter.species()));
            tick.invoke(null, player);
            var seen = (java.util.Set<?>) visible.get(session);
            h.assertTrue(seen.contains(rare.getUUID()) && !seen.contains(common.getUUID()), "Wrong Pokémon on the map: " + seen.size());
        } finally {
            sessions.remove(player.getUUID());
            rare.discard();
            common.discard();
        }
        h.succeed();
    }

    // Exercise the server's paid activation and tick without a client or a dependency on Notifier.
    private static void checkBattle(GameTestHelper h, boolean finish, boolean capture) throws ReflectiveOperationException {
        var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "RadarTest"));
        var pos = h.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(pos.getCenter());
        player.setChunkTrackingView(ChunkTrackingView.of(player.chunkPosition(), 2));
        var radar = FmItems.RADAR.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, radar);
        var energy = new RadarEnergyStorage(radar);
        for (int i = 0; i < 5; i++) energy.receiveEnergy(10_000, false);
        PokemonEntity target = PokemonProperties.Companion.parse("pikachu").createEntity(h.getLevel());
        target.moveTo(pos.getCenter());
        target.setNoAi(true);
        var activate = RadarServer.class.getDeclaredMethod("activate", ServerPlayer.class, PokemonEntity.class, ItemStack.class);
        var track = RadarServer.class.getDeclaredMethod("track", ServerPlayer.class);
        var field = RadarServer.class.getDeclaredField("beams");
        activate.setAccessible(true);
        track.setAccessible(true);
        field.setAccessible(true);
        var beams = (Map<?, ?>) field.get(null);
        UUID id = player.getUUID();
        h.assertTrue(h.getLevel().addFreshEntity(target), "Could not spawn wild Pikachu");
        try {
            activate.invoke(null, player, target, radar);
            Object paid = beams.get(id);
            h.assertTrue(paid != null && energy.getEnergyStored() == 25_000, "Initial beam cost");
            target.setBattleId(UUID.randomUUID());
            h.assertTrue(target.getBattleId() != null, "Battle did not start");
            track.invoke(null, player);
            h.assertTrue(beams.get(id) == paid, "Battle interrupted tracking");
            if (finish) {
                if (capture) {
                    var party = new PartyStore(id);
                    h.assertTrue(party.add(target.getPokemon()) && !target.getPokemon().isWild(), "Capture failed");
                }
                target.setBattleId(null);
                track.invoke(null, player);
                if (capture) {
                    h.assertTrue(!beams.containsKey(id), "Captured target still tracked");
                } else {
                    h.assertTrue(beams.get(id) == paid, "Battle end interrupted tracking");
                    activate.invoke(null, player, target, radar);
                    h.assertTrue(beams.get(id) == paid, "Repeated selection replaced the beam");
                }
            }
            h.assertTrue(energy.getEnergyStored() == 25_000, "Beam was charged twice");
        } finally {
            beams.remove(id);
            target.discard();
        }
        h.succeed();
    }
}
