package dev.factoriomon.content.calibrator;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllDataComponents;
import dev.factoriomon.registry.FmRecipes;
import dev.factoriomon.registry.FmTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

/**
 * {@code factoriomon:calibrating} (DESIGN.md 3.4). One uncalibrated ball in, {@code yield[L]} finished balls or
 * one piece of scrap out, where L is the number of levers met (0–3).
 *
 * <pre>{@code
 * {
 *   "type": "factoriomon:calibrating",
 *   "ingredient": { "item": "factoriomon:unfinished_great_ball" },
 *   "result": { "id": "cobblemon:great_ball" },
 *   "window": "high",                // or {"min": 192, "max": 256, "exact_min": 196, "exact_max": 208}
 *   "yield": [2, 3, 3, 4],
 *   "scrap_chance": 0.15,
 *   "scrap": { "id": "factoriomon:deformed_iron_casing" },
 *   "overspeed": "reject",           // or "destroy": above the window the ball becomes scrap
 *   "processing_time": 60,           // optional; 0 = LOW 100 / HIGH 60 / elite 200 ticks
 *   "elite": false,                  // optional; elite balls never give scrap
 *   "zero_scrap_levers": 2,          // optional, 1..3, default 3: levers that bring scrap to 0 (0.3.0)
 *   "dupe": false                    // optional, default true; false: always one ball, whatever yield, levers
 *                                    // and the yield scale of the config say (0.3.0)
 * }
 * }</pre>
 * A stack that still carries Create's {@code sequenced_assembly} component (a ball half way through its
 * assembly) never matches.
 */
public final class CalibratingRecipe implements Recipe<SingleRecipeInput> {
    public enum OverspeedMode implements StringRepresentable {
        REJECT(CalibrationMath.Overspeed.REJECT),
        DESTROY(CalibrationMath.Overspeed.DESTROY);

        public static final Codec<OverspeedMode> CODEC = StringRepresentable.fromEnum(OverspeedMode::values);
        public final CalibrationMath.Overspeed math;

        OverspeedMode(CalibrationMath.Overspeed math) {
            this.math = math;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Ingredient ingredient;
    private final ItemStack result;
    private final CalibrationWindow window;
    private final List<Integer> yields;
    private final float scrapChance;
    private final ItemStack scrap;
    private final OverspeedMode overspeed;
    private final int processingTime;
    private final boolean elite;
    private final int zeroScrapLevers;
    private final boolean dupe;

    public CalibratingRecipe(Ingredient ingredient, ItemStack result, CalibrationWindow window, List<Integer> yields,
                             float scrapChance, ItemStack scrap, OverspeedMode overspeed, int processingTime, boolean elite) {
        this(ingredient, result, window, yields, scrapChance, scrap, overspeed, processingTime, elite, CalibrationMath.LEVERS, true);
    }

    public CalibratingRecipe(Ingredient ingredient, ItemStack result, CalibrationWindow window, List<Integer> yields,
                             float scrapChance, ItemStack scrap, OverspeedMode overspeed, int processingTime, boolean elite,
                             int zeroScrapLevers, boolean dupe) {
        this.ingredient = ingredient;
        this.result = result;
        this.window = window;
        this.yields = List.copyOf(yields);
        this.scrapChance = scrapChance;
        this.scrap = scrap;
        this.overspeed = overspeed;
        this.processingTime = processingTime;
        this.elite = elite;
        this.zeroScrapLevers = zeroScrapLevers;
        this.dupe = dupe;
    }

    // Accessors

    public Ingredient ingredient() {
        return ingredient;
    }

    public ItemStack result() {
        return result.copy();
    }

    public CalibrationWindow window() {
        return window;
    }

    public int[] yields() {
        return yields.stream().mapToInt(Integer::intValue).toArray();
    }

    public float scrapChance() {
        return scrapChance;
    }

    public ItemStack scrap() {
        return scrap.copy();
    }

    public OverspeedMode overspeed() {
        return overspeed;
    }

    /** Ticks set by the recipe; 0 means the default of its window. */
    public int processingTime() {
        return processingTime;
    }

    public boolean elite() {
        return elite;
    }

    /** Levers (1..3) that bring scrap to 0. */
    public int zeroScrapLevers() {
        return zeroScrapLevers;
    }

    /** False: one ball per calibration, whatever the levers and the yield scale. */
    public boolean dupe() {
        return dupe;
    }

    /** Scrap chance with {@code levers} met, after the server settings. */
    public double scrapChanceAt(int levers, CalibrationMath.Settings settings, ItemStack input) {
        return CalibrationMath.scrapChance(scrapChance, levers, zeroScrapLevers, settings.scrapMultiplier(),
                settings.scrapEnabled(), isElite(input));
    }

    /** Balls (times the result count) with {@code levers} met, after the server settings. */
    public int yieldAt(int levers, CalibrationMath.Settings settings) {
        return CalibrationMath.yield(yields(), levers, settings.yieldScale(), settings.yieldLevers(), dupe) * result.getCount();
    }

    /** Elite by the recipe flag or by the {@code factoriomon:elite_balls} tag on the input. */
    public boolean isElite(ItemStack input) {
        return elite || input.is(FmTags.ELITE_BALLS);
    }

    public int ticks(CalibrationMath.Settings settings, ItemStack input) {
        return CalibrationMath.processingTime(processingTime, window.resolve(settings).heavy(), isElite(input), settings.timeMultiplier());
    }

    // Recipe

    public static boolean isAssembling(ItemStack stack) {
        return stack.has(AllDataComponents.SEQUENCED_ASSEMBLY);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        ItemStack stack = input.item();
        return !isAssembling(stack) && ingredient.test(stack);
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, ingredient);
    }

