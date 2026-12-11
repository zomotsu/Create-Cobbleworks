package dev.factoriomon.content;

import dev.factoriomon.registry.FmComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** The single wet lid. Its colour and the lid underneath live in the {@link Coating} component. */
public class WetBallLidItem extends Item {
    public static final String TOOLTIP_BASE = "item.factoriomon.wet_ball_lid.tooltip.base";
    public static final String TOOLTIP_COAT = "item.factoriomon.wet_ball_lid.tooltip.coat";
    public static final String TOOLTIP_EMPTY = "item.factoriomon.wet_ball_lid.tooltip.empty";

    public WetBallLidItem(Properties properties) {
        super(properties);
    }

    public static ItemStack withCoating(Item wetLid, Coating coating, int count) {
        ItemStack stack = new ItemStack(wetLid, count);
        stack.set(FmComponents.COATING.get(), coating);
        return stack;
    }

    /** Tint for layer 0, ARGB. Untinted when the component is missing. */
    public static int tint(ItemStack stack) {
        Coating coating = stack.get(FmComponents.COATING.get());
        return coating == null ? 0xFFFFFFFF : 0xFF000000 | coating.coat().rgb;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Coating coating = stack.get(FmComponents.COATING.get());
        if (coating == null) {
            lines.add(Component.translatable(TOOLTIP_EMPTY).withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(Component.translatable(TOOLTIP_COAT, Component.translatable(coating.coat().translationKey()))
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(TOOLTIP_BASE, coating.base().getDescription()).withStyle(ChatFormatting.GRAY));
    }
}
