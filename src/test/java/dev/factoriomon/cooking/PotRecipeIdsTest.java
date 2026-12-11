package dev.factoriomon.cooking;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.JarURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What cooking mode CREATE takes away (DESIGN.md 17), checked against every recipe of the Cobblemon jar on the test
 * classpath: all campfire pot recipes, the seven crafting recipes of the pots, and nothing else.
 */
class PotRecipeIdsTest {
    @Test
    void pureRule() {
        assertTrue(PotRecipeIds.ofThePot("cobblemon:cooking_pot", "cobblemon:health_candy"));
        assertTrue(PotRecipeIds.ofThePot("cobblemon:cooking_pot_shapeless", null));
        assertTrue(PotRecipeIds.ofThePot("minecraft:crafting_shaped", "cobblemon:campfire_pot_red"));
        assertFalse(PotRecipeIds.ofThePot("minecraft:crafting_shaped", "cobblemon:heal_powder"));
        assertFalse(PotRecipeIds.ofThePot("cobblemon:brewing_stand", "cobblemon:potion"));
        assertFalse(PotRecipeIds.ofThePot("minecraft:crafting_special_mapcloning", null));
        assertFalse(PotRecipeIds.ofThePot("create:mixing", "cobblemon:exp_candy_xs"));
        assertEquals(7, PotRecipeIds.POT_ITEMS.size());
    }

    @Test
    void takesExactlyThePotRecipesOfCobblemon() throws IOException {
        Map<String, JsonObject> recipes = cobblemonRecipes();
        assertTrue(recipes.size() > 300, "Cobblemon jar not found: " + recipes.size());
        List<String> removed = new ArrayList<>();
        for (var e : recipes.entrySet()) {
            JsonObject r = e.getValue();
            String type = r.has("type") ? r.get("type").getAsString() : "";
            String result = r.has("result") && r.get("result").isJsonObject() && r.getAsJsonObject("result").has("id")
                    ? r.getAsJsonObject("result").get("id").getAsString() : null;
            boolean inPotFolder = e.getKey().contains("campfire_pot/");
            boolean potItem = e.getKey().matches(".*/recipe/campfire_pot_[a-z]+[.]json");
            assertEquals(inPotFolder || potItem, PotRecipeIds.ofThePot(type, result), e.getKey() + " (" + type + ")");
            if (PotRecipeIds.ofThePot(type, result)) {
                removed.add(e.getKey());
            }
        }
        // 117 pot recipes, Cobblemon's Create compatibility XS candy, the 7 pots
        assertEquals(117 + 1 + 7, removed.size(), removed.toString());
    }

    /**
     * 0.7.1: cooking mode CREATE takes the brewing stand away as well: every one of the 27 recipes of
     * {@code data/cobblemon/recipe/brewing_stand/} and nothing but them besides the pot, and no vanilla recipe type.
     */
    @Test
    void createCookingAlsoTakesTheWholeBrewingStand() throws IOException {
        assertTrue(PotRecipeIds.removedInCreateCooking("cobblemon:brewing_stand", "cobblemon:potion"));
        assertTrue(PotRecipeIds.removedInCreateCooking("cobblemon:brewing_stand", null));
        assertTrue(PotRecipeIds.removedInCreateCooking("cobblemon:cooking_pot", null));
        assertTrue(PotRecipeIds.removedInCreateCooking("minecraft:crafting_shaped", "cobblemon:campfire_pot_red"));
        assertFalse(PotRecipeIds.removedInCreateCooking("minecraft:crafting_shaped", "cobblemon:potion"));
        assertFalse(PotRecipeIds.removedInCreateCooking("minecraft:brewing", "minecraft:potion"));
        assertFalse(PotRecipeIds.removedInCreateCooking("create:mixing", "cobblemon:potion"));
        int stand = 0;
        int others = 0;
        for (var e : cobblemonRecipes().entrySet()) {
            JsonObject r = e.getValue();
            String type = r.has("type") ? r.get("type").getAsString() : "";
            String result = r.has("result") && r.get("result").isJsonObject() && r.getAsJsonObject("result").has("id")
                    ? r.getAsJsonObject("result").get("id").getAsString() : null;
            boolean inStandFolder = e.getKey().contains("/recipe/brewing_stand/");
            assertEquals(inStandFolder, type.equals("cobblemon:brewing_stand"), e.getKey());
            boolean removed = PotRecipeIds.removedInCreateCooking(type, result);
            assertEquals(inStandFolder || PotRecipeIds.ofThePot(type, result), removed, e.getKey());
            if (inStandFolder) {
                stand++;
            } else if (removed) {
                others++;
            }
        }
        assertEquals(27, stand);
        assertEquals(117 + 1 + 7, others);
    }

    private static Map<String, JsonObject> cobblemonRecipes() throws IOException {
        var url = PotRecipeIdsTest.class.getClassLoader().getResource("data/cobblemon/recipe/campfire_pot_red.json");
        assertNotNull(url);
        Map<String, JsonObject> out = new TreeMap<>();
        if (!(url.openConnection() instanceof JarURLConnection jar)) {
            return out;
        }
        try (JarFile file = new JarFile(jar.getJarFileURL().getFile().replace("%20", " ").replace("%2B", "+"))) {
            var entries = file.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                String n = entry.getName();
                if (n.startsWith("data/cobblemon/recipe/") && n.endsWith(".json")) {
                    try (var in = new InputStreamReader(file.getInputStream(entry), StandardCharsets.UTF_8)) {
                        out.put(n, JsonParser.parseReader(in).getAsJsonObject());
                    }
                }
            }
        }
        return out;
    }
}
