package buildcraft.petroleum.mixin;

import buildcraft.petroleum.BitumenFog;
import buildcraft.petroleum.FabricBitumenFog;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class BitumenFogMixin {
    @Shadow private static float fogRed;
    @Shadow private static float fogGreen;
    @Shadow private static float fogBlue;

    @Inject(method = "setupColor", at = @At(value = "INVOKE", target =
        "Lcom/mojang/blaze3d/systems/RenderSystem;clearColor(FFFF)V", remap = false))
    private static void petroleum$color(Camera camera, float partialTick, ClientLevel level, int renderDistance,
            float darkenWorldAmount, CallbackInfo callback) {
        int color = FabricBitumenFog.colorAt(level, camera.getPosition());
        if (color < 0) return;
        fogRed = BitumenFog.channel(color, 16);
        fogGreen = BitumenFog.channel(color, 8);
        fogBlue = BitumenFog.channel(color, 0);
    }

    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void petroleum$distance(Camera camera, FogRenderer.FogMode mode, float distance, boolean thick,
            float partialTick, CallbackInfo callback) {
        var level = Minecraft.getInstance().level;
        if (level == null || FabricBitumenFog.colorAt(level, camera.getPosition()) < 0) return;
        RenderSystem.setShaderFogStart(0.0F);
        RenderSystem.setShaderFogEnd(FabricBitumenFog.distanceAt(level, camera.getPosition()));
    }
}
