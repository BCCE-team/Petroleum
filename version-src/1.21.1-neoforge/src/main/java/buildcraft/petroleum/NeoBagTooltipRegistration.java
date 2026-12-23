package buildcraft.petroleum;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;

@EventBusSubscriber(modid = Petroleum.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class NeoBagTooltipRegistration {
    @SubscribeEvent
    public static void register(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(BagTooltip.class, BagClientTooltip::new);
    }
}
