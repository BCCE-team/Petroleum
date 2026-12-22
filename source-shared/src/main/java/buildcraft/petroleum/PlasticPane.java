package buildcraft.petroleum;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

final class PlasticPane extends PlasticPaneBase {
    private static final Map<Direction, BooleanProperty> JOINS = new EnumMap<>(Direction.class);

    static {
        for (Direction direction : Direction.values()) {
            JOINS.put(direction, BooleanProperty.create("joined_" + direction.getName()));
        }
    }

    PlasticPane(Properties props) {
        super(props);
        BlockState state = defaultBlockState();
        for (BooleanProperty property : JOINS.values()) state = state.setValue(property, false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        for (BooleanProperty property : JOINS.values()) builder.add(property);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return refresh(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
    }

    static BlockState refresh(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            state = withJoin(state, direction, level.getBlockState(pos.relative(direction)));
        }
        return state;
    }

    @Override
    BlockState updateJoins(BlockState state, BlockGetter level, BlockPos pos, Direction direction, BlockState neighbor) {
        BlockState updated = withJoin(state, direction, neighbor);
        if (direction.getAxis().isHorizontal()) {
            updated = withJoin(updated, Direction.UP, level.getBlockState(pos.above()));
            updated = withJoin(updated, Direction.DOWN, level.getBlockState(pos.below()));
        }
        return updated;
    }

    private static BlockState withJoin(BlockState state, Direction direction, BlockState neighbor) {
        boolean connected = neighbor.getBlock() instanceof PlasticPane;
        if (connected) {
            if (direction.getAxis().isHorizontal()) {
                connected = state.getValue(PROPERTY_BY_DIRECTION.get(direction));
            } else {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BooleanProperty arm = PROPERTY_BY_DIRECTION.get(side);
                    if (state.getValue(arm) && !neighbor.getValue(arm)) {
                        connected = false;
                        break;
                    }
                }
            }
        }
        return state.setValue(JOINS.get(direction), connected);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        BlockState rotated = super.rotate(state, rotation);
        for (Direction direction : Direction.values()) {
            rotated = rotated.setValue(JOINS.get(rotation.rotate(direction)), state.getValue(JOINS.get(direction)));
        }
        return rotated;
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = super.mirror(state, mirror);
        for (Direction direction : Direction.values()) {
            mirrored = mirrored.setValue(JOINS.get(mirror.mirror(direction)), state.getValue(JOINS.get(direction)));
        }
        return mirrored;
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState neighbor, Direction direction) {
        return PlasticBlocks.hasCoveredFace(state, neighbor, direction);
    }
}
