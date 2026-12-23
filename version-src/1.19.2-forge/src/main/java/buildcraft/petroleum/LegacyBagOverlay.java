package buildcraft.petroleum;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;

final class LegacyBagOverlay {
    private LegacyBagOverlay() {}

    static void registerProperty() {
        for (var item : Registry.ITEM) registerItem(item);
    }

    // Register the exact hovered item before its model is evaluated, even if
    // loader initialization happens before the item is visible in the registry.
    static void ensureProperty(Slot slot) {
        if (slot != null) registerItem(slot.getItem().getItem());
    }

    private static void registerItem(Item item) {
        if (!(item instanceof PetroleumBundle)) return;
        var id = new ResourceLocation(Petroleum.ID, "bag_open");
        if (ItemProperties.getProperty(item, id) == null)
            ItemProperties.register(item, id, (stack, level, player, seed) ->
                    BagVisuals.selected(stack).isEmpty() ? 0F : 1F);
    }

    static void draw(PoseStack pose, Slot slot, int left, int top) {
        if (slot == null) return;
        var bag = slot.getItem();
        var selected = BagVisuals.selected(bag);
        if (selected.isEmpty()) return;
        int x = left + slot.x, y = top + slot.y;
        var renderer = Minecraft.getInstance().getItemRenderer();
        float previous = renderer.blitOffset;
        renderer.blitOffset = BagIconLayers.LEGACY_ITEM_BLIT_OFFSET;
        try { renderer.renderAndDecorateFakeItem(selected, x, y); }
        finally { renderer.blitOffset = previous; }
        pose.pushPose();
        try {
            pose.translate(0, 0, BagIconLayers.FRONT_Z);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.enableTexture();
            RenderSystem.enableDepthTest();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            RenderSystem.setShaderTexture(0, new ResourceLocation(Petroleum.ID, "textures/item/" + BagVisuals.id(bag) + "_open_front.png"));
            RenderSystem.enableBlend();
            GuiComponent.blit(pose, x, y, 0F, 0F, 16, 16, 16, 16);
        } finally {
            RenderSystem.disableBlend();
            pose.popPose();
        }
    }
}
