package dev.factoriomon.automation;

import com.cobblemon.mod.common.CobblemonBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllSoundEvents;
import dev.factoriomon.config.FmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Takes the Healing Machine down with a Create Wrench (Shift + right click) when {@code automation.healingMachineRequiresWrench} is on
 * (final balance). What Create 6.0.10 does, from the bytecode of {@code WrenchItem.useOn}: a block that is not an {@code IWrenchable} and
 * is in {@code #create:wrench_pickup} is picked up on Shift: {@code Block.getDrops(state, level, pos, blockEntity, player, wrench)} goes
 * straight to the player's inventory ({@code placeItemBackInInventory}; nothing in Creative), then {@code state.spawnAfterBreak},
 * {@code level.destroyBlock(pos, false)} and the wrench sound. That would roll the loot table, which {@link HealingMachineLootModifier}
 * empties (and the loot context of a pickaxe and of a wrench in hand is the same, so no exception for "holding a wrench" is possible: a
 * wrench in hand left-clicking would drop the machine). So the Healing Machine is not put into the tag; this handler does the same steps
 * on the right click itself and gives the item without a roll. It runs only on the server, only with the flag on, Shift and a wrench
 * (main or off hand) on a Healing Machine; the PC and every other block are left to Create and Cobblemon. {@code destroyBlock} runs
 * Cobblemon's own {@code onRemove} of the machine, as a break does, so the stored Poké Balls and the healing in progress are handled
 * by Cobblemon as before.
 */
public final class HealingMachineWrench {
    private HealingMachineWrench() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(HealingMachineWrench::onRightClickBlock);
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Player player = event.getEntity();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!HealingMachineRules.dismantles(FmConfig.on(FmConfig.COMMON.healingMachineRequiresWrench), player.isShiftKeyDown(),
                isWrench(event.getItemStack()), String.valueOf(BuiltInRegistries.BLOCK.getKey(state.getBlock())))) {
            return;
        }
        event.setCanceled(true);
        if (!player.mayBuild() || !level.mayInteract(player, pos)) {
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        dismantle(level, pos, state, player);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    public static boolean isWrench(ItemStack stack) {
        return AllItems.WRENCH.isIn(stack);
    }

    /** The steps of Create's pickup without the loot roll: the item to the player (not in Creative), the block gone, the wrench sound. */
    public static void dismantle(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        if (!player.isCreative()) {
            player.getInventory().placeItemBackInInventory(new ItemStack(CobblemonBlocks.HEALING_MACHINE.asItem()));
        }
        state.spawnAfterBreak(level, pos, ItemStack.EMPTY, true);
        level.destroyBlock(pos, false);
        AllSoundEvents.WRENCH_REMOVE.playOnServer(level, pos, 1.0f, level.random.nextFloat() * 0.5f + 0.5f);
    }
}
