package dev.factoriomon.automation;

import com.cobblemon.mod.common.block.FossilAnalyzerBlock;
import com.cobblemon.mod.common.block.RestorationTankBlock;
import com.cobblemon.mod.common.block.campfirepot.CampfireBlock;
import com.cobblemon.mod.common.block.tmmachine.TMMachineBlock;
import com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import dev.factoriomon.config.FmConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Mechanical Arm targets among Cobblemon blocks (DESIGN_0_2.md, section 3). The arm moves items through the block's
 * item handler from above ({@code Direction.UP}), the capabilities registered in {@link FmAutomation} decide what may
 * go in and out. The Display Case is left to funnels: an arm point there was decided against.
 */
public final class CobbleArmPoints {
    private CobbleArmPoints() {
    }

    /**
     * Gilded chests except the Gimmighoul chest: put in and take out. Cobblemon lets items out of a gilded chest only
     * through its bottom, as a hopper would take them; the arm reaches in from above like a player, so its point asks
     * for the chest's handler without a side.
     */
    public static final class GildedChest extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return FmConfig.on(FmConfig.COMMON.gildedChests) && GildedChestStorage.isRealChest(state);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new ChestPoint(this, level, pos, state);
        }
    }

    /** Campfire pot: from above, seasonings go to their slots and the rest to the grid; only the dish is taken. */
    public static final class CampfirePot extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return FmConfig.on(FmConfig.COMMON.campfirePots) && state.getBlock() instanceof CampfireBlock;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new TopPoint(this, level, pos, state, .75);
        }
    }

    /** Fossil Analyzer: deposit only, one fossil at a time. */
    public static final class FossilAnalyzer extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return FmConfig.on(FmConfig.COMMON.fossilMachines) && state.getBlock() instanceof FossilAnalyzerBlock;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new AllArmInteractionPointTypes.DepositOnlyArmInteractionPoint(this, level, pos, state);
        }
    }

    /** Restoration Tank: organic material in, returned bottles and bowls out. */
    public static final class RestorationTank extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return FmConfig.on(FmConfig.COMMON.fossilMachines) && state.getBlock() instanceof RestorationTankBlock;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new ArmInteractionPoint(this, level, pos, state);
        }
    }

    /** TM Machine (1.1.0): Blank TMs and ingredients in, finished TMs out ({@link TmMachineHandler}). */
    public static final class TmMachine extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return FmConfig.on(FmConfig.COMMON.tmMachines) && state.getBlock() instanceof TMMachineBlock;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new TopPoint(this, level, pos, state, .75);
        }
    }

    /** The gilded chest's handler without a side (see {@link GildedChest}), aimed at the lid. */
    private static final class ChestPoint extends ArmInteractionPoint {
        ChestPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        protected Vec3 getInteractionPositionVector() {
            return Vec3.atLowerCornerOf(pos).add(.5, .875, .5);
        }

        @Override
        protected IItemHandler getHandler(ArmBlockEntity arm) {
            if (cachedHandler == null && level instanceof ServerLevel server) {
                if (server.getBlockEntity(pos) == null) {
                    return null;
                }
                cachedHandler = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, server, pos, null,
                        () -> !arm.isRemoved(), () -> cachedHandler = null);
            }
            return cachedHandler == null ? null : cachedHandler.getCapability();
        }
    }

    /** Aims at the top of the block, where a player would reach in. */
    private static final class TopPoint extends ArmInteractionPoint {
        private final double height;

        TopPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state, double height) {
            super(type, level, pos, state);
            this.height = height;
        }

        @Override
        protected Vec3 getInteractionPositionVector() {
            return Vec3.atLowerCornerOf(pos).add(.5, height, .5);
        }
    }
}
