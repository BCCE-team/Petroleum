package buildcraft.petroleum;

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
public final class NeoBitumenClient {
    static final ResourceLocation STILL = ResourceLocation.fromNamespaceAndPath(Petroleum.ID, Bitumen.STILL_SPRITE);
    static final ResourceLocation FLOW = ResourceLocation.fromNamespaceAndPath(Petroleum.ID, Bitumen.FLOW_SPRITE);

    private NeoBitumenClient() {}

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        register(event, NeoBitumen.NORMAL, Bitumen.TEMPERATURE);
        register(event, NeoBitumen.HOT, Bitumen.HOT_TEMPERATURE);
        register(event, NeoBitumen.BOILING, Bitumen.BOILING_TEMPERATURE);
    }

    private static void register(RegisterClientExtensionsEvent event, NeoBitumen.Phase phase, int temperature) {
        event.registerFluidType(extensions(temperature), phase.type.get());
    }

    private static IClientFluidTypeExtensions extensions(int temperature) {
        int color = BitumenFog.color(temperature);
        return new IClientFluidTypeExtensions() {

            @Override public ResourceLocation getStillTexture() { return STILL; }
            @Override public ResourceLocation getFlowingTexture() { return FLOW; }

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
                RenderSystem.setShaderFogEnd(BitumenFog.END);
            }
        };
    }
}
