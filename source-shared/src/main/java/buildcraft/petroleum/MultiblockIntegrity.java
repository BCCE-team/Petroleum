package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Prevent replacement before any section/block-entity mutation. A legal assembly, dismantle
 * or rollback can authorize only the exact old and new states at one position in one world.
 */
public final class MultiblockIntegrity {
    private record Mutation(Level level, BlockPos pos, BlockState before, BlockState after) {}
    private static final ThreadLocal<Mutation> PERMITTED = new ThreadLocal<>();

    private MultiblockIntegrity() {}

    public static boolean isProtected(BlockState state) {
        return state.getBlock() instanceof ProtectedMultiblockPart;
    }

    /** Used by the chunk mutation guard. Client packets and prediction are never blocked here. */
    public static boolean permits(Level level, BlockPos pos, BlockState before, BlockState after) {
        if (!(level instanceof ServerLevel) || !(before.getBlock() instanceof ProtectedMultiblockPart part)) return true;
        if (before.equals(after) || part.isSameMultiblockPart(before, after)) return true;
        Mutation allowed = PERMITTED.get();
        return allowed != null && allowed.level() == level && allowed.pos().equals(pos)
                && allowed.before().equals(before) && allowed.after().equals(after);
    }

    /** Call exclusively from a validated, atomic multiblock transaction. Never uses a broad bypass. */
    static boolean replace(Level level, BlockPos pos, BlockState before, BlockState after, int flags) {
        if (!(level instanceof ServerLevel) || !level.getBlockState(pos).equals(before)) return false;
        Mutation previous = PERMITTED.get();
        PERMITTED.set(new Mutation(level, pos.immutable(), before, after));
        try {
            return level.setBlock(pos, after, flags);
        } finally {
            if (previous == null) PERMITTED.remove();
            else PERMITTED.set(previous);
        }
    }
}
