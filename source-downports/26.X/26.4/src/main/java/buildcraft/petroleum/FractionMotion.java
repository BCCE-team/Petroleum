package buildcraft.petroleum;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** 26.4+ handles drag directly through the registered Fluid.Properties.drag.
 * Do not apply a second friction penalty from the block callback. */
final class FractionMotion {
    private FractionMotion() {}

    static void contact(Level level, Entity entity, PetroleumFraction fraction) {
        if (!fraction.isGas() && !entity.isSpectator()) entity.resetFallDistance();
    }
}
