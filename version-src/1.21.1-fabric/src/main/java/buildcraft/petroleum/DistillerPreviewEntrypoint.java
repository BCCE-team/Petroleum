package buildcraft.petroleum;

import net.fabricmc.api.ClientModInitializer;

public final class DistillerPreviewEntrypoint implements ClientModInitializer {
    @Override public void onInitializeClient() { buildcraft.lib.platform.client.PlatformClientRegistration.screens().register(DistillerMenu.type(),DistillerScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.screens().register(CrackingUnitMenu.type(),CrackingUnitScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.screens().register(PolymerizationUnitMenu.type(),PolymerizationUnitScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.screens().register(FuelPurifierMenu.type(),FuelPurifierScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.screens().register(VacuumDistillerMenu.type(),VacuumDistillerScreen::new);buildcraft.lib.platform.client.PlatformClientRegistration.screens().register(PlasticPressMenu.type(),PlasticPressScreen::new);  FabricDistillerPreview.register(); }
}
