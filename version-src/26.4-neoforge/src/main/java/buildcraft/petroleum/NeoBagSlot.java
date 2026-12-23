package buildcraft.petroleum;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

final class NeoBagSlot {
    static Slot hovered(AbstractContainerScreen<?> screen) {
        return screen.getRawHoveredSlot();
    }

    static Slot hovered(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        return hovered(screen);
    }
}
