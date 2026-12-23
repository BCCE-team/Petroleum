package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.component.Bees;

final class BundleStorage {
    static boolean isEmpty(ItemStack bag) {
        var contents = bag.get(BagContents.TYPE);
        var legacy = bag.get(DataComponents.BUNDLE_CONTENTS);
        return contents != null ? contents.isEmpty() : legacy == null || legacy.isEmpty();
    }

    static List<ItemStack> read(ItemStack bag) {
        var contents = bag.get(BagContents.TYPE);
        if (contents != null) return contents.copyItems();
        var legacy = bag.get(DataComponents.BUNDLE_CONTENTS);
        return legacy == null ? new ArrayList<>() : legacy.items().stream().map(ItemStackTemplate::create)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    static void write(ItemStack bag, List<ItemStack> items) {
        if (items.isEmpty()) bag.remove(BagContents.TYPE);
        else bag.set(BagContents.TYPE, new BagContents(items));
        bag.remove(DataComponents.BUNDLE_CONTENTS);
    }

    static boolean sameItem(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameComponents(first, second);
    }

    static void spill(ItemEntity entity, List<ItemStack> items) {
        ItemUtils.onContainerDestroyed(entity, items.stream());
    }

    static void playInsertFail(Player player) {
        player.playSound(SoundEvents.BUNDLE_INSERT_FAIL, 1F, 1F);
    }

    static boolean hasBees(ItemStack item) {
        return !item.getOrDefault(DataComponents.BEES, Bees.EMPTY).bees().isEmpty();
    }
}
