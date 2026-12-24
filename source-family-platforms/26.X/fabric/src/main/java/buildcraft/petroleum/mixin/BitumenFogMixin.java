package buildcraft.petroleum.mixin;

import buildcraft.petroleum.BitumenFog;
import buildcraft.petroleum.FabricBitumenFog;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public abstract class BitumenFogMixin {
    @Group(name = "petroleumFog", min = 1, max = 1)
    @Inject(method = "setupFog(Lnet/minecraft/client/Camera;ILnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;)Lnet/minecraft/client/renderer/fog/FogData;",
        at = @At("RETURN"), require = 0)
    private void petroleum$fogEarly26(Camera camera, int distance, DeltaTracker tracker, float darkenWorldAmount,
            ClientLevel level, CallbackInfoReturnable<FogData> result) {
        petroleum$applyFog(camera, level, result.getReturnValue());
    }

    // 26.4 added a parameter to the same render stage.
    @Group(name = "petroleumFog", min = 1, max = 1)
    @Inject(method = "setupFog(Lnet/minecraft/client/Camera;ILnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;Z)Lnet/minecraft/client/renderer/fog/FogData;",
        at = @At("RETURN"), require = 0)
    private void petroleum$fog26_4(Camera camera, int distance, DeltaTracker tracker, float darkenWorldAmount,
            ClientLevel level, boolean bossFog, CallbackInfoReturnable<FogData> result) {
        petroleum$applyFog(camera, level, result.getReturnValue());
    }

    @Unique
    private static void petroleum$applyFog(Camera camera, ClientLevel level, FogData fog) {
        if (camera == null || level == null) return;
        int color = FabricBitumenFog.colorAt(level, camera.position());
        if (color < 0 || fog == null) return;
        fog.color.set(BitumenFog.channel(color, 16), BitumenFog.channel(color, 8), BitumenFog.channel(color, 0), 1.0F);
        fog.environmentalStart = 0.0F;
        fog.environmentalEnd = FabricBitumenFog.distanceAt(level, camera.position());
        fog.skyEnd = FabricBitumenFog.distanceAt(level, camera.position());
        fog.cloudEnd = FabricBitumenFog.distanceAt(level, camera.position());
    }
}
