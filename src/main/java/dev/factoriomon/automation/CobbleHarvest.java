package dev.factoriomon.automation;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.CobblemonSounds;
import com.cobblemon.mod.common.api.tags.CobblemonBlockTags;
import com.cobblemon.mod.common.block.ApricornBlock;
import com.cobblemon.mod.common.block.BerryBlock;
import com.cobblemon.mod.common.block.HeartyGrainsBlock;
import com.cobblemon.mod.common.block.RevivalHerbBlock;
import com.cobblemon.mod.common.block.TumblestoneBlock;
import com.cobblemon.mod.common.block.entity.BerryBlockEntity;
import com.cobblemon.mod.common.item.TumblestoneItem;
import com.simibubi.create.AllTags;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterBlock;
import dev.factoriomon.config.FmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/**
 * What a Create Mechanical Harvester does with Cobblemon crops (DESIGN_0_2.md, section 2). Called by
 * {@code HarvesterMovementBehaviourMixin} before Create's own logic; {@code true} means the block is ours and Create
 * must not touch it. Only ripe crops are picked and the plant always stays, whatever Create's
 * {@code harvestPartiallyGrown} and {@code harvesterReplants} say: these are perennials.
 * <ul>
 * <li>Apricorns ({@code age} 0..3): at 3 the block loot table (apricorn, 10% seed) and back to 0, as
 * {@code ApricornBlock.harvest} does.</li>
 * <li>Apricorn leaves: left alone, otherwise Create cuts them and every apricorn on them falls off.</li>
 * <li>Berry bushes ({@code age} 0..5): at 5 {@code BerryBlockEntity.harvest}, which returns the berries of every
 * growth point (mutations included), sets {@code age} 3 and restarts the timers. Create alone would take the empty
 * loot table of a fruiting bush and reset it to a seedling.</li>
 * <li>Hearty grains (two halves, {@code age} 0..6): at 6 the top half is reaped (its loot, 2–3 grains) and the
 * bottom half goes to 3, as Cobblemon does when the top is broken.</li>
 * <li>Revival Herb (0.8.0, {@code age} 0..8): at 8 the block loot table, minus one herb (the replanting, as Create takes one
 * seed), and back to age 0 <b>with the mutation cleared</b>: Create's own cut keeps {@code mutation}, so a mutated bush
 * would regrow mutated for ever without new mulch. Unripe herbs are left alone. Mint, leek and vivichoke are plain
 * {@code CropBlock}s that Create already picks.</li>
 * <li>Tumblestone (1.1.0, four blocks from bud to cluster, all three colours): the cluster gives its loot minus one stone, which
 * is planted back as a small bud facing the same way. Buds are left alone. Create itself ignores these blocks and stops at them.</li>
 * </ul>
 * Cobblemon's harvest events need a player and are not fired, as with its own shears and dispensers.
 */
public final class CobbleHarvest {
    public static final int APRICORN_RIPE = 3;
    public static final int BERRY_RIPE = 5;
    public static final int BERRY_AFTER_HARVEST = 3;
    public static final int GRAINS_RIPE = 6;
    public static final int GRAINS_AFTER_HARVEST = 3;

    private CobbleHarvest() {
    }

