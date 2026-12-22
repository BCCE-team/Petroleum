package buildcraft.petroleum;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Petroleum.ID)
public final class PetroleumNeoForge {
    public PetroleumNeoForge(IEventBus modBus) {
        NeoBitumen.register(modBus);
        NeoPetroleumTab.register(modBus, NeoAsphalt.register(modBus));
        Petroleum.initialize();
    }
}
