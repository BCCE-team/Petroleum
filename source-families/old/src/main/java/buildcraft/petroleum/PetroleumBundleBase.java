package buildcraft.petroleum;

import java.util.List;
import java.util.Optional;

import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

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
    public void appendHoverText(ItemStack bundle, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(fullnessText(bundle).copy().withStyle(ChatFormatting.GRAY));
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack bundle) {
        NonNullList<ItemStack> items = NonNullList.create();
        items.addAll(BundleStorage.read(bundle));
        return Optional.of(new BundleTooltip(items, PetroleumBundle.scaledFullness(bundle, 64)));
    }
}
