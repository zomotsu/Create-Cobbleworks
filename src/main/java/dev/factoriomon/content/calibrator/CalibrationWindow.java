package dev.factoriomon.content.calibrator;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * The {@code window} of a {@code factoriomon:calibrating} recipe: either a named window whose numbers come from
 * the server config ({@code "low"}, {@code "high"}, {@code "high_overcharged"}, {@code "high_strict"}, {@code "copper"}, {@code "copper_fine"};
 * DESIGN.md 3.2 and 20.6) or fixed numbers
 * ({@code {"min": 32, "max": 64, "exact_min": 44, "exact_max": 52}}, exact window optional).
 */
public sealed interface CalibrationWindow {
    CalibrationMath.Window resolve(CalibrationMath.Settings settings);

    /** Key used in texts: {@code low}, {@code high}, {@code high_overcharged}, {@code high_strict}, {@code copper}, {@code copper_fine} or {@code custom}. */
    String id();

    enum Named implements CalibrationWindow, StringRepresentable {
        LOW,
        HIGH,
        HIGH_STRICT,
        // 0.5.0; appended, the network codec sends the ordinal
        COPPER,
        COPPER_FINE,
        // 0.5.0 (DESIGN.md 20.7); appended
        HIGH_OVERCHARGED;

        public static final Codec<Named> CODEC = StringRepresentable.fromEnum(Named::values);

        @Override
        public CalibrationMath.Window resolve(CalibrationMath.Settings settings) {
            return switch (this) {
                case LOW -> settings.low();
                case HIGH -> settings.high();
                case HIGH_STRICT -> settings.highStrict();
                case COPPER -> settings.copper();
                case COPPER_FINE -> settings.copperFine();
                case HIGH_OVERCHARGED -> settings.highOvercharged();
            };
        }

        @Override
        public String id() {
            return getSerializedName();
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    record Fixed(CalibrationMath.Window window) implements CalibrationWindow {
        static final Codec<Fixed> CODEC = RecordCodecBuilder.<CalibrationMath.Window>create(i -> i.group(
                        Codec.intRange(1, 256).fieldOf("min").forGetter(CalibrationMath.Window::min),
                        Codec.intRange(1, 256).fieldOf("max").forGetter(CalibrationMath.Window::max),
                        Codec.intRange(1, 256).optionalFieldOf("exact_min", 256).forGetter(CalibrationMath.Window::exactMin),
                        Codec.intRange(0, 256).optionalFieldOf("exact_max", 0).forGetter(CalibrationMath.Window::exactMax))
                .apply(i, CalibrationMath.Window::new))
                .validate(w -> w.min() <= w.max() ? DataResult.success(w) : DataResult.error(() -> "window min > max: " + w))
                .xmap(Fixed::new, Fixed::window);

        @Override
        public CalibrationMath.Window resolve(CalibrationMath.Settings settings) {
            return window;
        }

        @Override
        public String id() {
            return "custom";
        }
    }

    Codec<CalibrationWindow> CODEC = Codec.either(Named.CODEC, Fixed.CODEC).xmap(
            e -> e.map(n -> n, f -> f),
            w -> w instanceof Named n ? Either.left(n) : Either.right((Fixed) w));

    StreamCodec<ByteBuf, CalibrationWindow> STREAM_CODEC = StreamCodec.of(
            (buf, w) -> {
                if (w instanceof Named n) {
                    buf.writeByte(n.ordinal());
                } else {
                    CalibrationMath.Window f = ((Fixed) w).window();
                    buf.writeByte(-1);
                    ByteBufCodecs.VAR_INT.encode(buf, f.min());
                    ByteBufCodecs.VAR_INT.encode(buf, f.max());
                    ByteBufCodecs.VAR_INT.encode(buf, f.exactMin());
                    ByteBufCodecs.VAR_INT.encode(buf, f.exactMax());
                }
            },
            buf -> {
                byte b = buf.readByte();
                if (b >= 0) {
                    return Named.values()[b];
                }
                return new Fixed(new CalibrationMath.Window(ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf)));
            });
}
