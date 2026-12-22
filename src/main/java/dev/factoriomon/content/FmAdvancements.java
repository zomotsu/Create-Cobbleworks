package dev.factoriomon.content;

import dev.factoriomon.FactorioMon;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Advancements given by code. The path {@code data/factoriomon/advancement/balls} (1.1.0, PLAN_110 18) leads a new player
 * from an apricorn to a calibrated ball; most of its steps are items the game sees in the inventory, the balls of the
 * Calibrator are not: a Poké Ball in the inventory may come from anywhere.
 */
public final class FmAdvancements {
    public static final String UNCALIBRATED = "balls/uncalibrated";
    public static final String FIRST_BALL = "balls/first_ball";
    public static final String ANCIENT_BALL = "balls/ancient_ball";
    public static final String MASTER_BALL = "balls/master_ball";

    private FmAdvancements() {
    }

    /** What a good ball of the Calibrator gives. */
    public static List<String> of(String ball) {
        List<String> names = new ArrayList<>(List.of(UNCALIBRATED, FIRST_BALL));
        if (ball.startsWith("ancient_")) {
            names.add(ANCIENT_BALL);
        }
        if (ball.equals(Ball.MASTER.cobblemonId)) {
            names.add(MASTER_BALL);
        }
        return names;
    }

    public static void calibrated(ServerPlayer player, ItemStack ball) {
        of(BuiltInRegistries.ITEM.getKey(ball.getItem()).getPath()).forEach(name -> award(player, name));
    }

    /** Everything the advancement still asks for; nothing when it is done or a datapack removed it. */
    public static void award(ServerPlayer player, String path) {
        AdvancementHolder advancement = player.server.getAdvancements().get(FactorioMon.id(path));
        if (advancement == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
        if (progress.isDone()) {
            return;
        }
        List<String> left = new ArrayList<>();
        progress.getRemainingCriteria().forEach(left::add);
        left.forEach(criterion -> player.getAdvancements().award(advancement, criterion));
    }
}
