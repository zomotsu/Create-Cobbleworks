package dev.factoriomon.content;

import com.simibubi.create.AllDataComponents;
import net.createmod.catnip.theme.Color;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * {@code unfinished_<ball>}: the transitional item of the ball's sequenced assembly and also its result
 * (DESIGN.md, section 2.5). While the stack carries Create's {@code sequenced_assembly} component it shows
 * Create's progress bar; the finished, uncalibrated ball has no component and no bar.
 * Unlike Create's {@code SequencedAssemblyItem} it stacks to 64.
 */
public class UncalibratedBallItem extends Item {
    public UncalibratedBallItem(Properties properties) {
        super(properties);
    }

    public static boolean isAssembling(ItemStack stack) {
        return stack.has(AllDataComponents.SEQUENCED_ASSEMBLY);
    }

    private static float progress(ItemStack stack) {
        var data = stack.get(AllDataComponents.SEQUENCED_ASSEMBLY);
        return data == null ? 0 : data.progress();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return isAssembling(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(progress(stack) * 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Color.mixColors(0xFF_FFC074, 0xFF_46FFE0, progress(stack));
    }
}
