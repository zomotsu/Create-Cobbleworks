package dev.factoriomon.content;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

import java.util.function.IntFunction;

/**
 * What a Spout put on a wet lid: one of the seven apricorn colours (apricorn sap)
 * or a special enamel used by fan-processed lids (DESIGN.md, sections 2.4 and 4.1).
 * Append new values only at the end: the ordinal is the network id.
 */
public enum Coat implements StringRepresentable {
    RED("red", "Red apricorn sap", "Красный априсок", LidColor.RED.rgb),
    BLUE("blue", "Blue apricorn sap", "Синий априсок", LidColor.BLUE.rgb),
    YELLOW("yellow", "Yellow apricorn sap", "Жёлтый априсок", LidColor.YELLOW.rgb),
    GREEN("green", "Green apricorn sap", "Зелёный априсок", LidColor.GREEN.rgb),
    PINK("pink", "Pink apricorn sap", "Розовый априсок", LidColor.PINK.rgb),
    WHITE("white", "White apricorn sap", "Белый априсок", LidColor.WHITE.rgb),
    BLACK("black", "Black apricorn sap", "Чёрный априсок", LidColor.BLACK.rgb),
    HYDROPHOBIC("hydrophobic", "Hydrophobic enamel", "Гидрофобная эмаль", 0x5FC6D8),
    LUMINESCENT("luminescent", "Luminescent enamel", "Люминесцентная эмаль", 0xB6F27A);

    public static final Codec<Coat> CODEC = StringRepresentable.fromEnum(Coat::values);
    private static final IntFunction<Coat> BY_ID = ByIdMap.continuous(Enum::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, Coat> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Enum::ordinal);

    public final String id;
    public final String en;
    public final String ru;
    public final int rgb;

    Coat(String id, String en, String ru, int rgb) {
        this.id = id;
        this.en = en;
        this.ru = ru;
        this.rgb = rgb;
    }

    public static Coat of(LidColor color) {
        return values()[color.ordinal()];
    }

    public String translationKey() {
        return "coat.factoriomon." + id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
