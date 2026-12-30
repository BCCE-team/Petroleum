package buildcraft.petroleum;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Petroleum.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ForgeDistillerPreviewBootstrap {
    private ForgeDistillerPreviewBootstrap() {}
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) { event.enqueueWork(()->{ForgeDistillerPreview.register();buildcraft.lib.platform.client.PlatformClientRegistration.directScreens().register(DistillerMenu.type(),DistillerScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.directScreens().register(CrackingUnitMenu.type(),CrackingUnitScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.directScreens().register(PolymerizationUnitMenu.type(),PolymerizationUnitScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.directScreens().register(FuelPurifierMenu.type(),FuelPurifierScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.directScreens().register(VacuumDistillerMenu.type(),VacuumDistillerScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.directScreens().register(PlasticPressMenu.type(),PlasticPressScreen::new);}); }
}
