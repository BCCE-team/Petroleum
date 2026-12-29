package buildcraft.petroleum;

import net.minecraft.world.level.material.Fluid;

/** Use existing version-specific vanilla registry lookup; no fluid NBT encoding each tick. */
public final class EngineFuelLookup {
    private EngineFuelLookup(){}
    public static String id(Fluid fluid){return DistillerRegistry.name(fluid);}
}
