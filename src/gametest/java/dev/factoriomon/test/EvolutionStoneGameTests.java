package dev.factoriomon.test;

import com.simibubi.create.AllRecipeTypes;
import dev.factoriomon.config.FmConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** 0.8.0 phase 3: evolution stones on Create (DESIGN.md 21); the tests follow the flag the server runs with. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class EvolutionStoneGameTests {
    private EvolutionStoneGameTests() {
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            h.fail(message);
        }
    }

    private static List<ResourceLocation> stoneRecipes(GameTestHelper h) {
        List<ResourceLocation> found = new ArrayList<>();
        for (RecipeHolder<?> holder : h.getLevel().getRecipeManager().getRecipes()) {
            if (holder.id().getNamespace().equals("factoriomon") && holder.id().getPath().contains("evolution_stone/")) {
                found.add(holder.id());
            }
        }
        return found;
    }

    @GameTest(template = "empty")
    public static void stoneRecipesFollowTheFlagAndTheMods(GameTestHelper h) {
        var found = stoneRecipes(h);
        if (!FmConfig.on(FmConfig.COMMON.evolutionStones)) {
            check(h, found.isEmpty(), "stone recipes with the flag off: " + found);
            h.succeed();
            return;
        }
        boolean ms = ModList.get().isLoaded("mega_showdown");
        boolean dp = ModList.get().isLoaded("create_dragons_plus");
        long meteorid = found.stream().filter(id -> id.getPath().contains("meteorid")).count();
        check(h, meteorid == (ms ? 10 : 0), "meteorid recipes " + meteorid + " with Mega Showdown=" + ms);
        check(h, found.stream().anyMatch(id -> id.getPath().startsWith("crushing/")), "no crushing recipes");
        boolean freezing = found.stream().anyMatch(id -> id.getPath().startsWith("freezing/"));
        boolean ending = found.stream().anyMatch(id -> id.getPath().startsWith("ending/"));
        check(h, freezing == (dp && FmConfig.on(FmConfig.COMMON.useDragonsPlusFreezing)), "freezing stone recipe=" + freezing);
        check(h, ending == (dp && FmConfig.on(FmConfig.COMMON.useDragonsPlusEnding)), "ending stone recipe=" + ending);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void crushingMoonOreYieldsMoonStone(GameTestHelper h) {
        if (!FmConfig.on(FmConfig.COMMON.evolutionStones)) {
            h.succeed();
            return;
        }
        ItemStack ore = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("cobblemon:moon_stone_ore")));
        var recipe = h.getLevel().getRecipeManager()
                .getRecipeFor(AllRecipeTypes.CRUSHING.getType(), new SingleRecipeInput(ore), h.getLevel());
        check(h, recipe.isPresent(), "no crushing recipe for the moon stone ore");
        var results = recipe.get().value().getResultItem(h.getLevel().registryAccess());
        check(h, results.is(BuiltInRegistries.ITEM.get(ResourceLocation.parse("cobblemon:moon_stone"))), "first result " + results);
        h.succeed();
    }
}
