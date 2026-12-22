package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;

abstract class AsphaltNeighborBlock extends Block {
    AsphaltNeighborBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block source,
            Orientation from, boolean moving) {
        asphaltNeighborChanged(level, pos);
    }

    abstract void asphaltNeighborChanged(Level level, BlockPos pos);
}
