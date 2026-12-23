package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.math.Fraction;

final class BundleStorage {
    static Item.Properties configure(Item.Properties properties) {
        return properties;
    }

    static TooltipComponent forTooltip(TooltipComponent tooltip, Fraction limit) {
        return tooltip;
    }

    static List<ItemStack> read(ItemStack bundle) {
        List<ItemStack> contents = new ArrayList<>();
        var tag = bundle.getTag();
        if (tag != null) {
            ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
            for (int index = 0; index < items.size(); index++) {
                ItemStack item = ItemStack.of(items.getCompound(index));
                if (!item.isEmpty()) contents.add(item);
            }
        }
        return contents;
    }

    static void write(ItemStack bundle, List<ItemStack> contents) {
        if (contents.isEmpty()) {
            bundle.removeTagKey("Items");
        } else {
            ListTag items = new ListTag();
            for (ItemStack item : contents) items.add(item.save(new CompoundTag()));
            bundle.getOrCreateTag().put("Items", items);
        }
    }

    static boolean sameItem(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameTags(first, second);
    }

    static Fraction weight(ItemStack bundle) {
        return Fraction.getFraction(Math.round(BundleItem.getFullnessDisplay(bundle) * 64), 64);
    }

    static Fraction unitWeight(ItemStack item) {
        if (item.is(Items.BEE_NEST) || item.is(Items.BEEHIVE)) {
            CompoundTag tag = BlockItem.getBlockEntityData(item);
            if (tag != null && !tag.getList("Bees", Tag.TAG_COMPOUND).isEmpty()) return Fraction.ONE;
        }
        return Fraction.getFraction(64 / item.getMaxStackSize(), 64);
    }
}
