package dev.factoriomon.automation;

import com.cobblemon.mod.common.block.entity.HealingMachineBlockEntity;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.registry.FmAttachments;
import net.neoforged.fml.ModList;

/**
 * The Healing Machine on Forge Energy (0.9.0, PLAN_090 2.2). The mixin {@code HealingMachineChargeMixin} asks
 * {@link #seconds} for the seconds Cobblemon's ticker divides by; everything else (the clamp, the block state, the redstone
 * signal, the sync) stays with Cobblemon. Without Create: New Age, with the flag off, or for an infinite machine the answer is
 * Cobblemon's own number and nothing is touched.
 */
public final class HealingPower {
    private HealingPower() {
    }

    /** Whether the machine takes energy and charges with it: {@code automation.healingMachinePower} and Create: New Age. */
    public static boolean enabled() {
        return FmConfig.on(FmConfig.COMMON.healingMachinePower) && ModList.get().isLoaded("create_new_age");
    }

    /** The passive charge time as shown to players, in seconds (a whole number without a fraction). */
    public static String emergencySecondsText() {
        double m = FmConfig.healing().emergencySeconds();
        return m == Math.rint(m) ? Long.toString((long) m) : String.format(java.util.Locale.ROOT, "%.1f", m);
    }

    /** The seconds to charge for this tick; takes the energy of this tick out of the buffer. */
    public static double seconds(HealingMachineBlockEntity machine, double original) {
        if (original <= 0 || machine.getInfinite() || !enabled()) {
            return original;
        }
        FeBuffer buffer = machine.getData(FmAttachments.FE_BUFFER);
        FmConfig.HealingSettings s = FmConfig.healing();
        HealingChargeMath.Result r = HealingChargeMath.compute(new HealingChargeMath.Input(true, machine.getMaxCharge(), original,
                s.emergencySeconds(), s.poweredSeconds(), s.fePerCharge(), buffer.energy()));
        if (r.drain() > 0) {
            machine.setData(FmAttachments.FE_BUFFER, buffer.withEnergy(buffer.energy() - r.drain()));
            machine.setChanged();
        }
        return r.seconds();
    }
}
