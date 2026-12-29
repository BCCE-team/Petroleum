package buildcraft.petroleum;

import net.minecraft.core.Registry;
import net.minecraft.world.item.ItemStack;

final class DistillerWrench {
    private DistillerWrench() {}

    static boolean matches(ItemStack stack) {
        return !stack.isEmpty() && "buildcraftcore:wrench".equals(Registry.ITEM.getKey(stack.getItem()).toString());
    }
    static boolean scraper(ItemStack stack) {
        return !stack.isEmpty() && "buildcraftcore:scraper".equals(Registry.ITEM.getKey(stack.getItem()).toString());
    }
}
