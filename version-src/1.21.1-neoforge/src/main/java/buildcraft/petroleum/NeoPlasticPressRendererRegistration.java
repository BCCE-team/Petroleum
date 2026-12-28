package buildcraft.petroleum;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=Petroleum.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class NeoPlasticPressRendererRegistration {
    private NeoPlasticPressRendererRegistration(){}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerBlockEntityRenderer(AtmosphericDistillerPortEntity.registeredType(),PlasticPressRenderer::new);
    }
}
