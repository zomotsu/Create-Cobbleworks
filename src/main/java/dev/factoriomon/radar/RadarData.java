package dev.factoriomon.radar;

import dev.factoriomon.FactorioMon;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class RadarData {
    public record Select(int token, int mask, Set<ResourceLocation> ids) implements CustomPacketPayload {
        static final Type<Select> TYPE = new Type<>(FactorioMon.id("radar_select"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Select> CODEC = StreamCodec.of((b, p) -> {
            b.writeInt(p.token).writeByte(p.mask);
            b.writeCollection(p.ids, (buf, id) -> buf.writeResourceLocation(id));
        }, b -> new Select(b.readInt(), b.readUnsignedByte(), b.readCollection(
                FriendlyByteBuf.limitValue(HashSet::new, 512), buf -> buf.readResourceLocation())));
        public Type<Select> type() { return TYPE; }
    }

    public record Target(UUID id, BlockPos pos, ResourceLocation species, int level, int rarity, Set<String> aspects) {
        static Target read(FriendlyByteBuf b) {
            return new Target(b.readUUID(), b.readBlockPos(), b.readResourceLocation(), b.readVarInt(), b.readUnsignedByte(),
                    b.readCollection(FriendlyByteBuf.limitValue(HashSet::new, 32), buf -> buf.readUtf(128)));
        }

        static void write(FriendlyByteBuf b, Target t) {
            b.writeUUID(t.id);
            b.writeBlockPos(t.pos);
            b.writeResourceLocation(t.species);
            b.writeVarInt(t.level).writeByte(t.rarity);
            b.writeCollection(t.aspects, (buf, name) -> buf.writeUtf(name, 128));
        }
    }

    public record Batch(int token, boolean first, List<Target> targets) implements CustomPacketPayload {
        static final Type<Batch> TYPE = new Type<>(FactorioMon.id("radar_batch"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Batch> CODEC = StreamCodec.of((b, p) -> {
            b.writeInt(p.token).writeBoolean(p.first);
            b.writeCollection(p.targets, Target::write);
        }, b -> new Batch(b.readInt(), b.readBoolean(), b.readCollection(
                FriendlyByteBuf.limitValue(ArrayList::new, 12), Target::read)));
        public Type<Batch> type() { return TYPE; }
    }

    public record Mark(int token, UUID id) implements CustomPacketPayload {
        static final Type<Mark> TYPE = new Type<>(FactorioMon.id("radar_mark"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Mark> CODEC = StreamCodec.of((b, p) -> {
            b.writeInt(p.token);
            b.writeUUID(p.id);
        }, b -> new Mark(b.readInt(), b.readUUID()));
        public Type<Mark> type() { return TYPE; }
    }

    /** The map is on the screen. Until then the radar does not use energy. */
    public record Ready(int token) implements CustomPacketPayload {
        static final Type<Ready> TYPE = new Type<>(FactorioMon.id("radar_ready"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Ready> CODEC = StreamCodec.of(
                (b, p) -> b.writeInt(p.token), b -> new Ready(b.readInt()));
        public Type<Ready> type() { return TYPE; }
    }

    /** Asks who of these rare kinds can appear around the player right now. */
    public record Check(int token, int mask) implements CustomPacketPayload {
        static final Type<Check> TYPE = new Type<>(FactorioMon.id("radar_check"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Check> CODEC = StreamCodec.of(
                (b, p) -> b.writeInt(p.token).writeByte(p.mask), b -> new Check(b.readInt(), b.readUnsignedByte()));
        public Type<Check> type() { return TYPE; }
    }

    /** @param percent the share among everything that appears there */
    public record Spawn(ResourceLocation species, int rarity, float percent) {}

    /** The answer, or a step towards it: {@code step} chunks of {@link RadarSpawns#CHUNKS} are done. */
    public record Spawns(int token, int step, List<Spawn> found) implements CustomPacketPayload {
        public static final int LOW = -1;
        public static final int OFF = -2;
        /** No addon or datapack makes these kinds appear by themselves. */
        public static final int NEVER = -3;
        static final Type<Spawns> TYPE = new Type<>(FactorioMon.id("radar_spawns"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Spawns> CODEC = StreamCodec.of((b, p) -> {
            b.writeInt(p.token).writeByte(p.step);
            b.writeCollection(p.found, (buf, s) -> buf.writeResourceLocation(s.species).writeByte(s.rarity).writeFloat(s.percent));
        }, b -> new Spawns(b.readInt(), b.readByte(), b.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, 512),
                buf -> new Spawn(buf.readResourceLocation(), buf.readUnsignedByte(), buf.readFloat()))));
        public Type<Spawns> type() { return TYPE; }
    }

    /** A lost target fades out. A change of world or owner state clears the beam silently. */
    public record Beam(int entity, UUID id, BlockPos pos, ResourceLocation dimension) implements CustomPacketPayload {
        public static final int LOST = -1;
        public static final int CLEAR = -2;
        static final Type<Beam> TYPE = new Type<>(FactorioMon.id("radar_beam"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Beam> CODEC = StreamCodec.of((b, p) -> {
            b.writeInt(p.entity);
            b.writeUUID(p.id);
            b.writeBlockPos(p.pos);
            b.writeResourceLocation(p.dimension);
        }, b -> new Beam(b.readInt(), b.readUUID(), b.readBlockPos(), b.readResourceLocation()));
        public Type<Beam> type() { return TYPE; }
    }

    private RadarData() {
    }
}
