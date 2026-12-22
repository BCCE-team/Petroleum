package buildcraft.petroleum;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import org.joml.Vector4f;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = Petroleum.ID, value = Dist.CLIENT)
public final class NeoBitumenClient {
    static final Identifier STILL = Identifier.fromNamespaceAndPath(Petroleum.ID, Bitumen.STILL_SPRITE);
    static final Identifier FLOW = Identifier.fromNamespaceAndPath(Petroleum.ID, Bitumen.FLOW_SPRITE);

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

            @Override public Identifier getStillTexture() { return STILL; }
            @Override public Identifier getFlowingTexture() { return FLOW; }

            @Override
            public Vector4f modifyFogColor(Camera camera, float partialTick, ClientLevel level,
                    int renderDistance, float darkenWorldAmount, Vector4f fluidFogColor) {
                return new Vector4f(BitumenFog.channel(color, 16), BitumenFog.channel(color, 8),
                    BitumenFog.channel(color, 0), fluidFogColor.w);
            }

            @Override
            public void modifyFogRender(Camera camera, FogEnvironment environment, float renderDistance,
                    float partialTick, FogData fogData) {
                fogData.environmentalStart = 0.0F;
                fogData.environmentalEnd = BitumenFog.END;
                fogData.renderDistanceStart = 0.0F;
                fogData.renderDistanceEnd = BitumenFog.END;
            }
        };
    }
}
