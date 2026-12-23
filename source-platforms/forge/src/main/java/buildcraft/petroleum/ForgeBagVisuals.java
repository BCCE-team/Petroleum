package buildcraft.petroleum;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.client.event.ScreenEvent;

final class ForgeBagVisuals {
    static void render(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen)
            LegacyBagOverlay.draw(event.getGuiGraphics(), ForgeBagClient.slotAt(screen, event.getMouseX(), event.getMouseY()), screen.getGuiLeft(), screen.getGuiTop());
    }
}
