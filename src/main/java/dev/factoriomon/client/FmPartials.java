package dev.factoriomon.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.factoriomon.FactorioMon;

/**
 * Extra models baked for the moving parts of the Calibrator and the Stamp Press. Flywheel keeps partial models in a weak map, so they must be
 * held by static fields and created before model loading ({@link #init()} from the client setup).
 */
public final class FmPartials {
    /** Gimbal ring, modelled with its spin axis along Y. */
    public static final PartialModel CALIBRATOR_RING = PartialModel.of(FactorioMon.id("block/ball_calibrator/ring"));

    /** Short shaft stub entering through the back wall, pointing south like Create's half shaft. */
    public static final PartialModel CALIBRATOR_SHAFT = PartialModel.of(FactorioMon.id("block/ball_calibrator/shaft"));

    /**
     * 0.6.0: the Stamp Press head (Create's pole, a thinner head plate and the steel ball stamp), drawn by
     * {@link StampPressVisual} with Flywheel and by {@link StampPressRenderer} without it. Loading this class from
     * {@link #init()} registers it before model baking, like the Calibrator parts.
     */
    public static final PartialModel STAMP_PRESS_HEAD = PartialModel.of(FactorioMon.id("block/stamp_press/head"));

    /** 1.1.0: the rotor of the Poké Dynamo with its shaft, pointing south like Create's half shaft. */
    public static final PartialModel POKE_DYNAMO_ROTOR = PartialModel.of(FactorioMon.id("block/poke_dynamo/rotor"));

    /** 1.2.0: the belt of the Poké Treadmill over both halves, running north. Its texture is moved by {@link PokeTreadmillRenderer}. */
    public static final PartialModel POKE_TREADMILL_BELT = PartialModel.of(FactorioMon.id("block/poke_treadmill/belt"));

    private FmPartials() {
    }

    public static void init() {
    }
}
