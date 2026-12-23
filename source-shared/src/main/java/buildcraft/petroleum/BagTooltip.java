package buildcraft.petroleum;

import java.util.List;

import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

public record BagTooltip(List<ItemStack> items, int used, int capacity, int progress, int selected) implements TooltipComponent {
    static final int COLUMNS = 4;
    static final int MAX_VISIBLE = 12;
    static final int PROGRESS_WIDTH = 94;

    static int shownItems(int count) {
        return Math.min(count, (count > MAX_VISIBLE ? MAX_VISIBLE - 1 : MAX_VISIBLE)
                - (COLUMNS - count % COLUMNS) % COLUMNS);
    }

    int shownItems() { return shownItems(items.size()); }

    int rows() {
        return (Math.min(items.size(), MAX_VISIBLE) + COLUMNS - 1) / COLUMNS;
    }

    long hiddenCount() {
        long count = 0;
        int end = shownItems();
        for (int index = 0; index < items.size(); index++) {
            if (index >= end) count += items.get(index).getCount();
        }
        return count;
    }
}
