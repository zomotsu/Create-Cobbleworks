package dev.factoriomon.data.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * JSON pieces of recipe files in the formats of Create 6.0.10, NeoForge 21.1 and Minecraft 1.21.1 (checked against
 * the recipes shipped in those jars). Pure Gson: the recipe matrix is built and unit-tested without a game.
 */
public final class J {
    private J() {
    }

    // Item ingredients

    public static JsonObject item(String id) {
        JsonObject o = new JsonObject();
        o.addProperty("item", id);
        return o;
    }

    public static JsonObject tag(String id) {
        JsonObject o = new JsonObject();
        o.addProperty("tag", id);
        return o;
    }

    /** {@code "#ns:path"} → tag, otherwise item; {@code "a|b"} → an array, either of them (0.5.0). */
    /** Reference for {@link dev.factoriomon.content.ingredient.EmptyZygardeCubeIngredient} in {@link #ingredient}. */
    public static final String EMPTY_ZYGARDE_CUBE = "!empty_zygarde_cube";

    public static JsonElement ingredient(String ref) {
        if (ref.contains("|")) {
            JsonArray any = new JsonArray();
            for (String one : ref.split("\\|")) {
                any.add(ingredient(one));
            }
            return any;
        }
        if (ref.equals(EMPTY_ZYGARDE_CUBE)) {
            JsonObject o = new JsonObject();
            o.addProperty("type", "factoriomon:empty_zygarde_cube");
            return o;
        }
        return ref.startsWith("#") ? tag(ref.substring(1)) : item(ref);
    }

    /** NeoForge {@code neoforge:components} ingredient, not strict (DESIGN.md 11.3, rule 5). */
    public static JsonObject withComponents(String item, JsonObject components) {
        JsonObject o = new JsonObject();
        o.addProperty("type", "neoforge:components");
        o.addProperty("items", item);
        o.add("components", components);
        return o;
    }

    // Fluid ingredients (SizedFluidIngredient)

    /** {@code "#ns:path"} → fluid tag, otherwise one fluid. */
    public static JsonObject fluid(String ref, int amount) {
        JsonObject o = new JsonObject();
        if (ref.startsWith("#")) {
            o.addProperty("type", "neoforge:tag");
            o.addProperty("tag", ref.substring(1));
        } else {
            o.addProperty("type", "neoforge:single");
            o.addProperty("fluid", ref);
        }
        o.addProperty("amount", amount);
        return o;
    }

    /** Create's potion fluid of a plain bottle, as Create's own filling recipes ask for it (1.3.0). */
    public static JsonObject potion(String potion, int amount) {
        JsonObject contents = new JsonObject();
        contents.addProperty("potion", potion);
        JsonObject components = new JsonObject();
        components.addProperty("create:potion_fluid_bottle_type", "regular");
        components.add("minecraft:potion_contents", contents);
        JsonObject o = new JsonObject();
        o.addProperty("type", "neoforge:components");
        o.addProperty("amount", amount);
        o.add("components", components);
        o.addProperty("fluids", "create:potion");
        return o;
    }

    // Results

    public static JsonObject result(String id) {
        return result(id, 1, 1f);
    }

    public static JsonObject result(String id, int count) {
        return result(id, count, 1f);
    }

    /** Create {@code ProcessingOutput}; count and chance are left out at their defaults (1 and 1.0). */
    public static JsonObject result(String id, int count, float chance) {
        JsonObject o = new JsonObject();
        if (chance < 1f) {
            o.addProperty("chance", chance);
        }
        if (count != 1) {
            o.addProperty("count", count);
        }
        o.addProperty("id", id);
        return o;
    }

    public static JsonObject fluidResult(String id, int amount) {
        JsonObject o = new JsonObject();
        o.addProperty("amount", amount);
        o.addProperty("id", id);
        return o;
    }

    /** Vanilla {@code ItemStack} result ({@code {"id", "count"}}). */
    public static JsonObject stack(String id, int count) {
        JsonObject o = new JsonObject();
        if (count != 1) {
            o.addProperty("count", count);
        }
        o.addProperty("id", id);
        return o;
    }

    public static JsonObject withComponents(JsonObject result, JsonObject components) {
        result.add("components", components);
        return result;
    }

    /** {@code factoriomon:coating} component map: {@code {"factoriomon:coating": {"base": ..., "coat": ...}}}. */
    public static JsonObject coating(String base, String coat) {
        JsonObject value = new JsonObject();
        value.addProperty("base", base);
        value.addProperty("coat", coat);
        JsonObject components = new JsonObject();
        components.add("factoriomon:coating", value);
        return components;
    }

    public static JsonArray array(JsonElement... elements) {
        JsonArray a = new JsonArray();
        for (JsonElement e : elements) {
            a.add(e);
        }
        return a;
    }

    public static JsonArray ints(int... values) {
        JsonArray a = new JsonArray();
        for (int v : values) {
            a.add(v);
        }
        return a;
    }

    // Create processing recipe skeleton

    /** {@code {"type": type, "ingredients": [...], "results": [...]}} in Create's key order. */
    public static JsonObject processing(String type, JsonArray ingredients, JsonArray results) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        o.add("ingredients", ingredients);
        o.add("results", results);
        return o;
    }
}
