package buildcraft.petroleum;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;

final class LegacyBagOverlay {
    private LegacyBagOverlay() {}

    static void registerProperty() {
        for (var item : BuiltInRegistries.ITEM) if (item instanceof PetroleumBundle) registerItem(new ItemStack(item));
    }

    // Register the exact hovered item before its model is evaluated, even if
    // loader initialization happens before the item is visible in the registry.
    static void ensureProperty(Slot slot) {
        if (slot != null) registerItem(slot.getItem());
    }

    private static void registerItem(ItemStack stack) {
        var item = stack.getItem();
        if (!(item instanceof PetroleumBundle)) return;
        var id = ResourceLocation.fromNamespaceAndPath(Petroleum.ID, "bag_open");
        if (ItemProperties.getProperty(stack, id) == null)
            ItemProperties.register(item, id, (rendered, level, player, seed) ->
                    BagVisuals.selected(rendered).isEmpty() ? 0F : 1F);
    }

    static void draw(GuiGraphics graphics, Slot slot, int left, int top) {
        if (slot == null) return;
        ItemStack bag = slot.getItem(), selected = BagVisuals.selected(bag);
        if (selected.isEmpty()) return;
        int x = left + slot.x, y = top + slot.y;
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0, 0, BagIconLayers.GRAPHICS_ITEM_POSE_OFFSET);
            graphics.renderFakeItem(selected, x, y);
            // renderFakeItem adds its own +150 Z and flushes item geometry.
            // Draw the front at its absolute depth, rather than inheriting the item offset.
            graphics.pose().translate(0, 0, BagIconLayers.FRONT_Z - BagIconLayers.GRAPHICS_ITEM_POSE_OFFSET);
            RenderSystem.enableDepthTest();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            RenderSystem.enableBlend();
            graphics.blit(ResourceLocation.fromNamespaceAndPath(Petroleum.ID, "textures/item/" + BagVisuals.id(bag) + "_open_front.png"),
                    x, y, 0F, 0F, 16, 16, 16, 16);
        } finally {
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
    }
}
