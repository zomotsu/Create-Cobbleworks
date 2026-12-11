package dev.factoriomon.content.vat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;
import java.util.function.Predicate;

/**
 * 1.0.0 (PLAN_100 1): the generalised seasoning of the Apothecary Vat. The inputs after the first are seasonings; the vat applies the named
 * processors of Cobblemon's pot ({@code SeasoningProcessor}, by the same names as in the pot's JSON) to the result, in the given order.
 *
 * <pre>{@code
 * "seasoning": {
 *   "processors": ["ride_boosts"],
 *   "result": "copy_base"      // or "fixed" (the default): the result is the one of "results"
 * }
 * }</pre>
 * {@code copy_base}: the result is one copy of the first input (all of its components) with the seasonings written into it; "results" holds
 * an example for JEI. {@code fixed}: a fresh stack of "results" is seasoned (the Poké Bait of 0.9.0).
 * <p>
 * The old flag {@code "bait_seasoning": true} is read as {@link #BAIT}. Whether a processor name exists is decided by Cobblemon's registry,
 * which this package must not import: {@link #setProcessorCheck} receives the test from {@code compat.cobblemon.CobblemonSeasoning}
 * when the mod starts, and an unknown name fails the parse of the recipe (never a silent skip).
 *
 * @param processors names of the processors, at least one
 * @param copyBase   whether the result is a copy of the first input
 */
public record VatSeasoning(List<String> processors, boolean copyBase) {
    /** The seasoned Poké Bait of 0.9.0: what {@code "bait_seasoning": true} means. */
    public static final VatSeasoning BAIT = new VatSeasoning(List.of("spawn_bait", "food_colour"), false);

    private static volatile Predicate<String> knownProcessor = name -> true;

    public VatSeasoning {
        processors = List.copyOf(processors);
    }

    /** Called once by the mod with the check against Cobblemon's registry; until then every name is accepted (unit tests). */
    public static void setProcessorCheck(Predicate<String> check) {
        knownProcessor = check;
    }

    private static DataResult<String> checked(String name) {
        return knownProcessor.test(name) ? DataResult.success(name) : DataResult.error(() -> "Unknown seasoning processor '" + name + "'");
    }

    private static DataResult<Boolean> copyBase(String result) {
        return switch (result) {
            case "copy_base" -> DataResult.success(true);
            case "fixed" -> DataResult.success(false);
            default -> DataResult.error(() -> "seasoning.result must be 'copy_base' or 'fixed', got '" + result + "'");
        };
    }

    public static final Codec<VatSeasoning> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.flatXmap(VatSeasoning::checked, VatSeasoning::checked).listOf().validate(list -> list.isEmpty()
                    ? DataResult.error(() -> "seasoning.processors is empty") : DataResult.success(list)).fieldOf("processors")
                    .forGetter(VatSeasoning::processors),
            Codec.STRING.flatXmap(VatSeasoning::copyBase, b -> DataResult.success(b ? "copy_base" : "fixed"))
                    .optionalFieldOf("result", false).forGetter(VatSeasoning::copyBase)
    ).apply(i, VatSeasoning::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, VatSeasoning> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), VatSeasoning::processors,
            ByteBufCodecs.BOOL, VatSeasoning::copyBase,
            VatSeasoning::new);
}
