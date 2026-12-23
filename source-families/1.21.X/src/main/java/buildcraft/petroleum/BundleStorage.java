package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import org.apache.commons.lang3.math.Fraction;

final class BundleStorage {
    static Item.Properties configure(Item.Properties properties) {
        return properties.component(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
    }

    static TooltipComponent forTooltip(TooltipComponent tooltip, Fraction limit) {
        if (!(tooltip instanceof BundleContents contents) || contents.isEmpty()) return tooltip;
        return BagTooltipWeight.display(new BundleContents.Mutable(contents).toImmutable(), limit);
    }

    static List<ItemStack> read(ItemStack bundle) {
        return bundle.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).itemCopyStream()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    static void write(ItemStack bundle, List<ItemStack> contents) {
        bundle.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.copyOf(contents)));
    }

    static boolean sameItem(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameComponents(first, second);
    }

    static Fraction weight(ItemStack bundle) {
        return bundle.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).weight();
    }

    static Fraction unitWeight(ItemStack item) {
        return new BundleContents(List.of(item.copyWithCount(1))).weight();
    }
}
