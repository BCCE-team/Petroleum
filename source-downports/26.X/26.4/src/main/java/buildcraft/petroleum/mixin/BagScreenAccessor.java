package buildcraft.petroleum.mixin;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface BagScreenAccessor {
    @Invoker("getHoveredSlot")
    SlotWidget petroleum$hoveredWidget();

    default Slot petroleum$hoveredSlot() {
        SlotWidget widget = petroleum$hoveredWidget();
        return widget == null ? null : widget.slot();
    }

    // This native widget getter already reads the current scaled pointer.
    default Slot petroleum$slotAt(double mouseX, double mouseY) {
        return petroleum$hoveredSlot();
    }
}
