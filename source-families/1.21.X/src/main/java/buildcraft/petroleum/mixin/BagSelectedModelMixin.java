package buildcraft.petroleum.mixin;

import buildcraft.petroleum.BagVisuals;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BundleItem.class)
abstract class BagSelectedModelMixin {
    @Inject(method = "hasSelectedItem", at = @At("HEAD"), cancellable = true)
    private static void petroleum$hasSelected(ItemStack stack, CallbackInfoReturnable<Boolean> result) {
        if (BagVisuals.isBag(stack)) result.setReturnValue(!BagVisuals.selected(stack).isEmpty());
    }

    @Inject(method = "getSelectedItemStack", at = @At("HEAD"), cancellable = true)
    private static void petroleum$selected(ItemStack stack, CallbackInfoReturnable<ItemStack> result) {
        if (BagVisuals.isBag(stack)) result.setReturnValue(BagVisuals.selected(stack));
    }
}
