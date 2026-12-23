package buildcraft.petroleum;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

final class NeoBagSlot {
    static Slot hovered(AbstractContainerScreen<?> screen) {
        return screen.getHoveredSlot();
    }

    static Slot hovered(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        double x = mouseX - screen.getLeftPos();
        double y = mouseY - screen.getTopPos();
        for (Slot slot : screen.getMenu().slots) {
            if (slot.isActive() && x >= slot.x - 1 && x < slot.x + 17
                    && y >= slot.y - 1 && y < slot.y + 17) return slot;
        }
        return null;
    }
}
