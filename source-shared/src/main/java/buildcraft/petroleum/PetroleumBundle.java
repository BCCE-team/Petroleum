package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

final class PetroleumBundle extends PetroleumBundleBase {
    enum Tier {
        BAG("bag", 96, false), PACKED_BAG("packed_bag", 128, false), SMALL_SACK("small_sack", 150, false),
        LARGE_SACK("large_sack", 200, false), OBSIDIAN_SACK("obsidian_sack", 256, true);

        final String id;
        final int capacity;
        final boolean fireResistant;
        private PetroleumBundle registeredItem;

        Tier(String id, int capacity, boolean fireResistant) {
            this.id = id;
            this.capacity = capacity;
            this.fireResistant = fireResistant;
        }

        PetroleumBundle create(Item.Properties properties) {
            PetroleumBundle item=new PetroleumBundle(this, properties);
            registeredItem=item;
            return item;
        }
        Item registeredItem(){return registeredItem;}
    }

    static final int USE_DURATION = 200;
    private static final int BAR_COLOR = 0xFF7087FF;
    private static final int FULL_BAR_COLOR = 0xFFFF5454;
    private final int capacity;
    private final String visualId;

    private PetroleumBundle(Tier tier, Item.Properties properties) {
        super(tier.fireResistant ? properties.stacksTo(1).fireResistant() : properties.stacksTo(1));
        this.capacity = tier.capacity;
        this.visualId = tier.id;
    }

    String visualId() { return visualId; }

    @Override
    public boolean isBarVisible(ItemStack bundle) {
        return !BundleStorage.isEmpty(bundle);
    }

    @Override
    public int getBarColor(ItemStack bundle) {
        return getBarWidth(bundle) == 13 ? FULL_BAR_COLOR : BAR_COLOR;
    }

    @Override
    public int getBarWidth(ItemStack bundle) {
        return 1 + weight(BundleStorage.read(bundle)).scaled(capacity, 12);
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack bundle) {
        var items = BundleStorage.read(bundle);
        var weight = weight(items);
        int selected = BagSelection.get(bundle);
        return Optional.of(new BagTooltip(items, weight.wholeUnits(), capacity,
                weight.scaled(capacity, BagTooltip.PROGRESS_WIDTH),
                selected < BagTooltip.shownItems(items.size()) ? selected : -1));
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack bundle, Slot slot, ClickAction action, Player player) {
        ItemStack other = slot.getItem();
        if (other.isEmpty() && action == ClickAction.SECONDARY) {
            extract(bundle, player, slot::safeInsert);
            synchronize(player);
            return true;
        }
        if (other.isEmpty() || action != ClickAction.PRIMARY) return false;
        var contents = BundleStorage.read(bundle);
        int count = insertable(contents, other);
        if (count > 0) {
            ItemStack taken = slot.safeTake(other.getCount(), count, player);
            if (!taken.isEmpty()) {
                insert(bundle, contents, taken, taken.getCount(), player);
                synchronize(player);
                return true;
            }
        }
        BundleStorage.playInsertFail(player);
        synchronize(player);
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack bundle, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess cursor) {
        if (other.isEmpty() && action == ClickAction.SECONDARY) {
            if (slot.allowModification(player) && extract(bundle, player, stack -> cursor.set(stack) ? ItemStack.EMPTY : stack)) {
                slot.setChanged();
            }
            synchronize(player);
            return true;
        }
        if (other.isEmpty() || action != ClickAction.PRIMARY) {
            BagSelection.clear(player, bundle);
            return false;
        }
        var contents = BundleStorage.read(bundle);
        int count = slot.allowModification(player) ? insertable(contents, other) : 0;
        if (count > 0) {
            insert(bundle, contents, other, count, player);
            other.shrink(count);
            slot.setChanged();
        } else {
            BundleStorage.playInsertFail(player);
        }
        synchronize(player);
        return true;
    }

    private int insertable(List<ItemStack> contents, ItemStack other) {
        Item item = other.getItem();
        if (!item.canFitInsideContainerItems() || item instanceof BundleItem || item instanceof PetroleumBundle) return 0;
        return weight(contents).fitting(capacity, weightStackSize(other), other.getCount());
    }

    private static int weightStackSize(ItemStack stack) {
        return BundleStorage.hasBees(stack) ? 1 : Math.max(1, stack.getMaxStackSize());
    }

    private static BagWeight weight(List<ItemStack> contents) {
        var result = new BagWeight();
        for (ItemStack item : contents) result.add(item.getCount(), weightStackSize(item));
        return result;
    }

    private static void insert(ItemStack bundle, List<ItemStack> contents, ItemStack other, int count, Player player) {
        insertItems(contents, other, count);
        BundleStorage.write(bundle, contents);
        BagSelection.clear(player, bundle);
        play(player, SoundEvents.BUNDLE_INSERT);
    }

    private static void insertItems(List<ItemStack> contents, ItemStack other, int count) {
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
    }

    private boolean extract(ItemStack bundle, Player player, UnaryOperator<ItemStack> transfer) {
        List<ItemStack> contents = BundleStorage.read(bundle);
        if (contents.isEmpty()) return false;
        int selected = BagSelection.get(player, bundle, contents);
        int index = selected >= 0 && selected < contents.size() ? selected : 0;
        ItemStack entry = contents.remove(index);
        int count = entry.getCount();
        ItemStack remainder = transfer.apply(entry);
        // Vanilla removes the chosen entry, resets selection and reinserts any
        // part rejected by the destination at the front of the bundle.
        if (!remainder.isEmpty()) insertItems(contents, remainder, remainder.getCount());
        BundleStorage.write(bundle, contents);
        BagSelection.clear(player, bundle);
        if (remainder.isEmpty()) play(player, SoundEvents.BUNDLE_REMOVE_ONE);
        return remainder.getCount() != count;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack bundle, int remaining) {
        int elapsed = USE_DURATION - remaining;
        if (elapsed != 0 && (elapsed <= 10 || elapsed % 2 != 0)) return;
        if (!(level instanceof ServerLevel server) || !(user instanceof ServerPlayer player)) return;
        var contents = BundleStorage.read(bundle);
        if (contents.isEmpty()) return;
        int selected = BagSelection.get(player, bundle, contents);
        int index = selected >= 0 && selected < contents.size() ? selected : 0;
        ItemStack first = contents.get(index);
        if (!BundleDrop.drop(player, first)) return;
        contents.remove(index);
        play(player, SoundEvents.BUNDLE_REMOVE_ONE);
        BundleStorage.write(bundle, contents);
        BagSelection.clear(player, bundle);
        level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.8F,
                0.8F + player.getRandom().nextFloat() * 0.4F);
        player.awardStat(Stats.ITEM_USED.get(this));
        synchronize(player);
    }

    @Override
    public void onDestroyed(ItemEntity entity) {
        var bundle = entity.getItem();
        var contents = BundleStorage.read(bundle);
        BundleStorage.write(bundle, List.of());
        BundleStorage.spill(entity, contents);
    }

    private static void synchronize(Player player) {
        if (player instanceof ServerPlayer) player.containerMenu.broadcastChanges();
    }

    static void play(Player player, SoundEvent sound) {
        player.playSound(sound, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
    }
}
