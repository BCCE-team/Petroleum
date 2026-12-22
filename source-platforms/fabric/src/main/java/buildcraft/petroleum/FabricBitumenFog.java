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
        else return -1;
        return eye.y() < pos.getY() + state.getHeight(level, pos) ? BitumenFog.color(temperature) : -1;
    }

    private static boolean isPhase(Fluid fluid, FabricBitumen phase) {
        return fluid == phase.source || fluid == phase.flowing;
    }
}