    /** Not a crafting-book recipe: keeps the client recipe book from logging an unknown category. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FmRecipes.CALIBRATING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return FmRecipes.CALIBRATING.get();
    }

    // Serialization

    private static final Codec<List<Integer>> YIELD_CODEC = Codec.intRange(1, 64).listOf().validate(list ->
            list.size() == CalibrationMath.LEVERS + 1 ? DataResult.success(list)
                    : DataResult.error(() -> "yield needs 4 values (levers 0..3), got " + list));

    public static final MapCodec<CalibratingRecipe> CODEC = RecordCodecBuilder.<CalibratingRecipe>mapCodec(i -> i.group(
                    Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(r -> r.ingredient),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result),
                    CalibrationWindow.CODEC.fieldOf("window").forGetter(r -> r.window),
                    YIELD_CODEC.fieldOf("yield").forGetter(r -> r.yields),
                    Codec.floatRange(0, 1).optionalFieldOf("scrap_chance", 0f).forGetter(r -> r.scrapChance),
                    ItemStack.STRICT_CODEC.optionalFieldOf("scrap", ItemStack.EMPTY).forGetter(r -> r.scrap),
                    OverspeedMode.CODEC.optionalFieldOf("overspeed", OverspeedMode.REJECT).forGetter(r -> r.overspeed),
                    Codec.intRange(0, 72000).optionalFieldOf("processing_time", 0).forGetter(r -> r.processingTime),
                    Codec.BOOL.optionalFieldOf("elite", false).forGetter(r -> r.elite),
                    Codec.intRange(1, CalibrationMath.LEVERS).optionalFieldOf("zero_scrap_levers", CalibrationMath.LEVERS)
                            .forGetter(r -> r.zeroScrapLevers),
                    Codec.BOOL.optionalFieldOf("dupe", true).forGetter(r -> r.dupe))
            .apply(i, CalibratingRecipe::new))
            .validate(r -> r.scrap.isEmpty() && (r.scrapChance > 0 || r.overspeed == OverspeedMode.DESTROY)
                    ? DataResult.error(() -> "calibrating: scrap_chance > 0 or overspeed=destroy needs a scrap item")
                    : DataResult.success(r));

    public static final StreamCodec<RegistryFriendlyByteBuf, CalibratingRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, r) -> {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.ingredient);
                ItemStack.STREAM_CODEC.encode(buf, r.result);
                CalibrationWindow.STREAM_CODEC.encode(buf, r.window);
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).encode(buf, r.yields);
                buf.writeFloat(r.scrapChance);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, r.scrap);
                buf.writeByte(r.overspeed.ordinal());
                ByteBufCodecs.VAR_INT.encode(buf, r.processingTime);
                buf.writeBoolean(r.elite);
                ByteBufCodecs.VAR_INT.encode(buf, r.zeroScrapLevers);
                buf.writeBoolean(r.dupe);
            },
            buf -> new CalibratingRecipe(
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buf),
                    ItemStack.STREAM_CODEC.decode(buf),
                    CalibrationWindow.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).decode(buf),
                    buf.readFloat(),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    OverspeedMode.values()[buf.readByte()],
                    ByteBufCodecs.VAR_INT.decode(buf),
                    buf.readBoolean(),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    buf.readBoolean()));

    public static final class Serializer implements RecipeSerializer<CalibratingRecipe> {
        @Override
        public MapCodec<CalibratingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CalibratingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
