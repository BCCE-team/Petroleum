package buildcraft.petroleum;

import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;

final class NeoMultiblockProtection {
    private NeoMultiblockProtection() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (BreakBlockEvent event) -> {
            if (MultiblockIntegrity.isProtected(event.getState())) {
                event.setCanceled(true);
                event.setNotifyClient(true);
            }
        });
    }
}
