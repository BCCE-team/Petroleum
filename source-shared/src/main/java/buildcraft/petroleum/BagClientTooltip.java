package buildcraft.petroleum;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.core.component.DataComponents;
import java.util.List;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.FormattedCharSequence;

final class BagClientTooltip implements ClientTooltipComponent {
    private final BagTooltip data;
    BagClientTooltip(BagTooltip data) { this.data = data; }

    @Override public int getHeight(Font font) { return BagTooltipLayout.height(data, font); }
    @Override public boolean showTooltipWithItemInHand() { return true; }
    @Override public int getWidth(Font font) { return BagTooltipLayout.width(data, font); }

    @Override
    public void renderImage(Font font, int x, int y, int width, int height, GuiGraphics graphics) {
        BagTooltipLayout.draw(data, font, x, y, width, new BagTooltipLayout.Canvas() {
            @Override
            public void sprite(String name, int left, int top, int w, int h) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("container/bundle/" + name), left, top, w, h);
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
                var label = BagTooltipLayout.clampName(font, stack.getStyledHoverName(), graphics.guiWidth());
                int nameWidth = font.width(label);
                int desiredX = BagTooltipLayout.nameX(centerX, nameWidth, graphics.guiWidth());
                int desiredY = BagTooltipLayout.nameY(gridY, gridBottom, graphics.guiHeight(), font.lineHeight);
                graphics.renderTooltip(font, List.of(ClientTooltipComponent.create(label.getVisualOrderText())),
                        desiredX - 12, desiredY + 12, DefaultTooltipPositioner.INSTANCE,
                        stack.get(DataComponents.TOOLTIP_STYLE));
            }
        });
    }
}
