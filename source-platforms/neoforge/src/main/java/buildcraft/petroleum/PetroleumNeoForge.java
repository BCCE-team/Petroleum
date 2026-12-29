package buildcraft.petroleum;

import java.util.stream.Stream;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Petroleum.ID)
public final class PetroleumNeoForge {
    public PetroleumNeoForge(IEventBus modBus) {
        modBus.addListener(NeoBagNetwork::register);
        NeoBundles.registerContents(modBus);
        NeoBitumen.register(modBus);
        NeoFraction.register(modBus);
        NeoPurifierItems.register(modBus);
        NeoDistiller.register(modBus);
        modBus.addListener(DistillerHoldNetwork::register);
        DistillerHoldNetwork.registerTicks();
        NeoPetroleumTab.register(modBus,
                Stream.of(NeoAsphalt.register(modBus), NeoPlastic.register(modBus), NeoBundles.register(modBus))
                        .flatMap(java.util.Collection::stream).toList());
        Petroleum.initialize();
    }
}
