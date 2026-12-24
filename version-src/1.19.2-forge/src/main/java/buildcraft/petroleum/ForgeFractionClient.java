package buildcraft.petroleum;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import com.mojang.math.Vector3f;

final class ForgeFractionClient {
    private ForgeFractionClient() {}

    static IClientFluidTypeExtensions extensions(PetroleumFraction fraction) {
        int color = fraction.fogColor;
        return new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return new ResourceLocation(Petroleum.ID, fraction.stillSprite()); }
            @Override public ResourceLocation getFlowingTexture() { return new ResourceLocation(Petroleum.ID, fraction.flowSprite()); }

            @Override
            public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level,
                    int renderDistance, float darkenWorldAmount, Vector3f fluidFogColor) {
                return new Vector3f(BitumenFog.channel(color, 16), BitumenFog.channel(color, 8),
                    BitumenFog.channel(color, 0));
            }

            @Override
            public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance,
                    float partialTick, float nearDistance, float farDistance, FogShape shape) {
                RenderSystem.setShaderFogStart(0.0F);
                RenderSystem.setShaderFogEnd(fraction.fogEnd);
            }
        };
    }
}
