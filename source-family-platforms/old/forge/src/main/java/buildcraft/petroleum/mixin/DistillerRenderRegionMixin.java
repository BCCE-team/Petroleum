package buildcraft.petroleum.mixin;

import buildcraft.petroleum.DistillerPreviewOcclusion;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Affects only chunk mesh generation, never client or server world state. */
@Mixin(RenderChunkRegion.class)
abstract class DistillerRenderRegionMixin {
    @Inject(method = {"getBlockState", "m_8055_"}, remap = false, at = @At("RETURN"), cancellable = true, require = 0)
    private void petroleum$hidePreviewIron(BlockPos pos, CallbackInfoReturnable<BlockState> result) {
        if (result.getReturnValue().is(Blocks.IRON_BLOCK) && DistillerPreviewOcclusion.hideIron(pos)) {
            result.setReturnValue(Blocks.AIR.defaultBlockState());
        }
    }
}
