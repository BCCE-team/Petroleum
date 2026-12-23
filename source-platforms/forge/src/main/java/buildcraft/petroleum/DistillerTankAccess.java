package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;

/** Read-only, fail-closed check of the actual exposed fluid storage. */
final class DistillerTankAccess {
    private DistillerTankAccess() {}

    static boolean empty(ServerLevel level, BlockPos pos, BlockState state,
                         AtmosphericDistillerPortEntity port, Direction side) {
        var handler = ((ICapabilityProvider) port).getCapability(ForgeCapabilities.FLUID_HANDLER, side).resolve().orElse(null);
        if (handler == null) return false;
        for (int i = 0; i < handler.getTanks(); i++) if (!handler.getFluidInTank(i).isEmpty()) return false;
        return true;
    }
}
