package buildcraft.petroleum;

import net.minecraft.util.ARGB;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

abstract class PetroleumBundleBase extends BundleItem {
    private static final int BAR_COLOR = ARGB.colorFromFloat(1F, 0.44F, 0.53F, 1F);
    private static final int FULL_BAR_COLOR = ARGB.colorFromFloat(1F, 1F, 0.33F, 0.33F);

    PetroleumBundleBase(Item.Properties properties) {
        super(properties);
    }

    ClickAction insertAction() {
        return ClickAction.PRIMARY;
    }

    int selectedIndex(ItemStack bundle) {
        return BundleItem.getSelectedItemIndex(bundle);
    }

    @Override
    public int getBarColor(ItemStack bundle) {
        return getBarWidth(bundle) == 13 ? FULL_BAR_COLOR : BAR_COLOR;
    }
}
