package buildcraft.petroleum;

import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;

final class FabricBagTooltipRegistration {
    static void register() {
        ClientTooltipComponentCallback.EVENT.register(component -> component instanceof BagTooltip bag ? new BagClientTooltip(bag) : null);
    }
}
