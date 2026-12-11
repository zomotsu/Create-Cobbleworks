package dev.factoriomon.test;

import com.cobblemon.mod.common.CobblemonBlocks;
import com.simibubi.create.AllItems;
import dev.factoriomon.config.FmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Final balance: {@code automation.healingMachineRequiresWrench}. The loot is read the way the game reads it ({@code Block.getDrops} with a
 * pickaxe, a hand or no tool: the global loot modifier runs), the wrench through the right click event as the server posts it (as in
 * {@code StampPressGameTests}). Tests that need a value set it and put the file's value back; they run in their own batches, one after
 * another, so none sees another's value. {@link #fileFlagDecidesTheDrop} follows the file and shows each run's value.
 */
@GameTestHolder("factoriomon_test")
@PrefixGameTestTemplate(false)
public final class HealingMachineWrenchGameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);
    private static final String MACHINE = "cobblemon:healing_machine";

    private HealingMachineWrenchGameTests() {
    }

    private static List<String> drops(GameTestHelper h, BlockState state, ItemStack tool) {
        BlockPos abs = h.absolutePos(POS);
        return Block.getDrops(state, h.getLevel(), abs, null, null, tool).stream()
                .filter(s -> !s.isEmpty()).map(s -> BuiltInRegistries.ITEM.getKey(s.getItem()) + "x" + s.getCount()).toList();
    }

    private static boolean dropsMachine(List<String> drops) {
        return drops.stream().anyMatch(d -> d.startsWith(MACHINE + "x"));
    }

    private static PlayerInteractEvent.RightClickBlock rightClick(GameTestHelper h, Player player, BlockPos pos) {
        BlockPos abs = h.absolutePos(pos);
        var event = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, abs,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        NeoForge.EVENT_BUS.post(event);
        return event;
    }

    private static Player sneakingWith(GameTestHelper h, ItemStack held, boolean sneaking) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.setShiftKeyDown(sneaking);
        return player;
    }

    private static int count(Player player, String id) {
        int n = 0;
        for (ItemStack s : player.getInventory().items) {
            if (BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(id)) {
                n += s.getCount();
            }
        }
        return n;
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) {
            h.fail(message);
        }
    }

    /** The default batch follows the file: with the flag off the machine drops as in Cobblemon, with it on nothing at all. */
    @GameTest(template = "empty")
    public static void fileFlagDecidesTheDrop(GameTestHelper h) {
        boolean on = FmConfig.on(FmConfig.COMMON.healingMachineRequiresWrench);
        BlockState state = CobblemonBlocks.HEALING_MACHINE.defaultBlockState();
        h.setBlock(POS, state);
        List<String> pick = drops(h, state, new ItemStack(Items.IRON_PICKAXE));
        check(h, dropsMachine(pick) == !on, "pickaxe drops " + pick + " with the flag " + on);
        check(h, on ? pick.isEmpty() : pick.equals(List.of(MACHINE + "x1")), "pickaxe drops " + pick + " with the flag " + on);
        List<String> hand = drops(h, state, ItemStack.EMPTY);
        check(h, dropsMachine(hand) == !on, "hand drops " + hand + " with the flag " + on);
        h.succeed();
    }

    /** On: a pickaxe, a hand, no tool at all (an explosion has none) and a drill drop nothing, silk touch included. */
    @GameTest(template = "empty", batch = "healing_wrench_on")
    public static void normalBreakingDropsNothingWhenRequired(GameTestHelper h) {
        boolean before = FmConfig.COMMON.healingMachineRequiresWrench.get();
        FmConfig.COMMON.healingMachineRequiresWrench.set(true);
        try {
            BlockState state = CobblemonBlocks.HEALING_MACHINE.defaultBlockState();
            h.setBlock(POS, state);
            for (ItemStack tool : List.of(new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.NETHERITE_PICKAXE), ItemStack.EMPTY,
                    new ItemStack(Items.WOODEN_AXE), AllItems.WRENCH.asStack())) {
                // even the wrench in the hand of a player who only breaks the block: the loot context is that of a pickaxe
                List<String> got = drops(h, state, tool);
                check(h, got.isEmpty(), "dropped " + got + " with " + tool);
            }
            // a natural machine (a Pokémon Center's) keeps its iron: only the machine's own item is erased
            BlockState natural = state.hasProperty(com.cobblemon.mod.common.block.HealingMachineBlock.Companion.getNATURAL())
                    ? state.setValue(com.cobblemon.mod.common.block.HealingMachineBlock.Companion.getNATURAL(), true) : state;
            List<String> iron = drops(h, natural, new ItemStack(Items.IRON_PICKAXE));
            check(h, !dropsMachine(iron), "a natural machine dropped the machine: " + iron);
            // the real break by a player with a pickaxe: no item entity appears
            Player player = h.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
            BlockPos abs = h.absolutePos(POS);
            Block.dropResources(state, h.getLevel(), abs, null, player, player.getMainHandItem());
            check(h, h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(3)).isEmpty(), "an item dropped on a pickaxe break");
        } finally {
            FmConfig.COMMON.healingMachineRequiresWrench.set(before);
        }
        h.succeed();
    }

    /** On: Shift + right click with a Create wrench takes the machine down and puts the item into the inventory, with no drop on the floor. */
    @GameTest(template = "empty", batch = "healing_wrench_on")
    public static void wrenchDismantleGivesTheMachine(GameTestHelper h) {
        boolean before = FmConfig.COMMON.healingMachineRequiresWrench.get();
        FmConfig.COMMON.healingMachineRequiresWrench.set(true);
        try {
            h.setBlock(POS, CobblemonBlocks.HEALING_MACHINE.defaultBlockState());
            Player player = sneakingWith(h, AllItems.WRENCH.asStack(), true);
            var event = rightClick(h, player, POS);
            check(h, event.isCanceled(), "nobody handled the wrench");
            check(h, h.getLevel().getBlockState(h.absolutePos(POS)).isAir(), "the machine is still there: " + h.getLevel().getBlockState(h.absolutePos(POS)));
            check(h, count(player, MACHINE) == 1, "machines in the inventory: " + count(player, MACHINE));
            check(h, h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(POS)).inflate(3)).isEmpty(), "an item dropped on the floor");
            // the wrench is kept (Create does not wear it)
            check(h, player.getMainHandItem().is(AllItems.WRENCH.get()), "the wrench is gone");
            // the global loot modifier did not eat the item: it never rolled a loot table
            check(h, !player.getInventory().isEmpty(), "empty inventory");
        } finally {
            FmConfig.COMMON.healingMachineRequiresWrench.set(before);
        }
        h.succeed();
    }

    /** On: no Shift, or a pickaxe in hand, or the wrench in the off hand without Shift: the machine stays. */
    @GameTest(template = "empty", batch = "healing_wrench_on")
    public static void onlyShiftAndWrenchDismantle(GameTestHelper h) {
        boolean before = FmConfig.COMMON.healingMachineRequiresWrench.get();
        FmConfig.COMMON.healingMachineRequiresWrench.set(true);
        try {
            h.setBlock(POS, CobblemonBlocks.HEALING_MACHINE.defaultBlockState());
            for (Player player : List.of(sneakingWith(h, AllItems.WRENCH.asStack(), false), sneakingWith(h, new ItemStack(Items.IRON_PICKAXE), true),
                    sneakingWith(h, ItemStack.EMPTY, true))) {
                var event = rightClick(h, player, POS);
                check(h, !event.isCanceled(), "handled the click of " + player.getMainHandItem() + " sneaking " + player.isShiftKeyDown());
                check(h, h.getLevel().getBlockState(h.absolutePos(POS)).is(CobblemonBlocks.HEALING_MACHINE), "the machine is gone");
                check(h, count(player, MACHINE) == 0, "an item was given");
            }
        } finally {
            FmConfig.COMMON.healingMachineRequiresWrench.set(before);
        }
        h.succeed();
    }

    /** On: the PC (and any other block of Cobblemon) is not touched: the pickaxe drops it, the wrench does nothing. */
    @GameTest(template = "empty", batch = "healing_wrench_on")
    public static void pcIsNotTouched(GameTestHelper h) {
        boolean before = FmConfig.COMMON.healingMachineRequiresWrench.get();
        FmConfig.COMMON.healingMachineRequiresWrench.set(true);
        try {
            BlockState pc = CobblemonBlocks.PC.defaultBlockState();
            h.setBlock(POS, pc);
            List<String> got = drops(h, pc, new ItemStack(Items.IRON_PICKAXE));
            check(h, got.equals(List.of("cobblemon:pcx1")), "the PC dropped " + got);
            Player player = sneakingWith(h, AllItems.WRENCH.asStack(), true);
            var event = rightClick(h, player, POS);
            check(h, !event.isCanceled(), "the wrench took the PC");
            check(h, h.getLevel().getBlockState(h.absolutePos(POS)).is(CobblemonBlocks.PC), "the PC is gone");
            check(h, count(player, "cobblemon:pc") == 0, "a PC was given");
        } finally {
            FmConfig.COMMON.healingMachineRequiresWrench.set(before);
        }
        h.succeed();
    }

    /** Off: a pickaxe drops the machine as in Cobblemon, and the wrench does nothing with it (it is no pickup block of Create). */
    @GameTest(template = "empty", batch = "healing_wrench_off")
    public static void offReturnsTheOrdinaryDrop(GameTestHelper h) {
        boolean before = FmConfig.COMMON.healingMachineRequiresWrench.get();
        FmConfig.COMMON.healingMachineRequiresWrench.set(false);
        try {
            BlockState state = CobblemonBlocks.HEALING_MACHINE.defaultBlockState();
            h.setBlock(POS, state);
            check(h, drops(h, state, new ItemStack(Items.IRON_PICKAXE)).equals(List.of(MACHINE + "x1")), "pickaxe drops " + drops(h, state, new ItemStack(Items.IRON_PICKAXE)));
            check(h, drops(h, state, ItemStack.EMPTY).equals(List.of(MACHINE + "x1")), "hand drops " + drops(h, state, ItemStack.EMPTY));
            Player player = sneakingWith(h, AllItems.WRENCH.asStack(), true);
            var event = rightClick(h, player, POS);
            check(h, !event.isCanceled(), "the wrench took the machine with the flag off");
            check(h, h.getLevel().getBlockState(h.absolutePos(POS)).is(CobblemonBlocks.HEALING_MACHINE), "the machine is gone");
            // and the PC, as always
            BlockState pc = CobblemonBlocks.PC.defaultBlockState();
            check(h, drops(h, pc, new ItemStack(Items.IRON_PICKAXE)).equals(List.of("cobblemon:pcx1")), "the PC dropped " + drops(h, pc, new ItemStack(Items.IRON_PICKAXE)));
        } finally {
            FmConfig.COMMON.healingMachineRequiresWrench.set(before);
        }
        h.succeed();
    }
}
