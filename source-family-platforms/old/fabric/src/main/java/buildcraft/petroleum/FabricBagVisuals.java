package buildcraft.petroleum;

import buildcraft.petroleum.mixin.BagScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

final class FabricBagVisuals {
    static void register() {
        LegacyBagOverlay.registerProperty();
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?>) || !(screen instanceof BagScreenAccessor access)) return;
            ScreenEvents.beforeRender(screen).register((current, graphics, mouseX, mouseY, delta) ->
                    LegacyBagOverlay.ensureProperty(access.petroleum$slotAt(mouseX, mouseY)));
            ScreenEvents.afterRender(screen).register((current, graphics, mouseX, mouseY, delta) ->
                    LegacyBagOverlay.draw(graphics, access.petroleum$slotAt(mouseX, mouseY), access.petroleum$left(), access.petroleum$top()));
        });
    }
}
