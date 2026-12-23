package buildcraft.petroleum.mixin;

import buildcraft.petroleum.Petroleum;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Use the exact stained-glass pane item pass, independently from block rendering. */
@Mixin(ItemBlockRenderTypes.class)
abstract class PaneItemRenderTypeMixin {
    @Inject(method = "getRenderType(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/client/renderer/RenderType;",
            at = @At("HEAD"), cancellable = true)
    private static void petroleum$paneItemLayer(ItemStack stack, boolean cull,
                                                CallbackInfoReturnable<RenderType> result) {
        if (!(stack.getItem() instanceof BlockItem)) return;
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id.getNamespace().equals(Petroleum.ID) && id.getPath().endsWith("transparent_plastic_pane"))
            result.setReturnValue(ItemBlockRenderTypes.getRenderType(Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState(), cull));
    }
}
