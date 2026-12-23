package buildcraft.petroleum;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

final class BagSelection {
    private static final Map<ItemStack, Integer> CLIENT_SELECTION = new WeakHashMap<>();
    private static final Map<ServerPlayer, Selection> SERVER_SELECTION = new WeakHashMap<>();

    private record Selection(WeakReference<AbstractContainerMenu> menu, int slot, WeakReference<ItemStack> stack,
                             int index, ItemStack entry) {}

    static int get(ItemStack stack) {
        return CLIENT_SELECTION.getOrDefault(stack, -1);
    }

    static void set(ItemStack stack, int selected) {
        if (selected < 0) CLIENT_SELECTION.remove(stack);
        else CLIENT_SELECTION.put(stack, selected);
    }

    static int get(Player player, ItemStack stack, List<ItemStack> items) {
        if (!(player instanceof ServerPlayer server)) return get(stack);
        var selection = SERVER_SELECTION.get(server);
        if (selection == null || selection.menu.get() != server.containerMenu || selection.stack.get() != stack
                || selection.slot < 0 || selection.slot >= server.containerMenu.slots.size()
                || server.containerMenu.getSlot(selection.slot).getItem() != stack
                || selection.index < 0 || selection.index >= BagTooltip.shownItems(items.size())) return -1;
        var entry = items.get(selection.index);
        return entry.getCount() == selection.entry.getCount() && BundleStorage.sameItem(entry, selection.entry)
                ? selection.index : -1;
    }

    static void clear(Player player, ItemStack stack) {
        if (player instanceof ServerPlayer server) {
            var selection = SERVER_SELECTION.get(server);
            if (selection != null && selection.stack.get() == stack) SERVER_SELECTION.remove(server);
        } else {
            set(stack, -1);
        }
    }

    static void receive(ServerPlayer player, BagSelectionRequest request) {
        var menu = player.containerMenu;
        if (menu.containerId != request.menuId() || request.slot() < 0 || request.slot() >= menu.slots.size()) return;
        var slot = menu.getSlot(request.slot());
        var stack = slot.getItem();
        if (request.index() == -1) {
            var selection = SERVER_SELECTION.get(player);
            if (selection != null && selection.menu.get() == menu && selection.slot == request.slot()) SERVER_SELECTION.remove(player);
            return;
        }
        if (request.index() < 0 || !(stack.getItem() instanceof PetroleumBundle) || !slot.isActive()
                || !slot.allowModification(player) || !menu.getCarried().isEmpty()) return;
        var contents = BundleStorage.read(stack);
        if (request.index() < BagTooltip.shownItems(contents.size())) {
            SERVER_SELECTION.put(player, new Selection(new WeakReference<>(menu), request.slot(),
                    new WeakReference<>(stack), request.index(), contents.get(request.index())));
        }
    }
}
