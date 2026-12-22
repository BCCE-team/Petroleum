package buildcraft.petroleum;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Petroleum.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class ForgePlasticSurfaceEvents {
    private ForgePlasticSurfaceEvents() {}

    @SubscribeEvent
    public static void bake(ModelEvent.ModifyBakingResult event) {
        ForgePlasticSurface.bake(event.getModels());
    }
}
