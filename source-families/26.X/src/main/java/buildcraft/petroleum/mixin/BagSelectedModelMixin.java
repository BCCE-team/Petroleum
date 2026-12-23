package buildcraft.petroleum.mixin;

import buildcraft.petroleum.BagVisuals;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BundleItem.class)
abstract class BagSelectedModelMixin {
    @Inject(method = "getSelectedItem", at = @At("HEAD"), cancellable = true)
    private static void petroleum$selected(ItemStack stack, CallbackInfoReturnable<ItemStackTemplate> result) {
        if (!BagVisuals.isBag(stack)) return;
        var selected = BagVisuals.selected(stack);
        result.setReturnValue(selected.isEmpty() ? null : ItemStackTemplate.fromNonEmptyStack(selected));
    }
}
