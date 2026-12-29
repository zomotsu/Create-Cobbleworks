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
