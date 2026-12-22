package buildcraft.petroleum;

import java.util.stream.Stream;

import net.fabricmc.api.ModInitializer;

public final class PetroleumFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        FabricBitumen.register();
        FabricPetroleumTab.register(Stream.concat(FabricAsphalt.register().stream(),
                FabricPlastic.register().stream()).toList());
        Petroleum.initialize();
    }
}
