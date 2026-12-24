package buildcraft.petroleum.mixin;

import buildcraft.petroleum.BitumenFog;
import buildcraft.petroleum.FabricBitumenFog;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(FogRenderer.class)
public abstract class BitumenFogMixin {
    @ModifyArgs(method = "setupFog", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"))
    private void petroleum$fog(Args args, Camera camera, int distance, DeltaTracker tracker,
            float darkenWorldAmount, ClientLevel level) {
        if (camera == null || level == null) return;
        int color = FabricBitumenFog.colorAt(level, camera.position());
        if (color < 0) return;
        Vector4f fogColor = args.get(2);
        fogColor.set(BitumenFog.channel(color, 16), BitumenFog.channel(color, 8), BitumenFog.channel(color, 0), 1.0F);
        args.set(3, 0.0F);             // environmentalStart
        args.set(4, FabricBitumenFog.distanceAt(level, camera.position()));   // environmentalEnd
        args.set(7, FabricBitumenFog.distanceAt(level, camera.position()));   // skyEnd
        args.set(8, FabricBitumenFog.distanceAt(level, camera.position()));   // cloudEnd
    }
}
