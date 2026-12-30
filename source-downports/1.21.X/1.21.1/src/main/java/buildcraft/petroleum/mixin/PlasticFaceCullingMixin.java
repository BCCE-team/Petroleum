package buildcraft.petroleum.mixin;

import buildcraft.petroleum.PlasticFaceCulling;
import buildcraft.petroleum.PlasticRenderSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public abstract class PlasticFaceCullingMixin {
    // Official, Fabric intermediary and legacy Forge SRG names.
    @Inject(method = {"shouldRenderFace", "method_9607", "m_152444_"}, at = @At("HEAD"),
            cancellable = true, remap = false, require = 1)
    private static void petroleum$keepTransparentPlasticFace(BlockState state, BlockGetter level, BlockPos pos,
            Direction direction, BlockPos neighborPos, CallbackInfoReturnable<Boolean> callback) {
        // Old vanilla subtracts the adjacent opaque shape from the current face.
        // Only override the outward decision for this plastic facing an opaque
        // neighbor; transparent neighbors still use skipRendering and real shapes.
        if (PlasticFaceCulling.isTransparentPlastic(state) && level.getBlockState(neighborPos).canOcclude() && PlasticRenderSettings.doubleSided()) {
            callback.setReturnValue(true);
        }
    }
}
