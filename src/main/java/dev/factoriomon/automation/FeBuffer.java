package dev.factoriomon.automation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * An energy buffer of a block entity that is not ours (0.9.0, PLAN_090 2.3): kept as the data attachment
 * {@code factoriomon:fe_buffer}, saved with the block entity. The intake window is {@link FeWindow}.
 *
 * @param energy        FE stored
 * @param lastFedTick   game time of the last intake
 * @param fedLastWindow FE taken in about the last {@link FeWindow#WINDOW} ticks, decaying with time
 */
public record FeBuffer(int energy, long lastFedTick, int fedLastWindow) {
    public static final FeBuffer EMPTY = new FeBuffer(0, 0, 0);

    public static final Codec<FeBuffer> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("energy").forGetter(FeBuffer::energy),
            Codec.LONG.optionalFieldOf("last_fed_tick", 0L).forGetter(FeBuffer::lastFedTick),
            Codec.INT.optionalFieldOf("fed_last_window", 0).forGetter(FeBuffer::fedLastWindow)
    ).apply(i, FeBuffer::new));

    public FeBuffer withEnergy(int energy) {
        if (energy <= 0) {
            // 1.0.1: an empty buffer carries no intake history, so a cut cable leaves no stale "powered" state behind
            return EMPTY;
        }
        return new FeBuffer(Math.max(0, energy), lastFedTick, fedLastWindow);
    }

    /** After {@code accepted} FE came in at game time {@code now}. */
    public FeBuffer fed(int accepted, long now) {
        return new FeBuffer(energy + accepted, now, FeWindow.fed(fedLastWindow, now - lastFedTick, accepted));
    }

    /** Average FE per tick taken over the last {@link FeWindow#WINDOW} ticks at game time {@code now}; 0 when nothing came in. */
    public double perTick(long now) {
        return FeWindow.perTick(fedLastWindow, now - lastFedTick);
    }

    /** Whether FE came in during the last {@link FeWindow#WINDOW} ticks. */
    public boolean fedRecently(long now) {
        return FeWindow.recent(fedLastWindow, now - lastFedTick);
    }
}
