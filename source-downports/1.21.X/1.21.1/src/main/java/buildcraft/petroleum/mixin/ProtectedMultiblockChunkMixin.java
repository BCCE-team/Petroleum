package buildcraft.petroleum.mixin;

import buildcraft.petroleum.MultiblockIntegrity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Guard the actual chunk write, before a protected part or its block entity can be removed. */
@Mixin(LevelChunk.class)
public abstract class ProtectedMultiblockChunkMixin {
    // Official, Fabric intermediary and legacy Forge SRG names; no generated refmap is needed.
    @Inject(method = {"setBlockState", "method_12010", "m_6978_"}, at = @At("HEAD"),
            cancellable = true, remap = false, require = 1)
    private void petroleum$protectMultiblock(BlockPos pos, BlockState next, boolean flags,
                                             CallbackInfoReturnable<BlockState> cir) {
        LevelChunk chunk = (LevelChunk) (Object) this;
        if (!MultiblockIntegrity.permits(chunk.getLevel(), pos, chunk.getBlockState(pos), next)) {
            // null is the native "no change" result. Keep the existing block entity and contents.
            cir.setReturnValue(null);
        }
    }
}
