package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Tracks whether chunk compilation actually used our concealment hook.
 * A replacement renderer may bypass the vanilla region; in that case render an x-ray preview.
 */
public final class DistillerPreviewOcclusion {
    private static volatile BlockPos lastHiddenOrigin;

    private DistillerPreviewOcclusion() {}

    public static boolean hideMaterial(BlockPos pos,BlockState state) {
        BlockPos origin = DistillerClientPreview.origin();
        if (origin != null && DistillerClientPreview.hides(pos,state)) {
            lastHiddenOrigin = origin;
            return true;
        }
        return false;
    }

    static boolean concealed(BlockPos origin) {
        return origin.equals(lastHiddenOrigin);
    }
    static void invalidate() {
        lastHiddenOrigin = null;
    }
}
