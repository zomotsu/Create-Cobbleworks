package dev.factoriomon.automation;

/**
 * Which part of Cobblemon's Healing Machine {@code automation.healingMachineRequiresWrench} touches, as plain strings (final balance):
 * no Minecraft class, so a unit test checks the decision without a game. Only the block {@code cobblemon:healing_machine} and only its own
 * item; the PC ({@code cobblemon:pc}) and every other block, item and drop (the iron ingots of a natural machine) are never in it.
 */
public final class HealingMachineRules {
    public static final String HEALING_MACHINE = "cobblemon:healing_machine";

    private HealingMachineRules() {
    }

    /**
     * Whether one drop of a broken block is erased. Called by {@link HealingMachineLootModifier} for every stack the loot table of any
     * block rolled, so the block id is checked here too and the loot modifier file needs no more than its own condition.
     */
    public static boolean erasesDrop(boolean wrenchRequired, String blockId, String dropItemId) {
        return wrenchRequired && HEALING_MACHINE.equals(blockId) && HEALING_MACHINE.equals(dropItemId);
    }

    /**
     * Whether Shift + right click with the held item takes the block down and gives its item ({@link HealingMachineWrench}). Create's own
     * wrench lets only the blocks of {@code #create:wrench_pickup} be picked up (through {@code Block.getDrops}, which the loot modifier
     * erases); the Healing Machine is not in that tag and is handled here, so no loot table is rolled.
     */
    public static boolean dismantles(boolean wrenchRequired, boolean sneaking, boolean holdsWrench, String blockId) {
        return wrenchRequired && sneaking && holdsWrench && HEALING_MACHINE.equals(blockId);
    }
}
