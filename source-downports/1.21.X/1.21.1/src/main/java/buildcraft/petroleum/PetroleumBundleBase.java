package buildcraft.petroleum;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

abstract class PetroleumBundleBase extends BundleItem {
    PetroleumBundleBase(Item.Properties properties) {
        super(properties);
    }

    ClickAction insertAction() {
        return ClickAction.SECONDARY;
    }

    int selectedIndex(ItemStack bundle) {
        return 0;
    }

    abstract Component fullnessText(ItemStack bundle);

    @Override
    public void appendHoverText(ItemStack bundle, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(fullnessText(bundle).copy().withStyle(ChatFormatting.GRAY));
    }
}
