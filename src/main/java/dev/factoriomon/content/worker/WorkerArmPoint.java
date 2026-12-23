package dev.factoriomon.content.worker;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Lets the Mechanical Arm feed the Poké Dynamo and the Poké Hearth; it can only put berries in. */
public final class WorkerArmPoint {
    private WorkerArmPoint() {
    }

    public static final class Type extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return FmBlocks.POKE_DYNAMO.has(state) || FmBlocks.POKE_TREADMILL.has(state) || state.getBlock() instanceof WorkerBlock<?>;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new ArmInteractionPoint(this, level, pos, state) {
                @Override
                protected Vec3 getInteractionPositionVector() {
                    return Vec3.atLowerCornerOf(pos).add(.5, 1, .5);
                }

                @Override
                public void cycleMode() {
                }
            };
        }
    }
}
