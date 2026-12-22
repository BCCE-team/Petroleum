package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;

abstract class PlasticPaneBase extends IronBarsBlock {
    PlasticPaneBase(Properties props) {
        super(props);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        BlockState updated = super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random);
        return updateJoins(updated, level, pos, direction, neighbor);
    }

    abstract BlockState updateJoins(BlockState state, BlockGetter level, BlockPos pos, Direction direction, BlockState neighbor);
}
