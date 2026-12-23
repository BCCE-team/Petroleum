package buildcraft.petroleum;

import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Bees;

final class BundleVersion {
    static boolean hasBees(ItemStack item) {
        return !item.getOrDefault(DataComponents.BEES, Bees.EMPTY).bees().isEmpty();
    }

    static void playInsertFail(Player player) {
        player.playSound(SoundEvents.BUNDLE_INSERT_FAIL, 1F, 1F);
    }
}
