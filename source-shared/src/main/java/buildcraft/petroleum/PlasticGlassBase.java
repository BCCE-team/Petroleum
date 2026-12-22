package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

abstract class PlasticGlassBase extends TransparentBlock {
    PlasticGlassBase(Properties props) {
        super(props);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return updateConnection(state, direction, neighbor);
    }

    abstract BlockState updateConnection(BlockState state, Direction direction, BlockState neighbor);
}
