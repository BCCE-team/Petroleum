package buildcraft.petroleum;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = Petroleum.ID, value = Dist.CLIENT)
public final class NeoBagVisuals {
    @SubscribeEvent
    public static void beforeRender(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen) {
            var slot = NeoBagSlot.hovered(screen, event.getMouseX(), event.getMouseY());
            LegacyBagOverlay.ensureProperty(slot);
            BagScroll.hover(screen, slot, NeoBagClientNetwork::send);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void render(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen)
            LegacyBagOverlay.draw(event.getGuiGraphics(), NeoBagSlot.hovered(screen, event.getMouseX(), event.getMouseY()), screen.getGuiLeft(), screen.getGuiTop());
    }

    @EventBusSubscriber(modid = Petroleum.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(LegacyBagOverlay::registerProperty);
        }
    }
}
