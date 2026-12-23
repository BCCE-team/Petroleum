package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

final class DistillerNeighborUpdates {
    private DistillerNeighborUpdates() {}

    static void notify(Level level, BlockPos pos) {
        level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock(), null);
    }
}
