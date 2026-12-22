package buildcraft.petroleum;

import net.minecraft.world.level.block.Block;

public final class AsphaltSurface extends Block {
    private static final float VANILLA_GROUND_DRAG = 0.6F * 0.91F;
    private static final float GROUND_SPEED_MULTIPLIER = 1.60F;

    // Vanilla multiplies the carried horizontal velocity by the block factor.
    // For sustained movement, speed is input / (1 - drag * factor).
    // Calibrate for +30% sustained ground speed instead of multiplying the carried speed by 1.30.
    private static final float SURFACE_SPEED_FACTOR =
            (1.0F - (1.0F - VANILLA_GROUND_DRAG) / GROUND_SPEED_MULTIPLIER) / VANILLA_GROUND_DRAG;

    public AsphaltSurface(Properties properties) {
        super(properties.speedFactor(SURFACE_SPEED_FACTOR));
    }
}
