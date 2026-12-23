package buildcraft.petroleum;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.FormattedCharSequence;

final class BagClientTooltip implements ClientTooltipComponent {
    private final BagTooltip data;
    BagClientTooltip(BagTooltip data) { this.data = data; }

    @Override public int getHeight() { return BagTooltipLayout.height(data, Minecraft.getInstance().font); }
    @Override public int getWidth(Font font) { return BagTooltipLayout.width(data, font); }

    @Override
    public void renderImage(Font font, int x, int y, PoseStack pose, ItemRenderer renderer, int blitOffset) {
        // Screen renders its background at blitOffset, without translating the image's pose.
        pose.pushPose();
        pose.translate(0, 0, blitOffset + 1);
        try {
            BagTooltipLayout.draw(data, font, x, y, getWidth(font), new BagTooltipLayout.Canvas() {
                @Override public void sprite(String name, int left, int top, int w, int h) {
                    pose.pushPose();
                    if (name.equals(BagTooltipLayout.SELECTED_FRONT)) pose.translate(0, 0, 200);
                    RenderSystem.setShader(GameRenderer::getPositionTexShader);
                    RenderSystem.enableTexture();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
                    RenderSystem.setShaderTexture(0, new ResourceLocation(Petroleum.ID, "textures/gui/bag/" + name + ".png"));
                    RenderSystem.enableBlend();
                    int textureWidth = BagTooltipLayout.textureWidth(name);
                    int textureHeight = BagTooltipLayout.textureHeight(name);
                    if (name.equals(BagTooltipLayout.BAR_FILL) && w < textureWidth) {
                        if (w > 1) GuiComponent.blit(pose, left, top, 0F, 0F, w - 1, h, textureWidth, textureHeight);
                        GuiComponent.blit(pose, left + w - 1, top, textureWidth - 1F, 0F, 1, h, textureWidth, textureHeight);
                    } else GuiComponent.blit(pose, left, top, 0F, 0F, w, h, textureWidth, textureHeight);
                    RenderSystem.disableBlend();
                    pose.popPose();
                }
                @Override public void item(ItemStack stack, int itemX, int itemY) {
                    renderer.renderAndDecorateFakeItem(stack, itemX, itemY);
                    renderer.renderGuiItemDecorations(font, stack, itemX, itemY);
                }
                @Override public void text(Component text, int textX, int textY, int color) {
                    GuiComponent.drawString(pose, font, text, textX, textY, color);
                }
                @Override public void line(FormattedCharSequence text, int textX, int textY, int color) { GuiComponent.drawString(pose, font, text, textX, textY, color); }
                @Override public void selectedName(ItemStack stack, int centerX, int gridY, int gridBottom) {
                    var window = Minecraft.getInstance().getWindow();
                    pose.pushPose();
                    pose.translate(0, 0, 200);
                    try {
                        BagTooltipLayout.popup(font, stack.getHoverName().copy().withStyle(stack.getRarity().color), centerX, gridY, gridBottom, window.getGuiScaledWidth(), window.getGuiScaledHeight(),
                                new BagTooltipLayout.PopupCanvas() {
                            @Override public void fill(int l, int t, int r, int b, int c) { GuiComponent.fill(pose, l, t, r, b, c); }
                            @Override public void text(Component text, int tx, int ty, int color) { GuiComponent.drawString(pose, font, text, tx, ty, color); }
                        });
                    } finally { pose.popPose(); }
                }
            });
        } finally { pose.popPose(); }
    }
}
