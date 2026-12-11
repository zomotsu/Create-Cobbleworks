package dev.factoriomon.machines;

import com.mojang.logging.LogUtils;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.registry.FmTags;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Takes the crafting table recipes of Cobblemon's PC, Healing Machine, Fossil Analyzer, Monitor and Restoration Tank
 * away when {@code recipes.createMachines} is on (0.8.0), as {@code HeldItemRecipes} does for held items: a reload
 * listener added after the vanilla ones puts back the recipes without every {@code minecraft:crafting} recipe whose result
 * is in the tag {@code factoriomon:create_mode/machines}. Our pressing recipes are of another type and stay. The tag is read
 * from the condition context of this reload, not from the registries, which still hold the previous tags.
 */
public final class MachineRecipes {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile int lastRemoved = -1;

    private MachineRecipes() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(MachineRecipes::addReloadListener);
    }

    private static void addReloadListener(AddReloadListenerEvent event) {
        RecipeManager recipes = event.getServerResources().getRecipeManager();
        HolderLookup.Provider lookup = event.getRegistryAccess();
        ICondition.IContext context = event.getConditionContext();
        event.addListener((ResourceManagerReloadListener) resources ->
                lastRemoved = switchOff(recipes, lookup, context, FmConfig.on(FmConfig.COMMON.createMachines)));
    }

    /** How many recipes the last reload removed (game tests); -1 before the first reload. */
    public static int lastRemoved() {
        return lastRemoved;
    }

    /** Removes the crafting table recipes whose result is in the tag, when {@code on}; returns how many. */
    public static int switchOff(RecipeManager recipes, HolderLookup.Provider lookup, ICondition.IContext context, boolean on) {
        if (!on) {
            return 0;
        }
        Set<Item> machines = new HashSet<>();
        for (Holder<Item> holder : context.getTag(FmTags.MACHINES)) {
            machines.add(holder.value());
        }
        List<RecipeHolder<?>> kept = new ArrayList<>();
        int removed = 0;
        for (RecipeHolder<?> holder : recipes.getRecipes()) {
            if (holder.value().getType() == RecipeType.CRAFTING && makes(holder, lookup, machines)) {
                removed++;
            } else {
                kept.add(holder);
            }
        }
        if (removed > 0) {
            recipes.replaceRecipes(kept);
        }
        LOGGER.info("FactorioMon createMachines: {} crafting table recipes of {} machines removed", removed, machines.size());
        return removed;
    }

    private static boolean makes(RecipeHolder<?> holder, HolderLookup.Provider lookup, Set<Item> machines) {
        try {
            ItemStack out = holder.value().getResultItem(lookup);
            return !out.isEmpty() && machines.contains(out.getItem());
        } catch (RuntimeException e) {
            return false; // a special recipe without a fixed result
        }
    }
}
