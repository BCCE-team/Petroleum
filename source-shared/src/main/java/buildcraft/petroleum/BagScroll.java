package buildcraft.petroleum;

import java.lang.ref.WeakReference;
import java.util.function.Consumer;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class BagScroll {
    private static AbstractContainerScreen<?> lastScreen;
    private static WeakReference<AbstractContainerScreen<?>> wheelScreen = new WeakReference<>(null);
    private static BagWheel wheel = new BagWheel();
    private static Slot lastSlot;
    private static ItemStack lastStack = ItemStack.EMPTY;

    // Creative clicks are handled locally and the resulting inventory is sent by
    // vanilla. Its picker slots do not correspond to the server's inventory menu.
    private static void sendSelection(AbstractContainerScreen<?> screen, Slot slot, int index,
                                      Consumer<BagSelectionRequest> send) {
        if (screen instanceof CreativeModeInventoryScreen) return;
        var menu = screen.getMenu();
        if (slot.index >= 0 && slot.index < menu.slots.size() && menu.getSlot(slot.index) == slot) {
            send.accept(new BagSelectionRequest(menu.containerId, slot.index, index));
        }
    }

    static void leave(AbstractContainerScreen<?> screen, Consumer<BagSelectionRequest> send) {
        if (lastScreen != screen) return;
        if (lastSlot != null && BagSelection.get(lastStack) >= 0) {
            BagSelection.set(lastStack, -1);
            sendSelection(lastScreen, lastSlot, -1, send);
        }
        lastScreen = null;
        lastSlot = null;
        lastStack = ItemStack.EMPTY;
    }

    static void hover(AbstractContainerScreen<?> screen, Slot slot, Consumer<BagSelectionRequest> send) {
        ItemStack stack = slot == null ? ItemStack.EMPTY : slot.getItem();
        boolean bag = slot != null && slot.isActive() && !stack.isEmpty()
                && stack.getItem() instanceof PetroleumBundle && screen.getMenu().getCarried().isEmpty();
        if (bag && lastScreen == screen && lastSlot == slot) {
            if (lastStack == stack) return;
            // Inventory synchronisation may replace the ItemStack object without
            // changing its contents. Keep the selection for an identical bag.
            int selected = BagSelection.get(lastStack);
            if (selected >= 0 && BundleStorage.sameItem(lastStack, stack)
                    && selected < BagTooltip.shownItems(BundleStorage.read(stack).size())) {
                BagSelection.set(lastStack, -1);
                lastStack = stack;
                BagSelection.set(stack, selected);
                sendSelection(screen, slot, selected, send);
                return;
            }
        }
        leave(lastScreen, send);
        if (bag) {
            lastScreen = screen;
            lastSlot = slot;
            lastStack = stack;
        }
    }

    static boolean scroll(AbstractContainerScreen<?> screen, Slot slot, double vertical,
                          Consumer<BagSelectionRequest> send) {
        return scroll(screen, slot, 0, vertical, send);
    }

    static boolean scroll(AbstractContainerScreen<?> screen, Slot slot, double horizontal, double vertical,
                          Consumer<BagSelectionRequest> send) {
        hover(screen, slot, send);
        if (lastSlot == null || !screen.getMenu().getCarried().isEmpty()
                || !Double.isFinite(horizontal) || !Double.isFinite(vertical)) return false;
        int count = BagTooltip.shownItems(BundleStorage.read(lastStack).size());
        if (count == 0) return false;
        if (wheelScreen.get() != screen) {
            wheel = new BagWheel();
            wheelScreen = new WeakReference<>(screen);
        }
        int direction = wheel.direction(horizontal, vertical);
        if (direction != 0) {
            int previous = BagSelection.get(lastStack);
            if (previous >= count) previous = -1;
            int next = BagWheel.nextIndex(previous, count, direction);
            if (next != previous) {
                BagSelection.set(lastStack, next);
                sendSelection(screen, slot, next, send);
            }
        }
        return true;
    }
}
