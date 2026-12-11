package dev.factoriomon.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

/**
 * Data component {@code factoriomon:coating} of the single wet lid item:
 * the lid it was poured on ({@code base}) and what was poured ({@code coat}).
 * JSON: {@code {"base": "factoriomon:blank_ball_lid", "coat": "red"}}.
 */
public record Coating(Item base, Coat coat) {
    public static final Codec<Coating> CODEC = RecordCodecBuilder.create(i -> i.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("base").forGetter(Coating::base),
            Coat.CODEC.fieldOf("coat").forGetter(Coating::coat)
    ).apply(i, Coating::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Coating> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), Coating::base,
            Coat.STREAM_CODEC, Coating::coat,
            Coating::new);

    public static Coating of(ItemLike base, Coat coat) {
        return new Coating(base.asItem(), coat);
    }
}
