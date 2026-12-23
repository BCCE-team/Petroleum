package buildcraft.petroleum.mixin;

import buildcraft.petroleum.DistillerPreviewOcclusion;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Conceal iron only from the client chunk mesh, never from the game world. */
@Mixin(RenderSectionRegion.class)
public abstract class DistillerGhostRegionMixin {
    @Inject(method="getBlockState", at=@At("RETURN"), cancellable=true)
    private void petroleum$previewIron(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        if (cir.getReturnValue().is(Blocks.IRON_BLOCK) && DistillerPreviewOcclusion.hideIron(pos)) {
            cir.setReturnValue(Blocks.AIR.defaultBlockState());
        }
    }
}
