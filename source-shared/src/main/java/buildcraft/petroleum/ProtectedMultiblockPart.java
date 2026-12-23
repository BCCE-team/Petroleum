package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockState;

/** Implement on a structural part that may only be removed by its multiblock transaction. */
public interface ProtectedMultiblockPart {
    /** True for state updates preserving the same structural identity (for example a lit terminal). */
    boolean isSameMultiblockPart(BlockState before, BlockState after);
}
