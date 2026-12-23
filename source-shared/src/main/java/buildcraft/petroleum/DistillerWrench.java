package buildcraft.petroleum;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

final class DistillerWrench {
    private DistillerWrench() {}

    static boolean matches(ItemStack stack) {
        return !stack.isEmpty() && "buildcraftcore:wrench".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }
}
