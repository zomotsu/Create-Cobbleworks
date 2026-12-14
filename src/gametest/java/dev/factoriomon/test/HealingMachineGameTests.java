package dev.factoriomon.test;

import com.cobblemon.mod.common.CobblemonBlockEntities;
import com.cobblemon.mod.common.CobblemonBlocks;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.storage.party.PartyStore;
import com.cobblemon.mod.common.block.entity.HealingMachineBlockEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import java.util.UUID;
import dev.factoriomon.automation.HealingPower;
import dev.factoriomon.config.FmConfig;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** 0.9.0 phase 2: the Healing Machine on FE (the mixin on the ticker, the capability and its switch). */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class HealingMachineGameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    private HealingMachineGameTests() {
    }

    /** The mixin leaves Cobblemon's own time alone while nothing powers the machine. */
    @GameTest(template = "empty")
    public static void healingMixinApplied(GameTestHelper h) {
        h.setBlock(POS, CobblemonBlocks.HEALING_MACHINE.defaultBlockState());
        boolean powered = HealingPower.enabled();
        h.assertTrue(powered == (FmConfig.on(FmConfig.COMMON.healingMachinePower) && ModList.get().isLoaded("create_new_age")),
                "enabled() " + powered);
        h.succeed();
    }

    /** 1.0.4: a full machine takes the charge for a heal (Cobblemon alone leaves a full machine full); an infinite one does not. */
    @GameTest(template = "empty")
    public static void fullMachinePaysForAHeal(GameTestHelper h) {
        h.setBlock(POS, CobblemonBlocks.HEALING_MACHINE.defaultBlockState());
        HealingMachineBlockEntity machine = (HealingMachineBlockEntity) h.getBlockEntity(POS);
        PartyStore party = new PartyStore(UUID.randomUUID());
        Pokemon pokemon = PokemonProperties.Companion.parse("bulbasaur").create();
        party.add(pokemon);
        pokemon.setCurrentHealth(0);
        float max = machine.getMaxCharge();
        machine.setHealingCharge(max);
        machine.activate(UUID.randomUUID(), party);
        h.assertTrue(Math.abs(machine.getHealingCharge() - (max - 1)) < 1e-4, "charge " + machine.getHealingCharge());
        machine.setInfinite(true);
        machine.setHealingCharge(max);
        machine.activate(UUID.randomUUID(), party);
        h.assertTrue(machine.getHealingCharge() == max, "infinite machine paid: " + machine.getHealingCharge());
        h.succeed();
    }

    /** The capability exists exactly when the feature is on, and accepts energy. */
    @GameTest(template = "empty")
    public static void energyCapabilityFollowsTheSwitch(GameTestHelper h) {
        h.setBlock(POS, CobblemonBlocks.HEALING_MACHINE.defaultBlockState());
        IEnergyStorage e = h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, h.absolutePos(POS), Direction.NORTH);
        if (HealingPower.enabled()) {
            h.assertTrue(e != null && e.canReceive() && !e.canExtract(), "energy handler " + e);
            int taken = e.receiveEnergy(500, false);
            h.assertTrue(taken > 0, "took " + taken);
        } else {
            h.assertTrue(e == null, "energy handler while off");
        }
        h.succeed();
    }

    /** Switched off: no capability regardless of New Age. */
    @GameTest(template = "empty", batch = "healing_power_off")
    public static void noCapabilityWhenOff(GameTestHelper h) {
        boolean before = FmConfig.COMMON.healingMachinePower.get();
        FmConfig.COMMON.healingMachinePower.set(false);
        try {
            h.setBlock(POS, CobblemonBlocks.HEALING_MACHINE.defaultBlockState());
            h.assertTrue(h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, h.absolutePos(POS), Direction.NORTH) == null,
                    "energy handler with the switch off");
        } finally {
            FmConfig.COMMON.healingMachinePower.set(before);
        }
        h.succeed();
    }
}
