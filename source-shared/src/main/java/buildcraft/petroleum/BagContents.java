package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;

final class BagContents {
    static final DataComponentType<BagContents> TYPE = DataComponentType.<BagContents>builder()
            .persistent(ItemStack.CODEC.listOf().xmap(BagContents::new, contents -> contents.items))
            .networkSynchronized(ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).map(BagContents::new, contents -> contents.items))
            .build();

    private final List<ItemStack> items;

    BagContents(List<ItemStack> items) {
        this.items = items.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
    }

    boolean isEmpty() {
        return items.isEmpty();
    }

    List<ItemStack> copyItems() {
        return items.stream().map(ItemStack::copy).collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof BagContents contents && ItemStack.listMatches(items, contents.items);
    }

    @Override
    public int hashCode() {
        return ItemStack.hashStackList(items);
    }
}
