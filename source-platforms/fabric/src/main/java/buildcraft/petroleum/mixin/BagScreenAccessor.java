package buildcraft.petroleum.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface BagScreenAccessor {
    @Accessor("hoveredSlot")
    Slot petroleum$hoveredSlot();

    @Invoker("getHoveredSlot")
    Slot petroleum$slotAt(double mouseX, double mouseY);
}
