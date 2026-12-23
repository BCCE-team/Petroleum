package buildcraft.petroleum;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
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
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        BagTooltipLayout.draw(data, font, x, y, getWidth(font), new BagTooltipLayout.Canvas() {
            @Override
            public void sprite(String name, int left, int top, int w, int h) {
                graphics.pose().pushPose();
                if (name.equals(BagTooltipLayout.SELECTED_FRONT)) graphics.pose().translate(0, 0, 200);
                var texture = ResourceLocation.fromNamespaceAndPath(Petroleum.ID, "textures/gui/bag/" + name + ".png");
                int textureWidth = BagTooltipLayout.textureWidth(name);
                int textureHeight = BagTooltipLayout.textureHeight(name);
                if (name.equals(BagTooltipLayout.BAR_FILL) && w < textureWidth) {
                    if (w > 1) graphics.blit(texture, left, top, 0F, 0F, w - 1, h, textureWidth, textureHeight);
                    graphics.blit(texture, left + w - 1, top, textureWidth - 1F, 0F, 1, h, textureWidth, textureHeight);
                } else graphics.blit(texture, left, top, 0F, 0F, w, h, textureWidth, textureHeight);
                graphics.pose().popPose();
            }

            @Override public void item(ItemStack stack, int itemX, int itemY) {
                graphics.renderFakeItem(stack, itemX, itemY);
                graphics.renderItemDecorations(font, stack, itemX, itemY);
            }

            @Override public void text(Component text, int textX, int textY, int color) {
                graphics.drawString(font, text, textX, textY, color);
            }

            @Override public void line(FormattedCharSequence text, int textX, int textY, int color) { graphics.drawString(font, text, textX, textY, color); }
            @Override public void selectedName(ItemStack stack, int centerX, int gridY, int gridBottom) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                BagTooltipLayout.popup(font, stack.getHoverName().copy().withStyle(stack.getRarity().color()), centerX, gridY, gridBottom, graphics.guiWidth(), graphics.guiHeight(),
                        new BagTooltipLayout.PopupCanvas() {
                    @Override public void fill(int l, int t, int r, int b, int c) { graphics.fill(l, t, r, b, c); }
                    @Override public void text(Component text, int tx, int ty, int color) { graphics.drawString(font, text, tx, ty, color); }
                });
                graphics.pose().popPose();
            }
        });
    }
}
