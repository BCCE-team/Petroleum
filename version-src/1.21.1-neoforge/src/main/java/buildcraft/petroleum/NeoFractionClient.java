package buildcraft.petroleum;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.FogRenderer;
import org.joml.Vector3f;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = Petroleum.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NeoFractionClient {

    private NeoFractionClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (NeoFraction.Phase phase : NeoFraction.FRACTIONS.values()) {
                ItemBlockRenderTypes.setRenderLayer(phase.source.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(phase.flowing.get(), RenderType.translucent());
            }
        });
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        for (NeoFraction.Phase phase : NeoFraction.FRACTIONS.values()) {
            if (!phase.fraction.isGas()) register(event, phase, phase.fraction);
        }
    }

    private static void register(RegisterClientExtensionsEvent event, NeoFraction.Phase phase, PetroleumFraction fraction) {
        event.registerFluidType(extensions(fraction), phase.type.get());
    }

    private static IClientFluidTypeExtensions extensions(PetroleumFraction fraction) {
        int color = fraction.fogColor;
        return new IClientFluidTypeExtensions() {

            @Override public ResourceLocation getStillTexture() { return ResourceLocation.fromNamespaceAndPath(Petroleum.ID, fraction.stillSprite()); }
            @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.fromNamespaceAndPath(Petroleum.ID, fraction.flowSprite()); }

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
