package dev.factoriomon.display;

import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.PercentOrProgressBarDisplaySource;

/** Display source (0.8.0): progress of the running recipe of the Ball Calibrator. Value logic is in {@link DisplayValues}. */
public class CalibratorProgressSource extends PercentOrProgressBarDisplaySource {
    @Override
    protected Float getProgress(DisplayLinkContext context) {
        return DisplayValues.calibratorProgress(context.getSourceBlockEntity());
    }

    @Override
    protected boolean progressBarActive(DisplayLinkContext context) {
        return context.sourceConfig().getInt("Mode") == 1;
    }

    @Override
    protected boolean allowsLabeling(DisplayLinkContext context) {
        return true;
    }
}
