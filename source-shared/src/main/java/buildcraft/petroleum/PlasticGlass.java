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

final class PlasticGlass extends PlasticGlassBase {
    private static final Map<Direction, BooleanProperty> CONNECTIONS = new EnumMap<>(Direction.class);

    static {
        for (Direction direction : Direction.values()) {
            CONNECTIONS.put(direction, BooleanProperty.create(direction.getName()));
        }
    }

    PlasticGlass(Properties props) {
        super(props);
        BlockState state = defaultBlockState();
        for (BooleanProperty property : CONNECTIONS.values()) state = state.setValue(property, false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        for (BooleanProperty property : CONNECTIONS.values()) builder.add(property);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return refresh(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    static BlockState refresh(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            state = withConnection(state, direction, level.getBlockState(pos.relative(direction)));
        }
        return state;
    }

    @Override
    BlockState updateConnection(BlockState state, Direction direction, BlockState neighbor) {
        return withConnection(state, direction, neighbor);
    }

    private static BlockState withConnection(BlockState state, Direction direction, BlockState neighbor) {
        return state.setValue(CONNECTIONS.get(direction), neighbor.getBlock() instanceof PlasticGlass);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        BlockState rotated = state;
        for (Direction direction : Direction.values()) {
            rotated = rotated.setValue(CONNECTIONS.get(rotation.rotate(direction)), state.getValue(CONNECTIONS.get(direction)));
        }
        return rotated;
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state;
        for (Direction direction : Direction.values()) {
            mirrored = mirrored.setValue(CONNECTIONS.get(mirror.mirror(direction)), state.getValue(CONNECTIONS.get(direction)));
        }
        return mirrored;
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState neighbor, Direction direction) {
        return PlasticBlocks.hasCoveredFace(state, neighbor, direction);
    }
}
