package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

abstract class PlasticGlassBase extends TransparentBlock {
    PlasticGlassBase(Properties props) {
        super(props);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return updateConnection(state, direction, neighbor);
    }

    abstract BlockState updateConnection(BlockState state, Direction direction, BlockState neighbor);
}
