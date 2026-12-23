package buildcraft.petroleum;

import buildcraft.petroleum.mixin.BagScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

final class FabricBagHoverRegistration {
    static void register(Screen screen, AbstractContainerScreen<?> container, BagScreenAccessor access) {
        ScreenEvents.beforeExtract(screen).register((current, graphics, mouseX, mouseY, delta) ->
                BagScroll.hover(container, access.petroleum$slotAt(mouseX, mouseY), FabricBagClientNetwork::send));
    }
}