    /**
     * @param sink where the drops go: the contraption's storage, or the ground (Create's {@code collectOrDropItem})
     * @return whether the block is handled here and Create must skip it
     */
    public static boolean visit(Level level, BlockPos pos, Consumer<ItemStack> sink) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        BlockState state = server.getBlockState(pos);
        if (state.isAir() || AllTags.AllBlockTags.NON_HARVESTABLE.matches(state)) {
            return false;
        }
        Block block = state.getBlock();
        if (block instanceof ApricornBlock && FmConfig.on(FmConfig.COMMON.harvestApricorns)) {
            if (state.getValue(BlockStateProperties.AGE_3) == APRICORN_RIPE) {
                harvestApricorn(server, pos, state, sink);
            }
            return true;
        }
        if (state.is(CobblemonBlockTags.APRICORN_LEAVES) && FmConfig.on(FmConfig.COMMON.keepApricornLeaves)) {
            return true;
        }
        if (block instanceof BerryBlock && FmConfig.on(FmConfig.COMMON.harvestBerries)) {
            if (state.getValue(BerryBlock.Companion.getAGE()) == BERRY_RIPE) {
                harvestBerry(server, pos, state, sink);
            }
            return true;
        }
        if (block instanceof HeartyGrainsBlock && FmConfig.on(FmConfig.COMMON.harvestHeartyGrains)) {
            harvestGrains(server, pos, state, sink);
            return true;
        }
        if (block instanceof RevivalHerbBlock herb && FmConfig.on(FmConfig.COMMON.harvestRevivalHerbs)) {
            if (herb.isMaxAge(state)) {
                harvestRevivalHerb(server, pos, state, herb, sink);
            }
            return true;
        }
        if (block instanceof TumblestoneBlock stone && FmConfig.on(FmConfig.COMMON.harvestTumblestone)) {
            if (stone.getStage() == TumblestoneBlock.MAX_STAGE) {
                harvestTumblestone(server, pos, state, sink);
            }
            return true;
        }
        return false;
    }

    /**
     * Apricorns and tumblestone of any age while their flags are on (only the ripe ones are picked): a moving harvester may enter them
     * although they have a collision box (Create's {@code isValidOther}, asked when it checks contraption collisions),
     * and a contraption being assembled leaves them in place, as Create does with crops without a collision box
     * ({@code FmAutomation}, Create's movement checks).
     */
    public static boolean passesThrough(BlockState state) {
        return state.getBlock() instanceof ApricornBlock && FmConfig.on(FmConfig.COMMON.harvestApricorns)
                || state.getBlock() instanceof TumblestoneBlock && FmConfig.on(FmConfig.COMMON.harvestTumblestone);
    }

    /**
     * Whether an assembling contraption leaves the block in place. Tumblestone only beside a harvester: anywhere else it may be a
     * decoration of the contraption, which travels with it as in Create.
     */
    public static boolean staysPut(BlockState state, Level level, BlockPos pos) {
        if (!passesThrough(state)) {
            return false;
        }
        if (state.getBlock() instanceof ApricornBlock) {
            return true;
        }
        for (Direction side : Direction.values()) {
            if (level.getBlockState(pos.relative(side)).getBlock() instanceof HarvesterBlock) {
                return true;
            }
        }
        return false;
    }

    private static void harvestApricorn(ServerLevel level, BlockPos pos, BlockState state, Consumer<ItemStack> sink) {
        var drops = Block.getDrops(state, level, pos, null);
        BlockState reset = state.setValue(BlockStateProperties.AGE_3, 0);
        level.setBlock(pos, reset, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(reset));
        effects(level, pos, state, CobblemonSounds.APRICORN_HARVEST);
        drops.forEach(sink);
    }

    /** The ripe Revival Herb: loot minus one herb, a fresh bush of the same wildness (age 0, no mutation). */
    static void harvestRevivalHerb(ServerLevel level, BlockPos pos, BlockState state, RevivalHerbBlock herb, Consumer<ItemStack> sink) {
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, null));
        subtractOne(drops, CobblemonItems.REVIVAL_HERB);
        BlockState reset = copyProperty(state, herb.defaultBlockState(), "is_wild");
        level.setBlock(pos, reset, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(reset));
        effects(level, pos, state, null);
        drops.forEach(sink);
    }

    /** The cluster: loot minus the stone planted back, a small bud on the same face. */
    private static void harvestTumblestone(ServerLevel level, BlockPos pos, BlockState state, Consumer<ItemStack> sink) {
        for (TumblestoneItem stone : List.of(CobblemonItems.TUMBLESTONE, CobblemonItems.SKY_TUMBLESTONE, CobblemonItems.BLACK_TUMBLESTONE)) {
            if (!growsInto(stone.getBlock(), state.getBlock())) {
                continue;
            }
            List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, null));
            subtractOne(drops, stone);
            BlockState bud = copyProperty(state, copyProperty(state, stone.getBlock().defaultBlockState(), "facing"), "waterlogged");
            level.setBlock(pos, bud, Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(bud));
            effects(level, pos, state, null);
            drops.forEach(sink);
            return;
        }
    }

    private static boolean growsInto(Block bud, Block cluster) {
        Block stage = bud;
        while (stage instanceof TumblestoneBlock stone && stage != cluster) {
            stage = stone.getNextStage();
        }
        return stage == cluster;
    }

    /** Takes one item of the given kind out of the drops (the replanting); the stack that held it shrinks. */
    private static void subtractOne(List<ItemStack> drops, net.minecraft.world.item.Item item) {
        for (ItemStack stack : drops) {
            if (stack.is(item) && !stack.isEmpty()) {
                stack.shrink(1);
                return;
            }
        }
    }

    /** Copies a property by its name: the Kotlin companion getters are less stable than the names. */
    private static BlockState copyProperty(BlockState from, BlockState to, String name) {
        Property<?> property = from.getBlock().getStateDefinition().getProperty(name);
        return property == null ? to : copy(from, to, property);
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property) {
        return to.setValue(property, from.getValue(property));
    }

    private static void harvestBerry(ServerLevel level, BlockPos pos, BlockState state, Consumer<ItemStack> sink) {
        if (!(level.getBlockEntity(pos) instanceof BerryBlockEntity bush)) {
            return;
        }
        Collection<ItemStack> drops = bush.harvest(level, state, pos);
        effects(level, pos, state, CobblemonSounds.BERRY_HARVEST);
        drops.forEach(sink);
    }

    private static void harvestGrains(ServerLevel level, BlockPos pos, BlockState state, Consumer<ItemStack> sink) {
        IntegerProperty age = HeartyGrainsBlock.Companion.getAGE();
        var half = HeartyGrainsBlock.Companion.getHALF();
        boolean upper = state.getValue(half) == DoubleBlockHalf.UPPER;
        BlockPos topPos = upper ? pos : pos.above();
        BlockPos bottomPos = upper ? pos.below() : pos;
        BlockState top = level.getBlockState(topPos);
        BlockState bottom = level.getBlockState(bottomPos);
        if (!(top.getBlock() instanceof HeartyGrainsBlock) || top.getValue(half) != DoubleBlockHalf.UPPER
                || top.getValue(age) < GRAINS_RIPE
                || !(bottom.getBlock() instanceof HeartyGrainsBlock) || bottom.getValue(half) != DoubleBlockHalf.LOWER) {
            return;
        }
        var drops = Block.getDrops(top, level, topPos, null);
        level.setBlock(topPos, top.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
        BlockState reset = level.getBlockState(bottomPos);
        if (reset.getBlock() instanceof HeartyGrainsBlock && reset.getValue(age) > GRAINS_AFTER_HARVEST) {
            reset = reset.setValue(age, GRAINS_AFTER_HARVEST);
            level.setBlock(bottomPos, reset, Block.UPDATE_ALL);
        }
        level.gameEvent(GameEvent.BLOCK_CHANGE, bottomPos, GameEvent.Context.of(reset));
        effects(level, topPos, top, null);
        drops.forEach(sink);
    }

    /** Block particles as Create's harvester makes them, and Cobblemon's harvest sound (or the block's break sound). */
    private static void effects(ServerLevel level, BlockPos pos, BlockState state, SoundEvent sound) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 12, .25, .25, .25, .05);
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1f, 1f);
        } else {
            var type = state.getSoundType(level, pos, null);
            level.playSound(null, pos, type.getBreakSound(), SoundSource.BLOCKS, (type.getVolume() + 1f) / 2f, type.getPitch() * .8f);
        }
    }
}
