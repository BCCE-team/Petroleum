package buildcraft.petroleum;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Prediction;

final class BundleDrop {
    static boolean drop(ServerPlayer player, ItemStack stack) {
        return player.drop(stack, true, Prediction.PREDICTED) != null;
    }
}
