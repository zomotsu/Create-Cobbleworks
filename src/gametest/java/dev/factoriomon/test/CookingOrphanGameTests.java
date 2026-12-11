package dev.factoriomon.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import dev.factoriomon.config.CookingMode;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.vat.ApothecaryBrewingRecipe;
import dev.factoriomon.cooking.PotRecipeIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.zip.ZipFile;

/**
 * 1.0.0, phase A.2: the unit test {@code noCookingOrphansInCreateMode} reads the recipe files; this one reads what the server really loaded,
 * after {@code CobblemonPots.switchOff}, {@code RecipeRemovals} and the conditions of the datapack. Every item that a pot or stand recipe
 * of Cobblemon's jar makes has to be the result of at least one recipe in the {@code RecipeManager} (a seasoning step of the vat does not
 * count: it only turns an item that already exists). In mode POT the pot makes them all and the test only checks that it saw them.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class CookingOrphanGameTests {
    private CookingOrphanGameTests() {
    }

    /** Result items (id -> the pot or stand recipes) of Cobblemon's jar: the root {@code result} of every pot and brewing stand recipe. */
    static Map<String, List<String>> potResults() throws Exception {
        Path jar = ModList.get().getModFileById("cobblemon").getFile().getFilePath();
        Map<String, List<String>> wanted = new TreeMap<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                String name = entry.getName();
                if (!name.startsWith("data/cobblemon/recipe/") || !name.endsWith(".json")) {
                    continue;
                }
                JsonObject body;
                try (var in = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8)) {
                    body = JsonParser.parseReader(in).getAsJsonObject();
                }
                String type = body.has("type") ? body.get("type").getAsString() : "";
                if (!PotRecipeIds.RECIPE_TYPES.contains(type) && !PotRecipeIds.BREWING_STAND_TYPE.equals(type)) {
                    continue;
                }
                JsonElement result = body.get("result");
                if (result != null && result.isJsonObject() && result.getAsJsonObject().has("id")) {
                    wanted.computeIfAbsent(result.getAsJsonObject().get("id").getAsString(), k -> new ArrayList<>()).add(name);
                }
            }
        }
        return wanted;
    }

    /** The items a loaded recipe makes: every rollable result of a Create processing recipe, else its result item. */
    static Set<String> resultsOf(RecipeHolder<?> holder, net.minecraft.core.HolderLookup.Provider access) {
        Set<String> ids = new TreeSet<>();
        try {
            if (holder.value() instanceof ProcessingRecipe<?, ?> p) {
                p.getRollableResults().forEach(r -> ids.add(String.valueOf(BuiltInRegistries.ITEM.getKey(r.getStack().getItem()))));
            }
            var stack = holder.value().getResultItem(access);
            if (stack != null && !stack.isEmpty()) {
                ids.add(String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem())));
            }
        } catch (RuntimeException ignored) {
            // a recipe without a plain result (special recipes): it makes nothing we could count
        }
        return ids;
    }

    @GameTest(template = "empty")
    public static void everyPotResultHasALiveRecipe(GameTestHelper h) throws Exception {
        Map<String, List<String>> wanted = potResults();
        if (wanted.size() < 60) {
            h.fail("only " + wanted.size() + " pot and stand results found in Cobblemon's jar");
            return;
        }
        // vanilla suspicious stew is a special crafting recipe (flower, two mushrooms, bowl): the recipe has no fixed result item to read
        Set<String> live = new TreeSet<>(Set.of("minecraft:suspicious_stew"));
        var access = h.getLevel().registryAccess();
        for (RecipeHolder<?> holder : h.getLevel().getRecipeManager().getRecipes()) {
            if (holder.value() instanceof ApothecaryBrewingRecipe vat && vat.seasoned()) {
                continue;
            }
            live.addAll(resultsOf(holder, access));
        }
        if (FmConfig.cookingMode() != CookingMode.CREATE) {
            // mode POT: the pot is loaded and makes every one of them
            h.succeed();
            return;
        }
        List<String> orphans = new ArrayList<>();
        wanted.forEach((id, recipes) -> {
            if (!live.contains(id)) {
                orphans.add(id.replace("cobblemon:", ""));
            }
        });
        if (!orphans.isEmpty()) {
            String text = orphans.size() + " orphans in cooking mode CREATE (held " + FmConfig.heldItemMode() + "): " + orphans;
            h.fail(text.length() > 900 ? text.substring(0, 900) + "..." : text);
            return;
        }
        h.succeed();
    }
}
