package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;

abstract class PlasticPaneBase extends IronBarsBlock {
    PlasticPaneBase(Properties props) {
        super(props);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        BlockState updated = super.updateShape(state, direction, neighbor, level, pos, neighborPos);
        return updateJoins(updated, level, pos, direction, neighbor);
    }

    abstract BlockState updateJoins(BlockState state, BlockGetter level, BlockPos pos, Direction direction, BlockState neighbor);
}
