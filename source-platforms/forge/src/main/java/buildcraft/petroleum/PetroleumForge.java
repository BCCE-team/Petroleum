package buildcraft.petroleum;

import net.minecraftforge.fml.common.Mod;

@Mod(Petroleum.ID)
public final class PetroleumForge {
    public PetroleumForge() {
        Petroleum.initialize();
    }
}
