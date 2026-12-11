package dev.factoriomon.test;

import dev.factoriomon.config.FmConfig;
import dev.factoriomon.data.recipe.FmRecipeMatrix;
import dev.factoriomon.machines.MachineRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * 0.8.0 phase 4: the five Cobblemon machines on Create's press (DESIGN.md 21). The tests follow the flag
 * {@code recipes.createMachines} the server runs with, so the run in each configuration checks that mode.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class MachineGameTests {
    private MachineGameTests() {
    }

    private static boolean on() {
        return FmConfig.on(FmConfig.COMMON.createMachines);
    }

    private static Item machine(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse("cobblemon:" + id));
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            h.fail(message);
        }
    }

    /** Off (the default): the crafting table stays and none of our pressing recipes loads. On: the other way round. */
    @GameTest(template = "empty")
    public static void createMachinesFollowTheFlag(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        for (String id : FmRecipeMatrix.MACHINES) {
            boolean pressed = manager.byKey(ResourceLocation.parse("factoriomon:compacting/machine/" + id)).isPresent();
            check(h, pressed == on(), id + ": pressing recipe present=" + pressed + ", flag=" + on());
            long table = manager.getRecipes().stream().filter(r -> r.value().getType() == RecipeType.CRAFTING)
                    .filter(r -> r.value().getResultItem(h.getLevel().registryAccess()).is(machine(id))).count();
            check(h, on() ? table == 0 : table >= 1, id + ": crafting table recipes " + table + ", flag=" + on());
        }
        if (on()) {
            check(h, MachineRecipes.lastRemoved() >= 5, "removed " + MachineRecipes.lastRemoved());
        }
        h.succeed();
    }

    /** In every mode each of the five blocks has exactly one recipe that makes it (a new Cobblemon recipe would show here). */
    @GameTest(template = "empty")
    public static void everyMachineHasExactlyOneMaker(GameTestHelper h) {
        List<String> wrong = new ArrayList<>();
        for (String id : FmRecipeMatrix.MACHINES) {
            Item item = machine(id);
            List<String> makers = new ArrayList<>();
            for (RecipeHolder<?> holder : h.getLevel().getRecipeManager().getRecipes()) {
                if (holder.value().getResultItem(h.getLevel().registryAccess()).is(item)
                        && !holder.id().getNamespace().equals("factoriomon_test")) {
                    makers.add(holder.id().toString());
                }
            }
            if (makers.size() != 1) {
                wrong.add(id + " " + makers);
            }
        }
        check(h, wrong.isEmpty(), "makers: " + wrong);
        h.succeed();
    }
}
