package buildcraft.petroleum;

import buildcraft.petroleum.mixin.BagScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

final class FabricBagClient {
    static void register() {
        FabricBagTooltipRegistration.register();
        FabricBagVisuals.register();
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container) || !(screen instanceof BagScreenAccessor access)) return;
            ScreenMouseEvents.allowMouseScroll(screen).register((current, mouseX, mouseY, horizontal, vertical) ->
                    !BagScroll.scroll(container, access.petroleum$slotAt(mouseX, mouseY), horizontal, vertical, FabricBagClientNetwork::send));
            FabricBagHoverRegistration.register(screen, container, access);
            ScreenEvents.remove(screen).register(current -> BagScroll.leave(container, FabricBagClientNetwork::send));
        });
    }
}
