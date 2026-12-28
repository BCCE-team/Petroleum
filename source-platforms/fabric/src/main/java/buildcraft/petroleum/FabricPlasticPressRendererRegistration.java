package buildcraft.petroleum;

import buildcraft.lib.platform.client.PlatformClientRegistration;
import net.fabricmc.api.ClientModInitializer;

/** BCCE's client adapter registers the provider in the correct client registry on each ABI. */
public final class FabricPlasticPressRendererRegistration implements ClientModInitializer {
    @Override public void onInitializeClient(){
        PlatformClientRegistration.renderers().registerBlockEntityRenderer(AtmosphericDistillerPortEntity.registeredType(),PlasticPressRenderer::new);
    }
}
