package buildcraft.petroleum;

import java.util.stream.Stream;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Petroleum.ID)
public final class PetroleumNeoForge {
    public PetroleumNeoForge(IEventBus modBus) {
        NeoBitumen.register(modBus);
        NeoPetroleumTab.register(modBus, Stream.concat(NeoAsphalt.register(modBus).stream(),
                NeoPlastic.register(modBus).stream()).toList());
        Petroleum.initialize();
    }
}
