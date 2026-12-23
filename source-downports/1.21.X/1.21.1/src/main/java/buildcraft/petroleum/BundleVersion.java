package buildcraft.petroleum;

import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

final class BundleVersion {
    static boolean hasBees(ItemStack item) {
        return !item.getOrDefault(DataComponents.BEES, List.of()).isEmpty();
    }

    static void playInsertFail(Player player) {}
}
