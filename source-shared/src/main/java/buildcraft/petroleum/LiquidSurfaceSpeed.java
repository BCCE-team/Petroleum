package buildcraft.petroleum;

/**
 * Vanilla uses the block beneath the entity when the current block's speed
 * factor is exactly 1.0, except for water and bubble columns. Custom liquids
 * have no such exemption. The nearest representable float below 1.0 selects
 * the liquid's own neutral factor instead of inheriting a road's acceleration
 * (or a slow ground block). This does not mark petroleum as water or change
 * its viscosity, buoyancy, fire behaviour, or the gas profile.
 */
final class LiquidSurfaceSpeed {
    static final float NEUTRAL = Math.nextDown(1.0F);

    private LiquidSurfaceSpeed() {}
}
