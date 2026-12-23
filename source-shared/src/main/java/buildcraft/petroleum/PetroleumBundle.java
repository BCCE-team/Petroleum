package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.math.Fraction;

final class PetroleumBundle extends PetroleumBundleBase {
    enum Tier {
        BAG("bag", 96, false), PACKED_BAG("packed_bag", 128, false), SMALL_SACK("small_sack", 150, false),
        LARGE_SACK("large_sack", 200, false), OBSIDIAN_SACK("obsidian_sack", 256, true);

        final String id;
        final int capacity;
        final boolean fireResistant;

        Tier(String id, int capacity, boolean fireResistant) {
            this.id = id;
            this.capacity = capacity;
            this.fireResistant = fireResistant;
        }

        PetroleumBundle create(Item.Properties properties) {
            return new PetroleumBundle(this, properties);
        }
    }

    private final Fraction limit;
    private final int capacity;

    private PetroleumBundle(Tier tier, Item.Properties properties) {
        super(BundleStorage.configure(tier.fireResistant ? properties.stacksTo(1).fireResistant() : properties.stacksTo(1)));
        capacity = tier.capacity;
        limit = Fraction.getFraction(capacity, 64);
    }

    Component fullnessText(ItemStack bundle) {
        int weight = scaleWeight(BundleStorage.weight(bundle), 64);
        return Component.translatable("item.minecraft.bundle.fullness", weight, capacity);
    }

    static int scaledFullness(ItemStack bundle, int scale) {
        var item = (PetroleumBundle)bundle.getItem();
        Fraction weight = BundleStorage.weight(bundle);
        return weight.compareTo(item.limit) >= 0 ? scale : scaleWeight(weight.divideBy(item.limit), scale);
    }

    private static int scaleWeight(Fraction weight, int scale) {
        return (int)((long)weight.getNumerator() * scale / weight.getDenominator());
    }

    @Override
    public int getBarWidth(ItemStack bundle) {
        return 1 + scaledFullness(bundle, 12);
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack bundle) {
        return super.getTooltipImage(bundle).map(tooltip -> BundleStorage.forTooltip(tooltip, limit));
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack bundle, Slot slot, ClickAction action, Player player) {
        ItemStack other = slot.getItem();
        if (other.isEmpty() && action == ClickAction.SECONDARY) {
            return extract(bundle, player, stack -> slot.safeInsert(stack));
        }
        if (other.isEmpty() || action != insertAction()) return false;
        int count = insertable(bundle, other);
        if (count > 0) {
            ItemStack taken = slot.safeTake(other.getCount(), count, player);
            if (!taken.isEmpty()) {
                insert(bundle, taken, taken.getCount(), player);
                synchronize(player);
            }
        }
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack bundle, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess cursor) {
        if (other.isEmpty() && action == ClickAction.SECONDARY && slot.allowModification(player)) {
            return extract(bundle, player, stack -> cursor.set(stack) ? ItemStack.EMPTY : stack);
        }
        if (other.isEmpty()) return super.overrideOtherStackedOnMe(bundle, other, slot, action, player, cursor);
        if (action != insertAction() || !slot.allowModification(player)) return false;
        int count = insertable(bundle, other);
        if (count > 0) {
            insert(bundle, other, count, player);
            other.shrink(count);
            synchronize(player);
        }
        return true;
    }

    private int insertable(ItemStack bundle, ItemStack other) {
        if (!other.getItem().canFitInsideContainerItems() || other.getItem() instanceof BundleItem) return 0;
        Fraction remaining = limit.subtract(BundleStorage.weight(bundle));
        Fraction unit = BundleStorage.unitWeight(other);
        if (remaining.compareTo(Fraction.ZERO) <= 0 || unit.compareTo(Fraction.ZERO) <= 0) return 0;
        return Math.min(other.getCount(), remaining.divideBy(unit).intValue());
    }

    private static void insert(ItemStack bundle, ItemStack other, int count, Player player) {
        List<ItemStack> contents = BundleStorage.read(bundle);
        List<ItemStack> moved = new ArrayList<>();
        for (var it = contents.iterator(); it.hasNext() && count > 0;) {
            ItemStack entry = it.next();
            int transfer = Math.min(count, entry.getMaxStackSize() - entry.getCount());
            if (transfer > 0 && BundleStorage.sameItem(entry, other)) {
                entry.grow(transfer);
                count -= transfer;
                it.remove();
                moved.add(entry);
            }
        }
        while (count > 0) {
            int transfer = Math.min(count, other.getMaxStackSize());
            ItemStack entry = other.copy();
            entry.setCount(transfer);
            moved.add(entry);
            count -= transfer;
        }
        contents.addAll(0, moved);
        BundleStorage.write(bundle, contents);
        play(player, SoundEvents.BUNDLE_INSERT);
    }

    private boolean extract(ItemStack bundle, Player player, UnaryOperator<ItemStack> transfer) {
        List<ItemStack> contents = BundleStorage.read(bundle);
        if (contents.isEmpty()) return true;
        int index = Math.max(0, Math.min(selectedIndex(bundle), contents.size() - 1));
        ItemStack entry = contents.get(index);
        int count = entry.getCount();
        ItemStack remainder = transfer.apply(entry);
        if (remainder.getCount() == count) return true;
        if (remainder.isEmpty()) contents.remove(index);
        else contents.set(index, remainder);
        BundleStorage.write(bundle, contents);
        play(player, SoundEvents.BUNDLE_REMOVE_ONE);
        synchronize(player);
        return true;
    }

    private static void synchronize(Player player) {
        if (player instanceof ServerPlayer) player.containerMenu.broadcastChanges();
    }

    private static void play(Player player, SoundEvent sound) {
        player.playSound(sound, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
    }
}
