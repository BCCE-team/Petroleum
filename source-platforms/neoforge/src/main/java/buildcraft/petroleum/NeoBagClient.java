package buildcraft.petroleum;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = Petroleum.ID, value = Dist.CLIENT)
public final class NeoBagClient {
    private NeoBagClient() {}

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen) {
            BagScroll.hover(screen, NeoBagSlot.hovered(screen), NeoBagClientNetwork::send);
        }
    }

    @SubscribeEvent
    public static void close(ScreenEvent.Closing event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen) {
            BagScroll.leave(screen, NeoBagClientNetwork::send);
        }
    }

    @SubscribeEvent
    public static void scroll(ScreenEvent.MouseScrolled.Pre event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen
                && BagScroll.scroll(screen, NeoBagSlot.hovered(screen, event.getMouseX(), event.getMouseY()), event.getScrollDeltaX(), event.getScrollDeltaY(), NeoBagClientNetwork::send)) {
            event.setCanceled(true);
        }
    }
}
