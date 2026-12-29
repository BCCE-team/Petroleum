package buildcraft.petroleum;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Petroleum.ID)
public final class PetroleumForge {
    public PetroleumForge() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ForgeBitumen.register(bus);
        ForgeFraction.register(bus);
        ForgePurifierItems.register(bus);
        ForgeDistiller.register(bus);
        DistillerHoldNetwork.register();
        ForgeAsphalt.register(bus);
        ForgePlastic.register(bus);
        ForgeBundles.register(bus);
        ForgeBagNetwork.register();
        ForgePetroleumTab.register(bus);
        Petroleum.initialize();
    }
}
