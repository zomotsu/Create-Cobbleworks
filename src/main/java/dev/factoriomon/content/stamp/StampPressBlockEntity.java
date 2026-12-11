package dev.factoriomon.content.stamp;

import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.foundation.advancement.CreateAdvancement;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.registry.FmRecipes;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/**
 * Create's press, limited to {@link StampingRecipe}: on a belt, a Depot or the ground under it. Never a Basin, never a
 * sequenced assembly step, never an ordinary pressing recipe.
 */
public class StampPressBlockEntity extends MechanicalPressBlockEntity {
    public StampPressBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Optional<RecipeHolder<PressingRecipe>> getRecipe(ItemStack item) {
        if (level == null || item.isEmpty()) {
            return Optional.empty();
        }
        Optional<RecipeHolder<StampingRecipe>> found = level.getRecipeManager()
                .getRecipeFor(FmRecipes.STAMPING.get(), new SingleRecipeInput(item), level);
        return (Optional) found;
    }

    /** Goggles (0.9.0, PLAN_090 6.2): speed, what is stamped under the head, the stroke, and where the press works. */
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        lang("title").forGoggles(tooltip);
        lang("speed", Math.round(Math.abs(getSpeed()))).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        ItemStack under = pressingBehaviour == null || pressingBehaviour.particleItems.isEmpty()
                ? ItemStack.EMPTY : pressingBehaviour.particleItems.get(0);
        if (!under.isEmpty()) {
            Optional<RecipeHolder<PressingRecipe>> found = getRecipe(under);
            if (found.isPresent()) {
                lang("recipe", found.get().value().getResultItem(level.registryAccess()).getHoverName())
                        .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
            } else {
                lang("no_recipe", under.getHoverName()).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
            }
        }
        if (pressingBehaviour != null && pressingBehaviour.running) {
            int percent = Math.min(100, Math.round(100f * pressingBehaviour.runningTicks / PressingBehaviour.CYCLE));
            lang("progress", percent).style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
        } else {
            lang("idle").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        }
        lang("hint.no_basin").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        tooltip.add(Component.empty());
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }

    static LangBuilder lang(String key, Object... args) {
        return new LangBuilder(FactorioMon.ID).translate("stamp_press.goggles." + key, args);
    }

    @Override
    public boolean tryProcessInBasin(boolean simulate) {
        return false;
    }

    @Override
    protected boolean matchStaticFilters(RecipeHolder<? extends Recipe<?>> recipe) {
        return false;
    }

    @Override
    protected Optional<CreateAdvancement> getProcessedRecipeTrigger() {
        return Optional.empty();
    }
}
