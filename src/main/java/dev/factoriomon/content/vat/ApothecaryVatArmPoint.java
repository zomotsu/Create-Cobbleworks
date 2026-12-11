package dev.factoriomon.content.vat;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import dev.factoriomon.registry.FmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Lets the Mechanical Arm select the Apothecary Vat (0.8.0): it inserts into the input and takes from the output through
 * the block's item handler, as it does with the Calibrator. The vat is a full block, so the point is its top face.
 */
public class ApothecaryVatArmPoint extends ArmInteractionPoint {
    public ApothecaryVatArmPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    @Override
    protected Vec3 getInteractionPositionVector() {
        return Vec3.atLowerCornerOf(pos).add(.5, 1, .5);
    }

    public static class Type extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return FmBlocks.APOTHECARY_VAT.has(state);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new ApothecaryVatArmPoint(this, level, pos, state);
        }
    }
}
