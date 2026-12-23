package buildcraft.petroleum;

import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;

final class FabricBagTooltipRegistration {
    static void register() {
        TooltipComponentCallback.EVENT.register(component -> component instanceof BagTooltip bag ? new BagClientTooltip(bag) : null);
    }
}
