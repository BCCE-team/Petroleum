package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;

final class BundleStorage {
    static boolean isEmpty(ItemStack bag) {
        var tag = bag.getTag();
        return tag == null || tag.getList("Items", Tag.TAG_COMPOUND).isEmpty();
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

    static void spill(ItemEntity entity, List<ItemStack> items) {
        ItemUtils.onContainerDestroyed(entity, items.stream());
    }

    static void playInsertFail(Player player) {}

    static boolean hasBees(ItemStack item) {
        if (item.is(Items.BEE_NEST) || item.is(Items.BEEHIVE)) {
            CompoundTag tag = BlockItem.getBlockEntityData(item);
            return tag != null && !tag.getList("Bees", Tag.TAG_COMPOUND).isEmpty();
        }
        return false;
    }
}
