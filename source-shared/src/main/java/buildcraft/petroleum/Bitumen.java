package buildcraft.petroleum;

import net.minecraft.world.phys.Vec3;

/** All bitumen phases are non-renewable; their world flow is slower and shorter than crude oil. */
public final class Bitumen {
    public static final String ID = "bitumen";
    public static final String HOT_ID = "bitumen_heat_1";
    public static final String BOILING_ID = "bitumen_heat_2";
    public static final String STILL_SPRITE = "blocks/fluids/bitumen/still";
    public static final String FLOW_SPRITE = "blocks/fluids/bitumen/flow";
    public static final int DENSITY = 1100;
    public static final int VISCOSITY = 12000;
    public static final int TEMPERATURE = 350;
    public static final int HOT_TEMPERATURE = 475;
    public static final int BOILING_TEMPERATURE = 600;
    public static final int TICK_DELAY = 60;
    public static final int SLOPE_DISTANCE = 2;
    public static final int LEVEL_DROP = 3;

    // The block-contact penalty is separate from the fluid’s ordinary motion drag.
    static final Vec3 CONTACT_DRAG = new Vec3(0.60, 0.25, 0.60);

    private Bitumen() {}
}
