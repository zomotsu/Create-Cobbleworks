package dev.factoriomon.content.vat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.factoriomon.registry.FmRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@code factoriomon:apothecary_brewing} (0.7.0, DESIGN.md 22): the Apothecary Vat's recipe.
 *
 * <pre>{@code
 * {
 *   "type": "factoriomon:apothecary_brewing",
 *   "ingredients": [ { "item": "cobblemon:medicinal_brew" }, { "item": "cobblemon:sitrus_berry" } ],
 *   "water": 100,                // mB of water per batch, 0..4000
 *   "processing_time": 200,      // ticks at tier I and 128 RPM
 *   "min_tier": 1,               // the lowest power tier, 1..6 (0.9.0; before 1..3)
 *   "seasoning": { "processors": ["ride_boosts"], "result": "copy_base" },  // optional (1.0.0, {@link VatSeasoning}): the inputs after the first are seasonings
 *   "bait_seasoning": false,     // optional (0.9.0): the old way to write the seasoned Poké Bait, read as {@link VatSeasoning#BAIT}
 *   "results": [ { "id": "cobblemon:hyper_potion" } ]
 * }
 * }</pre>
 * It matches only when the vat holds exactly k copies of the ingredients ({@link VatMatching}).
 */
public final class ApothecaryBrewingRecipe implements Recipe<ApothecaryBrewingRecipe.Input> {
    private final List<Ingredient> ingredients;
    private final int water;
    private final int processingTime;
    private final int minTier;
    @Nullable
    private final VatSeasoning seasoning;
    private final List<ItemStack> results;

    public ApothecaryBrewingRecipe(List<Ingredient> ingredients, int water, int processingTime, int minTier, @Nullable VatSeasoning seasoning,
                                   List<ItemStack> results) {
        this.ingredients = List.copyOf(ingredients);
        this.water = water;
        this.processingTime = processingTime;
        this.minTier = minTier;
        this.seasoning = seasoning;
        this.results = List.copyOf(results);
    }

    public ApothecaryBrewingRecipe(List<Ingredient> ingredients, int water, int processingTime, int minTier, List<ItemStack> results) {
        this(ingredients, water, processingTime, minTier, (VatSeasoning) null, results);
    }

