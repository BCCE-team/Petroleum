package buildcraft.petroleum;

import net.fabricmc.api.ClientModInitializer;

public final class DistillerPreviewEntrypoint implements ClientModInitializer {
    @Override public void onInitializeClient() { buildcraft.lib.platform.client.PlatformClientRegistration.screens().register(DistillerMenu.type(),DistillerScreen::new);  FabricDistillerPreview.register(); }
}
