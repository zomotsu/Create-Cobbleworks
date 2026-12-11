package dev.factoriomon.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import dev.factoriomon.config.CookingMode;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.vat.ApothecaryBrewingRecipe;
import dev.factoriomon.content.vat.VatSeasoning;
import io.netty.buffer.Unpooled;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

/**
 * 1.0.0: the seasoning object of the vat's recipe (codec and network), and the Sinister Tea in a cup, whose components live in Create's
 * {@code ProcessingOutput}. The codec cases need Minecraft's codecs, which the unit tests do not have, so they run here.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class SeasoningGameTests {
    private SeasoningGameTests() {
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            h.fail(message.length() > 900 ? message.substring(0, 900) : message);
        }
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    @GameTest(template = "empty")
    public static void seasoningObjectCodec(GameTestHelper h) {
        VatSeasoning s = VatSeasoning.CODEC.parse(JsonOps.INSTANCE, json("{\"processors\":[\"ride_boosts\"],\"result\":\"copy_base\"}")).getOrThrow();
        check(h, s.equals(new VatSeasoning(List.of("ride_boosts"), true)), "read " + s);
        VatSeasoning dflt = VatSeasoning.CODEC.parse(JsonOps.INSTANCE, json("{\"processors\":[\"spawn_bait\",\"food_colour\"]}")).getOrThrow();
        check(h, dflt.equals(VatSeasoning.BAIT), "the result defaults to fixed: " + dflt);
        check(h, VatSeasoning.CODEC.parse(JsonOps.INSTANCE, json("{\"processors\":[]}")).error().isPresent(), "no processors is an error");
        check(h, VatSeasoning.CODEC.parse(JsonOps.INSTANCE, json("{\"processors\":[\"food\"],\"result\":\"other\"}")).error().isPresent(), "bad result");
        var unknown = VatSeasoning.CODEC.parse(JsonOps.INSTANCE, json("{\"processors\":[\"ride_boosts\",\"nope\"]}"));
        check(h, unknown.error().isPresent() && unknown.error().get().message().contains("nope"), "an unknown processor fails the parse");
        VatSeasoning many = new VatSeasoning(List.of("ingredient", "food_colour", "mob_effects"), true);
        var written = VatSeasoning.CODEC.encodeStart(JsonOps.INSTANCE, many).getOrThrow();
        check(h, VatSeasoning.CODEC.parse(JsonOps.INSTANCE, written).getOrThrow().equals(many), "writes the same object back");
        for (VatSeasoning each : List.of(VatSeasoning.BAIT, many)) {
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
            VatSeasoning.STREAM_CODEC.encode(buf, each);
            check(h, VatSeasoning.STREAM_CODEC.decode(buf).equals(each) && buf.readableBytes() == 0, "stream round trip of " + each);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void oldBaitFlagStillReads(GameTestHelper h) {
        JsonObject body = json("{\"bait_seasoning\":true,\"ingredients\":[{\"item\":\"cobblemon:poke_bait\"},{\"tag\":\"cobblemon:recipe_filters/bait_seasoning\"}],\"min_tier\":1,\"processing_time\":100,\"results\":[{\"id\":\"cobblemon:poke_bait\"}],\"water\":0}");
        var codec = ApothecaryBrewingRecipe.CODEC.codec();
        ApothecaryBrewingRecipe old = codec.parse(JsonOps.INSTANCE, body).getOrThrow();
        check(h, VatSeasoning.BAIT.equals(old.seasoning()), "bait_seasoning is the old name of the bait seasoning: " + old.seasoning());
        JsonObject both = body.deepCopy();
        both.add("seasoning", json("{\"processors\":[\"food\"]}"));
        check(h, codec.parse(JsonOps.INSTANCE, both).error().isPresent(), "bait_seasoning and seasoning together are an error");
        JsonObject unknown = body.deepCopy();
        unknown.remove("bait_seasoning");
        unknown.add("seasoning", json("{\"processors\":[\"nope\"]}"));
        check(h, codec.parse(JsonOps.INSTANCE, unknown).error().isPresent(), "an unknown processor fails the recipe");
        h.succeed();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Recipe<?> roundTrip(GameTestHelper h, Recipe<?> recipe) {
        RecipeSerializer serializer = recipe.getSerializer();
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
        serializer.streamCodec().encode(buf, recipe);
        return (Recipe<?>) serializer.streamCodec().decode(buf);
    }

    @GameTest(template = "empty")
    public static void seasonedVatRecipesTravelTheNetwork(GameTestHelper h) {
        if (FmConfig.cookingMode() != CookingMode.CREATE) {
            h.succeed();
            return;
        }
        var manager = h.getLevel().getRecipeManager();
        int seen = 0;
        for (String family : List.of("aprijuice", "sinister_tea", "poke_snack")) {
            for (int n = 1; n <= 3; n++) {
                var id = ResourceLocation.fromNamespaceAndPath("factoriomon", "apothecary_brewing/" + family + "_seasoned_" + n);
                RecipeHolder<?> holder = manager.byKey(id).orElse(null);
                check(h, holder != null, id + " is missing");
                ApothecaryBrewingRecipe r = (ApothecaryBrewingRecipe) holder.value();
                check(h, r.seasoned() && r.seasoning().copyBase(), id + " must copy its base");
                ApothecaryBrewingRecipe copy = (ApothecaryBrewingRecipe) roundTrip(h, r);
                check(h, r.seasoning().equals(copy.seasoning()), id + " lost its seasoning on the network: " + copy.seasoning());
                check(h, r.getIngredients().size() == copy.getIngredients().size(), id + " lost ingredients");
                seen++;
            }
        }
        check(h, seen == 9, "seen " + seen);
        h.succeed();
    }

    /** Cups: {@code custom_model_data} (unremarkable 3, masterpiece 2) and {@code food.using_converts_to} = the cup, from the manager and after the network. */
    @GameTest(template = "empty")
    public static void teaInCupKeepsItsComponents(GameTestHelper h) {
        if (FmConfig.cookingMode() != CookingMode.CREATE) {
            h.succeed();
            return;
        }
        var manager = h.getLevel().getRecipeManager();
        Map<String, Integer> cups = Map.of("unremarkable_teacup", 3, "masterpiece_teacup", 2);
        for (var cup : cups.entrySet()) {
            for (String suffix : List.of("", "_with_milk")) {
                var id = ResourceLocation.fromNamespaceAndPath("factoriomon", "mixing/sinister_tea_" + cup.getKey() + suffix);
                RecipeHolder<?> holder = manager.byKey(id).orElse(null);
                check(h, holder != null, id + " is missing");
                ProcessingRecipe<?, ?> recipe = (ProcessingRecipe<?, ?>) holder.value();
                checkTea(h, "manager " + id, recipe, cup.getKey(), cup.getValue());
                checkTea(h, "network " + id, (ProcessingRecipe<?, ?>) roundTrip(h, recipe), cup.getKey(), cup.getValue());
            }
        }
        h.succeed();
    }

    private static void checkTea(GameTestHelper h, String where, ProcessingRecipe<?, ?> recipe, String cup, int model) {
        check(h, recipe.getRollableResults().size() == 1, where + ": one result");
        ItemStack tea = recipe.getRollableResults().get(0).getStack();
        check(h, tea.getItem().builtInRegistryHolder().key().location().toString().equals("cobblemon:sinister_tea"), where + ": " + tea);
        var cmd = tea.get(DataComponents.CUSTOM_MODEL_DATA);
        check(h, cmd != null && cmd.value() == model, where + ": custom_model_data " + cmd);
        var food = tea.get(DataComponents.FOOD);
        check(h, food != null, where + ": no food component");
        var back = food.usingConvertsTo();
        check(h, back.isPresent() && back.get().getItem().builtInRegistryHolder().key().location().toString().equals("cobblemon:" + cup),
                where + ": using_converts_to " + back);
    }
}
