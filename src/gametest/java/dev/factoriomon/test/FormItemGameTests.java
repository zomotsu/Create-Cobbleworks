package dev.factoriomon.test;

import dev.factoriomon.config.FmConfig;
import dev.factoriomon.config.HeldItemMode;
import dev.factoriomon.helditems.FormItemIds;
import dev.factoriomon.helditems.HeldItemIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The form line of 1.3.0 with the real Mega Showdown (nothing to check without it); its assemblies are walked in RecipeGameTests. */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class FormItemGameTests {
    private FormItemGameTests() {
    }

    /** Every item of both lists exists, and has a Create recipe: the line in any held item mode, the former table items in CREATE. */
    @GameTest(template = "empty")
    public static void everyFormItemHasACreateRecipe(GameTestHelper h) {
        if (!ModList.get().isLoaded(HeldItemIds.MEGA_SHOWDOWN)) {
            h.succeed();
            return;
        }
        boolean create = FmConfig.heldItemMode() == HeldItemMode.CREATE;
        Set<Item> onCreate = new HashSet<>(), onTable = new HashSet<>();
        for (RecipeHolder<?> holder : h.getLevel().getRecipeManager().getRecipes()) {
            String type = String.valueOf(BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer()));
            Set<Item> to = type.startsWith("create:") ? onCreate : HeldItemIds.REMOVED_TYPES.contains(type) ? onTable : null;
            if (to != null) {
                to.add(result(h, holder.value()).getItem());
            }
        }
        List<String> bad = new ArrayList<>();
        for (String id : FormItemIds.LINE) {
            Item item = item(id);
            if (item == Items.AIR || !onCreate.contains(item) || onTable.contains(item)) {
                bad.add(id);
            }
        }
        for (String id : FormItemIds.FROM_TABLE) {
            Item item = item(id);
            if (item == Items.AIR || onCreate.contains(item) != create || onTable.contains(item) == create) {
                bad.add(id);
            }
        }
        if (bad.isEmpty()) {
            h.succeed();
        } else {
            h.fail("missing, without a Create recipe or on the wrong side in " + FmConfig.heldItemMode() + ": " + bad);
        }
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static ItemStack result(GameTestHelper h, Recipe<?> recipe) {
        try {
            return recipe.getResultItem(h.getLevel().registryAccess());
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }
}
