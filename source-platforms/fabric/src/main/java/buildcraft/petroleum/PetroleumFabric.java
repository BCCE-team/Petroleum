package buildcraft.petroleum;

import net.fabricmc.api.ModInitializer;

public final class PetroleumFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        FabricBitumen.register();
        FabricPetroleumTab.register(FabricAsphalt.register());
        Petroleum.initialize();
    }
}
