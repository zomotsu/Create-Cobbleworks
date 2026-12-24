package dev.factoriomon.client;

import dev.factoriomon.config.FmConfig;
import dev.factoriomon.content.UncalibratedBallItem;
import dev.factoriomon.registry.FmItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.HashMap;
import java.util.Map;

/** 1.1.0 (PLAN_110 18): parts of the ball lines say what to do with them next. */
public final class StepHints {
    private static Map<Item, String> hints;

    private StepHints() {
    }

    /** Item to the last part of its key {@code factoriomon.hint.<name>}. */
    public static Map<Item, String> all() {
        if (hints == null) {
            hints = build();
        }
        return hints;
    }

    static void tooltip(ItemTooltipEvent event) {
        String hint = all().get(event.getItemStack().getItem());
        // A ball still on its assembly line shows Create's own next step
        if (hint == null || !FmConfig.on(FmConfig.COMMON.nextStepHints) || UncalibratedBallItem.isAssembling(event.getItemStack())) {
            return;
        }
        event.getToolTip().add(Component.translatable("factoriomon.hint", Component.translatable("factoriomon.hint." + hint))
                .withStyle(ChatFormatting.GRAY));
    }

    private static Map<Item, String> build() {
        Map<Item, String> hints = new HashMap<>();
        hints.put(FmItems.WASHED_APRICORN.get(), "washed_apricorn");
        hints.put(FmItems.BLANK_BALL_LID.get(), "blank_lid");
        hints.put(FmItems.WET_BALL_LID.get(), "wet_lid");
        FmItems.LIDS.values().forEach(item -> hints.put(item.get(), "lid"));
        hints.put(FmItems.APRICORN_BALL_LID.get(), "wooden_lid");
        FmItems.COATED_LIDS.values().forEach(item -> hints.put(item.get(), "coated_lid"));
        FmItems.SPECIAL_LIDS.values().forEach(item -> hints.put(item.get(), "special_lid"));
        hints.put(FmItems.STAMPED_BLANKS.get(FmItems.Tier.COPPER).get(), "copper_blank");
        hints.put(FmItems.STAMPED_BLANKS.get(FmItems.Tier.IRON).get(), "blank");
        hints.put(FmItems.STAMPED_BLANKS.get(FmItems.Tier.BRASS).get(), "blank");
        hints.put(FmItems.STAMPED_BLANKS.get(FmItems.Tier.STURDY).get(), "blank");
        hints.put(FmItems.BALL_BASES.get(FmItems.Tier.COPPER).get(), "copper_base");
        hints.put(FmItems.BALL_BASES.get(FmItems.Tier.IRON).get(), "base");
        hints.put(FmItems.BALL_BASES.get(FmItems.Tier.BRASS).get(), "base");
        hints.put(FmItems.BALL_BASES.get(FmItems.Tier.STURDY).get(), "base");
        hints.put(FmItems.UNSOLDERED_COPPER_CORE.get(), "copper_core");
        hints.put(FmItems.CHARGED_RAIDITE.get(), "charged_raidite");
        hints.put(FmItems.MECHANISMS.get(FmItems.Tier.COPPER).get(), "copper_mechanism");
        hints.put(FmItems.MECHANISMS.get(FmItems.Tier.IRON).get(), "mechanism");
        hints.put(FmItems.MECHANISMS.get(FmItems.Tier.BRASS).get(), "mechanism");
        hints.put(FmItems.MECHANISMS.get(FmItems.Tier.STURDY).get(), "mechanism");
        FmItems.ANCIENT_MECHANISMS.values().forEach(item -> hints.put(item.get(), "ancient_mechanism"));
        FmItems.UNCALIBRATED.values().forEach(item -> hints.put(item.get(), "uncalibrated"));
        hints.put(FmItems.BALL_STAMP.get(), "ball_stamp");
        hints.put(FmItems.PRECISION_CALIBRATION_DIE.get(), "die");
        hints.put(FmItems.DEFORMED_COPPER_CASING.get(), "scrap");
        hints.put(FmItems.DEFORMED_IRON_CASING.get(), "scrap");
        hints.put(FmItems.DEFORMED_BRASS_CASING.get(), "scrap");
        hints.put(FmItems.SPLINTERED_ANCIENT_CASING.get(), "ancient_scrap");
        return hints;
    }
}