    /** The vat's input slots as a recipe input. */
    public record Input(List<ItemStack> stacks) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return stacks.get(index);
        }

        @Override
        public int size() {
            return stacks.size();
        }
    }

    public List<Ingredient> ingredientList() {
        return ingredients;
    }

    public int water() {
        return water;
    }

    public int processingTime() {
        return processingTime;
    }

    public int minTier() {
        return minTier;
    }

    /** The seasoning of the recipe (the inputs after the first are seasonings written into the result), or {@code null}. */
    @Nullable
    public VatSeasoning seasoning() {
        return seasoning;
    }

    public boolean seasoned() {
        return seasoning != null;
    }

    public List<ItemStack> results() {
        List<ItemStack> copy = new ArrayList<>();
        results.forEach(s -> copy.add(s.copy()));
        return copy;
    }

    /** Exactly k copies of the ingredients, or {@link VatMatching.Match#NONE}. */
    public VatMatching.Match match(List<ItemStack> stacks) {
        List<Integer> counts = stacks.stream().map(ItemStack::getCount).toList();
        return VatMatching.match(ingredients, stacks, counts, (ing, stack) -> !stack.isEmpty() && ing.test(stack));
    }

    /** Whether the item fits one of the ingredients. */
    public boolean takes(ItemStack stack) {
        return ingredients.stream().anyMatch(i -> i.test(stack));
    }

    @Override
    public boolean matches(Input input, Level level) {
        return match(input.stacks()).matches();
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return results.get(0).copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return results.get(0).copy();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.addAll(ingredients);
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FmRecipes.APOTHECARY_BREWING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return FmRecipes.APOTHECARY_BREWING.get();
    }

    // Serialization

    private static final Codec<List<Ingredient>> INGREDIENTS = Ingredient.CODEC_NONEMPTY.listOf().validate(list ->
            list.isEmpty() || list.size() > VatMath.INPUT_SLOTS
                    ? DataResult.error(() -> "1.." + VatMath.INPUT_SLOTS + " ingredients, got " + list.size())
                    : DataResult.success(list));
    private static final Codec<List<ItemStack>> RESULTS = ItemStack.STRICT_CODEC.listOf().validate(list ->
            list.isEmpty() || list.size() > VatMath.OUTPUT_SLOTS
                    ? DataResult.error(() -> "1.." + VatMath.OUTPUT_SLOTS + " results, got " + list.size())
                    : DataResult.success(list));

    /** The recipe as written: the old flag {@code bait_seasoning} and the new object {@code seasoning} side by side, merged by {@link #CODEC}. */
    private record Raw(List<Ingredient> ingredients, int water, int time, int tier, Optional<VatSeasoning> seasoning, boolean bait,
                       List<ItemStack> results) {
    }

    private static final MapCodec<Raw> RAW = RecordCodecBuilder.mapCodec(i -> i.group(
            INGREDIENTS.fieldOf("ingredients").forGetter(Raw::ingredients),
            Codec.intRange(0, VatMath.TANK).optionalFieldOf("water", 0).forGetter(Raw::water),
            Codec.intRange(1, 72_000).fieldOf("processing_time").forGetter(Raw::time),
            Codec.intRange(1, VatMath.MAX_RECIPE_TIER).optionalFieldOf("min_tier", 1).forGetter(Raw::tier),
            VatSeasoning.CODEC.optionalFieldOf("seasoning").forGetter(Raw::seasoning),
            Codec.BOOL.optionalFieldOf("bait_seasoning", false).forGetter(Raw::bait),
            RESULTS.fieldOf("results").forGetter(Raw::results)
    ).apply(i, Raw::new));

    public static final MapCodec<ApothecaryBrewingRecipe> CODEC = RAW.flatXmap(
            raw -> {
                if (raw.bait() && raw.seasoning().isPresent()) {
                    return DataResult.error(() -> "'bait_seasoning' and 'seasoning' together: write only 'seasoning'");
                }
                VatSeasoning seasoning = raw.seasoning().orElse(raw.bait() ? VatSeasoning.BAIT : null);
                return DataResult.success(new ApothecaryBrewingRecipe(raw.ingredients(), raw.water(), raw.time(), raw.tier(), seasoning,
                        raw.results()));
            },
            r -> DataResult.success(new Raw(r.ingredients, r.water, r.processingTime, r.minTier, Optional.ofNullable(r.seasoning), false,
                    r.results)));

    public static final StreamCodec<RegistryFriendlyByteBuf, ApothecaryBrewingRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, r) -> {
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.ingredients);
                ByteBufCodecs.VAR_INT.encode(buf, r.water);
                ByteBufCodecs.VAR_INT.encode(buf, r.processingTime);
                ByteBufCodecs.VAR_INT.encode(buf, r.minTier);
                ByteBufCodecs.BOOL.encode(buf, r.seasoning != null);
                if (r.seasoning != null) {
                    VatSeasoning.STREAM_CODEC.encode(buf, r.seasoning);
                }
                ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.results);
            },
            buf -> {
                List<Ingredient> ingredients = Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf);
                int water = ByteBufCodecs.VAR_INT.decode(buf);
                int time = ByteBufCodecs.VAR_INT.decode(buf);
                int tier = ByteBufCodecs.VAR_INT.decode(buf);
                VatSeasoning seasoning = ByteBufCodecs.BOOL.decode(buf) ? VatSeasoning.STREAM_CODEC.decode(buf) : null;
                return new ApothecaryBrewingRecipe(ingredients, water, time, tier, seasoning,
                        ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf));
            });

    public static final class Serializer implements RecipeSerializer<ApothecaryBrewingRecipe> {
        @Override
        public MapCodec<ApothecaryBrewingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ApothecaryBrewingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
