package buildcraft.petroleum;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = Petroleum.ID, value = Dist.CLIENT)
public final class NeoDistillerPreviewBootstrap {
    private NeoDistillerPreviewBootstrap() {}
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) { event.enqueueWork(DistillerGhostRenderer::register); }
    @SubscribeEvent public static void registerScreens(net.neoforged.neoforge.registries.RegisterEvent event){
        if(!event.getRegistryKey().equals(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN))return;
        buildcraft.lib.platform.client.PlatformClientRegistration.screens(event).register(DistillerMenu.type(),DistillerScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.screens(event).register(CrackingUnitMenu.type(),CrackingUnitScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.screens(event).register(PolymerizationUnitMenu.type(),PolymerizationUnitScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.screens(event).register(FuelPurifierMenu.type(),FuelPurifierScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.screens(event).register(VacuumDistillerMenu.type(),VacuumDistillerScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.screens(event).register(PlasticPressMenu.type(),PlasticPressScreen::new);
    }
}
