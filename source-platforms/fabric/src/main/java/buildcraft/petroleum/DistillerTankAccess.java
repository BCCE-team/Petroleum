package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;

/** Read-only, fail-closed check of the actual exposed fluid storage. */
final class DistillerTankAccess {
    private DistillerTankAccess() {}

    static boolean empty(ServerLevel level, BlockPos pos, BlockState state,
                         AtmosphericDistillerPortEntity port, Direction side) {
        var storage = FluidStorage.SIDED.find(level, pos, state, port, side);
        if (storage == null) return false;
        for (var view : storage) if (view.getAmount() != 0) return false;
        return true;
    }
}
