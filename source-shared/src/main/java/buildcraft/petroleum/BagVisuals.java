package buildcraft.petroleum;

import net.minecraft.world.item.ItemStack;

/** Client-only view of the selected bag entry, independent of vanilla bundle storage. */
public final class BagVisuals {
    private BagVisuals() {}

    public static boolean isBag(ItemStack stack) {
        return stack.getItem() instanceof PetroleumBundle;
    }

    public static ItemStack selected(ItemStack stack) {
        if (!isBag(stack)) return ItemStack.EMPTY;
        int index = BagSelection.get(stack);
        if (index < 0) return ItemStack.EMPTY;
        var items = BundleStorage.read(stack);
        return index < BagTooltip.shownItems(items.size()) ? items.get(index) : ItemStack.EMPTY;
    }

    // Both texture generation and item registration use the tier IDs.
    static String id(ItemStack stack) {
        return stack.getItem() instanceof PetroleumBundle bag ? bag.visualId() : "";
    }
}
