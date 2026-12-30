package buildcraft.petroleum.mixin;

import buildcraft.petroleum.PlasticFaceCulling;
import buildcraft.petroleum.PlasticRenderSettings;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public abstract class PlasticFaceCullingMixin {
    // Official and Fabric intermediary names; no generated refmap is needed.
    @Inject(method = {"shouldRenderFace", "method_9607"}, at = @At("HEAD"),
            cancellable = true, remap = false, require = 1)
    private static void petroleum$keepTransparentPlasticFace(BlockState state, BlockState neighbor, Direction direction,
            CallbackInfoReturnable<Boolean> callback) {
        // Modern vanilla rejects a full occluder BEFORE asking skipRendering.
        // Leave transparent/transparent pairs on the ordinary culling path:
        // PlasticBlocks.hasCoveredFace hides their genuinely shared boundaries.
        if (neighbor.canOcclude() && PlasticFaceCulling.isTransparentPlastic(state) && PlasticRenderSettings.doubleSided()) {
            callback.setReturnValue(true);
        }
    }
}
