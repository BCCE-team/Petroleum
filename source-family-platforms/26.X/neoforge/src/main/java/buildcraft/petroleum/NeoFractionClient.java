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
public final class NeoFractionClient {

    private NeoFractionClient() {}

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        for (NeoFraction.Phase phase : NeoFraction.FRACTIONS.values()) register(event, phase, phase.fraction);
    }

    private static void register(RegisterClientExtensionsEvent event, NeoFraction.Phase phase, PetroleumFraction fraction) {
        event.registerFluidType(extensions(fraction), phase.type.get());
    }

    private static IClientFluidTypeExtensions extensions(PetroleumFraction fraction) {
        int color = fraction.fogColor;
        return new IClientFluidTypeExtensions() {


            @Override
            public void modifyFogColor(Camera camera, float partialTick, ClientLevel level,
                    int renderDistance, float darkenWorldAmount, Vector4f fluidFogColor) {
                fluidFogColor.set(BitumenFog.channel(color, 16), BitumenFog.channel(color, 8),
                    BitumenFog.channel(color, 0), fluidFogColor.w);
            }

            @Override
            public void modifyFogRender(Camera camera, FogEnvironment environment, float renderDistance,
                    float partialTick, FogData fogData) {
                fogData.environmentalStart = 0.0F;
                fogData.environmentalEnd = fraction.fogEnd;
                fogData.renderDistanceStart = 0.0F;
                fogData.renderDistanceEnd = fraction.fogEnd;
            }
        };
    }
}
