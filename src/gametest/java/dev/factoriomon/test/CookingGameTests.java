package dev.factoriomon.test;

import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;
import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.CobblemonRecipeTypes;
import com.cobblemon.mod.common.block.campfirepot.CampfireBlock;
import com.cobblemon.mod.common.block.entity.CampfireBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllFluids;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import dev.factoriomon.config.CookingMode;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.LidColor;
import dev.factoriomon.cooking.CobblemonPots;
import dev.factoriomon.cooking.PotRecipeIds;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * The cooking mode of 0.4.0 (DESIGN.md 17) inside a running server. Each test checks the mode this run was started
 * with: run once with {@code cookingMode = "POT"} (the default) and once with {@code "CREATE"} in
 * {@code run-gametest/config/factoriomon-common.toml}.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class CookingGameTests {
    /** Without Mega Showdown; its three soups come on top. 0.7.0: + 9 unheated medicines, 24 vat recipes and the vat. */
    private static final int CREATE_RECIPES = 153; // 1.0.4: - the Superb Remedy from a Remedy; 1.0.0: 114 + 9 seasoning steps of the vat + 31 on the Mixer (the dishes, the base of the juice, tea and snack, the Throat Spray); // 0.9.0: 65 + the medicine and endgame recipes of phase 1 that load without addons, + 3 of the Remedy line on the Mixer (final balance)
    private static final int MEGA_SHOWDOWN_RECIPES = 3;

    private CookingGameTests() {
    }

    private static boolean createMode() {
        return FmConfig.cookingMode() == CookingMode.CREATE;
    }

    /** POT: Cobblemon's pot recipes and the pots' crafting recipes, none of ours. CREATE: the reverse, and nothing else lost. */
    @GameTest(template = "empty")
    public static void recipesFollowTheCookingMode(GameTestHelper h) {
        RecipeManager manager = h.getLevel().getRecipeManager();
        int pot = 0;
        int ours = 0;
        List<String> potItems = new ArrayList<>();
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            String type = String.valueOf(BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType()));
            if (PotRecipeIds.RECIPE_TYPES.contains(type)) {
                pot++;
            }
            if (CobblemonPots.ofThePot(holder, h.getLevel().registryAccess()) && !PotRecipeIds.RECIPE_TYPES.contains(type)) {
                potItems.add(holder.id().toString());
            }
            if (holder.id().getNamespace().equals("factoriomon") && isCooking(holder.id().getPath())) {
                ours++;
            }
        }
        boolean create = createMode();
        check(h, create ? pot == 0 : pot >= 117, "pot recipes loaded: " + pot + " in " + FmConfig.cookingMode());
        check(h, potItems.size() == (create ? 0 : 7), "pot crafting recipes: " + potItems);
        // 0.7.1: the Throat Spray is brewed in the vat while held items stay vanilla (with held mode CREATE the Mixer makes it)
        // golden cap chain: with Bottle Caps and New Age the vat has one more recipe (the saturated golden blank)
        boolean goldenVat = ModList.get().isLoaded("brendons_bottlecaps") && ModList.get().isLoaded("create_new_age")
                && FmConfig.COMMON.bottleCapsGolden.get() && FmConfig.COMMON.useNewAge.get();
        int expected = CREATE_RECIPES + (goldenVat ? 1 : 0) + (ModList.get().isLoaded("mega_showdown") ? MEGA_SHOWDOWN_RECIPES : 0);
        check(h, ours == (create ? expected : 0), "cooking recipes of ours: " + ours);
        check(h, CobblemonPots.potRecipesLoaded(manager) == !create, "potRecipesLoaded");
        check(h, CobblemonPots.createCookingLoaded(manager) == create, "createCookingLoaded");
        // Kept in both modes: everything outside the pot, the stand and the medicine of the crafting table.
        for (String id : List.of("cobblemon:exp_candy_l_from_exp_candy_xl", "factoriomon:mixing/boiled_enamel")) {
            check(h, manager.byKey(ResourceLocation.parse(id)).isPresent(), id + " is missing in " + FmConfig.cookingMode());
        }
        // Final balance: the crafting table medicine of Cobblemon (the Remedy line and the Heal Powder) is cut in CREATE, where the
        // Mixer makes the line; in POT it all stays and the Mixer's recipes are not loaded. Cobblemon's own milling stays in both.
        for (String id : List.of("cobblemon:remedy", "cobblemon:fine_remedy", "cobblemon:superb_remedy", "cobblemon:superb_remedy_2", "cobblemon:heal_powder")) {
            check(h, manager.byKey(ResourceLocation.parse(id)).isPresent() == !create, id + " in " + FmConfig.cookingMode());
        }
        for (String id : List.of("fine_remedy", "superb_remedy")) {
            check(h, manager.byKey(ResourceLocation.parse("factoriomon:mixing/" + id)).isPresent() == create, "Mixer's " + id + " in " + FmConfig.cookingMode());
        }
        check(h, manager.byKey(ResourceLocation.parse("cobblemon:mod_compatibility/create/milling/big_root")).isPresent()
                && manager.byKey(ResourceLocation.parse("cobblemon:mod_compatibility/create/milling/revival_herb")).isPresent(),
                "Cobblemon's Create milling of the Big Root and the Revival Herb stays in " + FmConfig.cookingMode());
        // no other mixing recipe makes the Superb Remedy without water: the only one is ours, with 250 mB
        if (create) {
            int superb = 0;
            for (RecipeHolder<?> holder : manager.getRecipes()) {
                if (!(holder.value() instanceof com.simibubi.create.content.processing.recipe.StandardProcessingRecipe<?> p)
                        || !holder.value().getType().equals(com.simibubi.create.AllRecipeTypes.MIXING.getType())) {
                    continue;
                }
                if (p.getRollableResults().stream().anyMatch(r -> r.getStack().is(com.cobblemon.mod.common.CobblemonItems.SUPERB_REMEDY))) {
                    superb++;
                    check(h, holder.id().getNamespace().equals("factoriomon"), "a foreign Mixer recipe of the Superb Remedy: " + holder.id());
                    check(h, p.getFluidIngredients().stream().anyMatch(f -> f.test(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 250))
                            && f.amount() == 250), holder.id() + " has no 250 mB of water");
                }
            }
            check(h, superb == 1, "Mixer recipes of the Superb Remedy: " + superb); // 1.0.4: only from the Fine Remedy
        }
        // 0.7.1: Cobblemon's brewing stand is the other half of the same switch: its 27 recipes exist only in POT
        int stand = manager.getAllRecipesFor(CobblemonRecipeTypes.INSTANCE.getBREWING_STAND()).size();
        check(h, create ? stand == 0 : stand >= (FmConfig.heldItemMode() == dev.factoriomon.config.HeldItemMode.CREATE ? 26 : 27), // held items on Create: no Throat Spray
                 "brewing stand recipes " + stand + " in " + FmConfig.cookingMode());
        check(h, manager.byKey(ResourceLocation.parse("cobblemon:brewing_stand/potion_in_brewing_stand")).isPresent() == !create,
                "the stand's Potion recipe in " + FmConfig.cookingMode());
        check(h, CobblemonPots.brewingStandRecipesLoaded(manager) == !create, "brewingStandRecipesLoaded");
        // what JEI shows follows the server's recipes: exactly one world at a time, never both and never neither
        var view = dev.factoriomon.cooking.CookingView.of(manager);
        check(h, view.exclusive(), "cooking view is not exclusive: " + view);
        check(h, view.showCreateCooking() == create && view.showPots() == !create, "cooking view " + view + " in " + FmConfig.cookingMode());
        // vanilla potions are not Cobblemon's and stay in both modes
        var brewing = h.getLevel().potionBrewing();
        ItemStack awkward = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, net.minecraft.world.item.alchemy.Potions.AWKWARD);
        check(h, brewing.hasMix(awkward, new ItemStack(Items.GOLDEN_CARROT)), "vanilla night vision brewing is gone in " + FmConfig.cookingMode());
        // The lookup the pot itself does every tick finds nothing in CREATE.
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            grid.add(i < 6 ? new ItemStack(cob("exp_candy_xs")) : ItemStack.EMPTY);
        }
        boolean found = manager.getRecipeFor(CobblemonRecipeTypes.INSTANCE.getCOOKING_POT_SHAPELESS(),
                CraftingInput.of(3, 3, grid), h.getLevel()).isPresent();
        check(h, found == !create, "6 XS in the pot finds a recipe: " + found);
        h.succeed();
    }

    /** A placed pot cooks 6 XS into an S in mode POT; in mode CREATE it keeps its ingredients and makes nothing. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void placedPotCooksOnlyInModePot(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, CobblemonBlocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.Companion.getLID(), true));
        CampfireBlockEntity pot = (CampfireBlockEntity) h.getBlockEntity(pos);
        for (int slot = 1; slot <= 6; slot++) {
            pot.setItem(slot, new ItemStack(cob("exp_candy_xs")));
        }
        int wait = CampfireBlockEntity.COOKING_TOTAL_TIME / CampfireBlockEntity.COOKING_PROGRESS_PER_TICK + 60;
        h.runAfterDelay(wait, () -> {
            ItemStack result = pot.getItem(CampfireBlockEntity.RESULT_SLOT);
            if (createMode()) {
                check(h, result.isEmpty(), "pot made " + result + " in mode CREATE");
                for (int slot = 1; slot <= 6; slot++) {
                    check(h, pot.getItem(slot).is(cob("exp_candy_xs")), "slot " + slot + " lost its candy: " + pot.getItem(slot));
                }
            } else {
                check(h, result.is(cob("exp_candy_s")), "pot made " + result + " in mode POT");
            }
            h.succeed();
        });
    }

    /** The caramel in a real basin: not without heat, and over a lit Blaze Burner it gives 500 mB. */
    @GameTest(template = "empty")
    public static void basinMakesCaramel(GameTestHelper h) {
        Recipe<?> recipe = recipe(h, "mixing/apricorn_caramel");
        if (recipe == null) {
            h.succeed();
            return;
        }
        BasinBlockEntity cold = caramelBasin(h, new BlockPos(1, 2, 2), null);
        check(h, !BasinRecipe.match(cold, recipe), "caramel without heat: " + contents(cold));
        BasinBlockEntity basin = caramelBasin(h, new BlockPos(3, 2, 2), HeatLevel.KINDLED);
        check(h, BasinRecipe.match(basin, recipe), "caramel does not match on a lit burner: " + contents(basin));
        check(h, BasinRecipe.apply(basin, recipe), "caramel not applied");
        FluidStack out = basin.getTanks().getSecond().getPrimaryHandler().getFluid();
        check(h, out.getFluid().isSame(source(FmFluids.APRICORN_CARAMEL.getSource())) && out.getAmount() == 500,
                "caramel output " + out.getFluid() + " " + out.getAmount());
        check(h, basin.getInputInventory().getStackInSlot(0).isEmpty(), "crumb not used");
        h.succeed();
    }

    private static BasinBlockEntity caramelBasin(GameTestHelper h, BlockPos pos, HeatLevel heat) {
        BasinBlockEntity basin = basin(h, pos, heat);
        insert(h, pos, new ItemStack(FmItems.APRICORN_CRUMB.get()));
        fill(h, pos, new FluidStack(source(FmFluids.APRICORN_SAP.get(LidColor.RED).getSource()), 250));
        fill(h, pos, new FluidStack(source(AllFluids.HONEY.getSource()), 250));
        return basin;
    }

    /** XS from sculk, the second source next to Create's experience nuggets. */
    @GameTest(template = "empty")
    public static void basinMakesXsFromSculk(GameTestHelper h) {
        Recipe<?> recipe = recipe(h, "mixing/exp_candy_xs");
        if (recipe == null) {
            h.succeed();
            return;
        }
        BlockPos pos = new BlockPos(2, 2, 2);
        BasinBlockEntity basin = basin(h, pos, HeatLevel.KINDLED);
        insert(h, pos, new ItemStack(Items.SCULK, 2));
        fill(h, pos, caramel(25));
        check(h, BasinRecipe.apply(basin, recipe), "XS from sculk not applied: " + contents(basin));
        check(h, basin.getOutputInventory().getStackInSlot(0).is(cob("exp_candy_xs")),
                "XS output " + basin.getOutputInventory().getStackInSlot(0));
        h.succeed();
    }

    /** The Rare Candy needs a superheated burner; a lit one is not enough. */
    @GameTest(template = "empty")
    public static void rareCandyNeedsSuperheat(GameTestHelper h) {
        Recipe<?> recipe = recipe(h, "compacting/rare_candy");
        if (recipe == null) {
            h.succeed();
            return;
        }
        BasinBlockEntity lit = rareCandyBasin(h, new BlockPos(1, 2, 2), HeatLevel.KINDLED);
        check(h, !BasinRecipe.match(lit, recipe), "Rare Candy on a lit burner");
        BasinBlockEntity basin = rareCandyBasin(h, new BlockPos(3, 2, 2), HeatLevel.SEETHING);
        check(h, BasinRecipe.apply(basin, recipe), "Rare Candy not applied on a superheated burner: " + contents(basin));
        check(h, basin.getOutputInventory().getStackInSlot(0).is(cob("rare_candy")),
                "Rare Candy output " + basin.getOutputInventory().getStackInSlot(0));
        h.succeed();
    }

    private static BasinBlockEntity rareCandyBasin(GameTestHelper h, BlockPos pos, HeatLevel heat) {
        BasinBlockEntity basin = basin(h, pos, heat);
        insert(h, pos, new ItemStack(cob("exp_candy_xl")));
        fill(h, pos, caramel(250));
        fill(h, pos, new FluidStack(source(FmFluids.GILDED_ENAMEL.getSource()), 100));
        return basin;
    }

    /** The brew in a real basin: 0.7.0 without heat; the bottle, the leek and the water are used up. */
    @GameTest(template = "empty")
    public static void basinBrewsMedicinalBrew(GameTestHelper h) {
        Recipe<?> recipe = recipe(h, "mixing/medicinal_brew");
        if (recipe == null) {
            h.succeed();
            return;
        }
        BasinBlockEntity basin = brewBasin(h, new BlockPos(3, 2, 2), null);
        check(h, BasinRecipe.apply(basin, recipe), "brew not applied: " + contents(basin));
        check(h, basin.getOutputInventory().getStackInSlot(0).is(cob("medicinal_brew")),
                "brew output " + basin.getOutputInventory().getStackInSlot(0));
        h.succeed();
    }

    private static BasinBlockEntity brewBasin(GameTestHelper h, BlockPos pos, HeatLevel heat) {
        BasinBlockEntity basin = basin(h, pos, heat);
        insert(h, pos, new ItemStack(cob("medicinal_leek")));
        insert(h, pos, new ItemStack(Items.GLASS_BOTTLE));
        fill(h, pos, new FluidStack(Fluids.WATER, 250));
        return basin;
    }

    // Helpers

    private static boolean isCooking(String path) {
        return path.equals("mixing/apricorn_caramel") || path.contains("exp_candy")
                || path.endsWith("_candy") && !path.contains("/held_item/")
                || path.endsWith("revive") || path.endsWith("_sweet") || path.equals("mixing/whipped_dream")
                || path.equals("mixing/fresh_start_mochi") || path.equals("mixing/medicinal_brew")
                || path.equals("mixing/fine_remedy") || path.startsWith("mixing/superb_remedy")
                || path.startsWith("apothecary_brewing/") || path.equals("crafting/apothecary_vat")
                || path.startsWith("mixing/aprijuice/") || path.startsWith("mixing/food/") || path.startsWith("mixing/sinister_tea")
                || List.of("mixing/poke_snack", "mixing/poke_cake", "mixing/ponigiri", "mixing/throat_spray").contains(path)
                || List.of("potion", "super_potion", "ether", "antidote", "awakening", "burn_heal", "ice_heal", "paralyze_heal",
                "full_heal").stream().anyMatch(m -> path.equals("mixing/" + m));
    }

    /** The recipe in mode CREATE; in mode POT checks that it is absent and returns {@code null}. */
    private static Recipe<?> recipe(GameTestHelper h, String path) {
        var holder = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("factoriomon", path));
        check(h, holder.isPresent() == createMode(), "factoriomon:" + path + " present " + holder.isPresent()
                + " in " + FmConfig.cookingMode());
        return createMode() ? holder.get().value() : null;
    }

    /**
     * A fresh basin over a Blaze Burner of this heat (stone for none). The basin reads the block below once per tick and
     * keeps it, and an unfuelled burner falls back to smouldering on its next tick: so one basin per heat level, and the
     * match runs in the same tick.
     */
    private static BasinBlockEntity basin(GameTestHelper h, BlockPos pos, HeatLevel level) {
        h.setBlock(pos.below(), level == null ? Blocks.STONE.defaultBlockState()
                : AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, level));
        h.setBlock(pos, AllBlocks.BASIN.getDefaultState());
        return (BasinBlockEntity) h.getBlockEntity(pos);
    }

    private static void insert(GameTestHelper h, BlockPos pos, ItemStack stack) {
        IItemHandler items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(pos), Direction.UP);
        check(h, items != null, "basin has no item handler");
        ItemStack left = net.neoforged.neoforge.items.ItemHandlerHelper.insertItem(items, stack, false);
        check(h, left.isEmpty(), "basin refused " + left);
    }

    private static void fill(GameTestHelper h, BlockPos pos, FluidStack fluid) {
        IFluidHandler tanks = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(pos), Direction.UP);
        check(h, tanks != null, "basin has no fluid handler");
        int filled = tanks.fill(fluid, IFluidHandler.FluidAction.EXECUTE);
        check(h, filled == fluid.getAmount(), "basin took " + filled + " of " + fluid.getAmount() + " " + fluid.getFluid());
    }

    private static FluidStack caramel(int amount) {
        return new FluidStack(source(FmFluids.APRICORN_CARAMEL.getSource()), amount);
    }

    private static Fluid source(Object fluid) {
        return (Fluid) fluid;
    }

    private static String contents(BasinBlockEntity basin) {
        StringBuilder b = new StringBuilder();
        IFluidHandler tanks = basin.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, basin.getBlockPos(), Direction.UP);
        for (int t = 0; t < tanks.getTanks(); t++) {
            FluidStack f = tanks.getFluidInTank(t);
            b.append(BuiltInRegistries.FLUID.getKey(f.getFluid())).append(" ").append(f.getAmount()).append("; ");
        }
        for (int i = 0; i < basin.getInputInventory().getSlots(); i++) {
            if (!basin.getInputInventory().getStackInSlot(i).isEmpty()) {
                b.append(basin.getInputInventory().getStackInSlot(i)).append("; ");
            }
        }
        return b.append("below: ").append(basin.getLevel().getBlockState(basin.getBlockPos().below())).toString();
    }

    private static Item cob(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobblemon", path));
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            h.fail(message);
        }
    }

}
