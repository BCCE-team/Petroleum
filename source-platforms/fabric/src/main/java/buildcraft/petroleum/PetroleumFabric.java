package buildcraft.petroleum;

import java.util.stream.Stream;

import net.fabricmc.api.ModInitializer;

public final class PetroleumFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        FabricBagContents.register();
        FabricBagNetwork.register();
        FabricBitumen.register();
        FabricFraction.register();
        FabricPurifierItems.register();
        FabricDistiller.register();
        DistillerHoldNetwork.register();
        FabricPetroleumTab.register(Stream.of(FabricAsphalt.register(), FabricPlastic.register(), FabricBundles.register())
                .flatMap(java.util.Collection::stream).toList());
        Petroleum.initialize();
    }
}
