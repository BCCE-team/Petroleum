package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

public final class FabricBitumenFog {
    private FabricBitumenFog() {}

    /** Returns -1 for air, any other liquid, or an eye at or above the local surface. */
    public static int colorAt(BlockGetter level, Vec3 eye) {
        BlockPos pos = BlockPos.containing(eye);
        FluidState state = level.getFluidState(pos);
        Fluid fluid = state.getType();
        int temperature;
        if (isPhase(fluid, FabricBitumen.NORMAL)) temperature = Bitumen.TEMPERATURE;
        else if (isPhase(fluid, FabricBitumen.HOT)) temperature = Bitumen.HOT_TEMPERATURE;
        else if (isPhase(fluid, FabricBitumen.BOILING)) temperature = Bitumen.BOILING_TEMPERATURE;
        else {
            var fraction = fractionAt(level, eye);
            return fraction == null ? -1 : fraction.fogColor;
        }
        return eye.y() < pos.getY() + state.getHeight(level, pos) ? BitumenFog.color(temperature) : -1;
    }

    private static PetroleumFraction fractionAt(BlockGetter level, Vec3 eye) {
        BlockPos pos = BlockPos.containing(eye);
        FluidState state = level.getFluidState(pos);
        if (eye.y() >= pos.getY() + state.getHeight(level, pos)) return null;
        Fluid fluid = state.getType();
        for (FabricFraction phase : FabricFraction.FRACTIONS.values()) {
            if (fluid == phase.source || fluid == phase.flowing) return phase.fraction;
        }
        return null;
    }

    public static float distanceAt(BlockGetter level, Vec3 eye) {
        var fraction = fractionAt(level, eye);
        return fraction == null ? BitumenFog.END : fraction.fogEnd;
    }

    private static boolean isPhase(Fluid fluid, FabricBitumen phase) {
        return fluid == phase.source || fluid == phase.flowing;
    }
}
