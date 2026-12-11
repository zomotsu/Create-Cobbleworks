package dev.factoriomon.content.calibrator;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Lets the Mechanical Arm select the Calibrator: it inserts balls into the input and takes balls and scrap from
 * the output through the block's item handler (the die is not part of it). Same as Create's Millstone point.
 */
public final class CalibratorArmPoint {
    private CalibratorArmPoint() {
    }

    public static final class Type extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return FmBlocks.BALL_CALIBRATOR.has(state);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new ArmInteractionPoint(this, level, pos, state) {
                @Override
                protected Vec3 getInteractionPositionVector() {
                    return Vec3.atLowerCornerOf(pos).add(.5, 1, .5);
                }
            };
        }
    }
}
