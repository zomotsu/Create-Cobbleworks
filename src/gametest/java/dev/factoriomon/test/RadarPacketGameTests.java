package dev.factoriomon.test;

import dev.factoriomon.radar.RadarServer;

import dev.factoriomon.radar.RadarData.*;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class RadarPacketGameTests {
    @GameTest(template = "empty")
    public static void radarPackets(GameTestHelper h) {
        UUID id = UUID.randomUUID();
        var pos = h.getLevel().getSharedSpawnPos();
        var species = ResourceLocation.parse("cobblemon:eevee");
        var target = new Target(id, pos, species, 42, 16, Set.of("shiny"));
        check(h, RadarServer.Window.CODEC, new RadarServer.Window(-19));
        check(h, RadarServer.Window.CODEC, new RadarServer.Window(19, true));
        check(h, Select.CODEC, new Select(19, 63, Set.of(species)));
        check(h, Batch.CODEC, new Batch(19, true, List.of(target)));
        check(h, Batch.CODEC, new Batch(19, true, List.of()));
        check(h, Ready.CODEC, new Ready(19));
        check(h, Check.CODEC, new Check(19, 15));
        check(h, Spawns.CODEC, new Spawns(19, 9, List.of(new Spawn(species, 2, 0.25f))));
        check(h, Spawns.CODEC, new Spawns(19, Spawns.OFF, List.of()));
        check(h, Mark.CODEC, new Mark(19, id));
        check(h, Beam.CODEC, new Beam(71, id, pos, h.getLevel().dimension().location()));
        h.succeed();
    }

    private static <T> void check(GameTestHelper h, StreamCodec<RegistryFriendlyByteBuf, T> codec, T value) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
        try {
            codec.encode(buf, value);
            h.assertTrue(value.equals(codec.decode(buf)) && !buf.isReadable(), "Packet round trip " + value);
        } finally {
            buf.release();
        }
    }
}
