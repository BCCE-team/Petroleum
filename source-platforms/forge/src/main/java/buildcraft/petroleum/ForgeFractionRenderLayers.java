package buildcraft.petroleum;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Petroleum.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ForgeFractionRenderLayers {
    private ForgeFractionRenderLayers() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (ForgeFraction.Phase phase : ForgeFraction.FRACTIONS.values()) {
                ItemBlockRenderTypes.setRenderLayer(phase.source.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(phase.flowing.get(), RenderType.translucent());
            }
        });
    }
}
