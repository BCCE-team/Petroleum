package buildcraft.petroleum;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

final class PlasticSurface {
    private static final Direction[] FACES = Direction.values();
    private static final Map<BlockState, Integer> VOLUMES = new ConcurrentHashMap<>();

    private PlasticSurface() {}

    static boolean usesMesh(PlasticBlocks.Variant variant) {
        return variant != null && variant.material().transparent && variant.shape() != PlasticBlocks.Shape.PANE;
    }

    private static int volume(BlockState state) {
        var variant = PlasticBlocks.variant(state.getBlock());
        if (!usesMesh(variant)) return 0;
        if (variant.shape() == PlasticBlocks.Shape.BLOCK) return 255;
        return VOLUMES.computeIfAbsent(state, PlasticSurface::sampleShape);
    }

    private static int sampleShape(BlockState state) {
        int result = 0;
        for (var box : state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()) {
            for (int cell = 0; cell < 8; cell++) {
                if (box.contains(0.25 + 0.5 * cellX(cell), 0.25 + 0.5 * cellY(cell), 0.25 + 0.5 * cellZ(cell))) {
                    result |= 1 << cell;
                }
            }
        }
        return result;
    }

    static void emit(BlockGetter level, BlockPos pos, BlockState state, PatchSink sink) {
        var nearby = new Neighborhood(level, pos, volume(state));
        for (Direction face : FACES) {
            Direction right = right(face);
            Direction down = down(face);
            for (int cell = 0; cell < 8; cell++) {
                if ((nearby.center & (1 << cell)) == 0) continue;
                int cellX = cellX(cell), cellY = cellY(cell), cellZ = cellZ(cell);
                int outerX = cellX + face.getStepX(), outerY = cellY + face.getStepY(), outerZ = cellZ + face.getStepZ();
                if (nearby.solid(outerX, outerY, outerZ)) continue;
                int frame = 0;
                if (!nearby.continues(cellX, cellY, cellZ, outerX, outerY, outerZ, right.getOpposite())) frame |= 1;
                if (!nearby.continues(cellX, cellY, cellZ, outerX, outerY, outerZ, right)) frame |= 2;
                if (!nearby.continues(cellX, cellY, cellZ, outerX, outerY, outerZ, down.getOpposite())) frame |= 4;
                if (!nearby.continues(cellX, cellY, cellZ, outerX, outerY, outerZ, down)) frame |= 8;
                Direction cull = ((outerX | outerY | outerZ) & ~1) != 0 ? face : null;
                sink.emit(face, cell, frame, cull);
            }
        }
    }

    static int cellX(int cell) { return cell & 1; }
    static int cellY(int cell) { return (cell >> 1) & 1; }
    static int cellZ(int cell) { return (cell >> 2) & 1; }

    static int tile(Direction face, int cell, int frame) {
        return 16 * (along(cell, right(face)) + 2 * along(cell, down(face))) + frame;
    }

    private static int along(int cell, Direction direction) {
        return switch (direction) {
            case EAST -> cellX(cell);
            case WEST -> 1 - cellX(cell);
            case UP -> cellY(cell);
            case DOWN -> 1 - cellY(cell);
            case SOUTH -> cellZ(cell);
            case NORTH -> 1 - cellZ(cell);
        };
    }

    private static Direction right(Direction face) {
        return switch (face) {
            case UP, DOWN, SOUTH -> Direction.EAST;
            case NORTH -> Direction.WEST;
            case WEST -> Direction.SOUTH;
            case EAST -> Direction.NORTH;
        };
    }

    private static Direction down(Direction face) {
        return switch (face) {
            case UP -> Direction.SOUTH;
            case DOWN -> Direction.NORTH;
            default -> Direction.DOWN;
        };
    }

    interface PatchSink {
        void emit(Direction face, int cell, int frame, Direction cull);
    }

    private static final class Neighborhood {
        private final BlockGetter level;
        private final BlockPos pos;
        private final int center;
        private final int[] volumes = new int[27];

        Neighborhood(BlockGetter level, BlockPos pos, int center) {
            this.level = level;
            this.pos = pos;
            this.center = center;
            Arrays.fill(volumes, -1);
            volumes[13] = center;
        }

        boolean solid(int cellX, int cellY, int cellZ) {
            int offsetX = cellX >> 1, offsetY = cellY >> 1, offsetZ = cellZ >> 1;
            int index = 13 + offsetX + 3 * offsetY + 9 * offsetZ;
            int volume = volumes[index];
            if (volume < 0) {
                volume = volume(level.getBlockState(pos.offset(offsetX, offsetY, offsetZ)));
                volumes[index] = volume;
            }
            return (volume & (1 << ((cellX & 1) | ((cellY & 1) << 1) | ((cellZ & 1) << 2)))) != 0;
        }

        boolean continues(int cellX, int cellY, int cellZ, int outerX, int outerY, int outerZ, Direction edge) {
            int stepX = edge.getStepX(), stepY = edge.getStepY(), stepZ = edge.getStepZ();
            return solid(cellX + stepX, cellY + stepY, cellZ + stepZ)
                    && !solid(outerX + stepX, outerY + stepY, outerZ + stepZ);
        }
    }
}
