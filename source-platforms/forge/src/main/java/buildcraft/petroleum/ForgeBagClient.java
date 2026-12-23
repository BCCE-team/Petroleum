package buildcraft.petroleum;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Petroleum.ID, value = Dist.CLIENT)
public final class ForgeBagClient {
    private ForgeBagClient() {}

    @SubscribeEvent
    public static void scroll(ScreenEvent.MouseScrolled.Pre event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen) {
            Slot slot = slotAt(screen, event.getMouseX(), event.getMouseY());
            if (BagScroll.scroll(screen, slot, event.getScrollDelta(), ForgeBagClient::send)) {
                LegacyBagOverlay.ensureProperty(slot);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen) {
            Slot slot = slotAt(screen, event.getMouseX(), event.getMouseY());
            LegacyBagOverlay.ensureProperty(slot);
            BagScroll.hover(screen, slot, ForgeBagClient::send);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderSelected(ScreenEvent.Render.Post event) {
        ForgeBagVisuals.render(event);
    }

    @SubscribeEvent
    public static void close(ScreenEvent.Closing event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen) {
            BagScroll.leave(screen, ForgeBagClient::send);
        }
    }

    // Forge 1.19/1.20 caches getSlotUnderMouse() during its render. A scroll can
    // arrive before that render, with the mouse already over a different slot.
    static Slot slotAt(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        double x = mouseX - screen.getGuiLeft();
        double y = mouseY - screen.getGuiTop();
        for (Slot slot : screen.getMenu().slots) {
            if (slot.isActive() && x >= slot.x - 1 && x < slot.x + 17
                    && y >= slot.y - 1 && y < slot.y + 17) return slot;
        }
        return null;
    }

    private static void send(BagSelectionRequest request) {
        if (Minecraft.getInstance().getConnection() != null) ForgeBagNetwork.send(request);
    }

    @Mod.EventBusSubscriber(modid = Petroleum.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(LegacyBagOverlay::registerProperty);
        }

        @SubscribeEvent
        public static void tooltip(RegisterClientTooltipComponentFactoriesEvent event) {
            event.register(BagTooltip.class, BagClientTooltip::new);
        }
    }
}
