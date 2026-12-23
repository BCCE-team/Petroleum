package buildcraft.petroleum;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.locale.Language;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

final class BagTooltipLayout {
    static final int WIDTH = BagTooltip.PROGRESS_WIDTH + 2;
    private static final int CELL = 24;
    static final String SLOT = "slot_background";
    static final String SELECTED_BACK = "slot_highlight_back";
    static final String SELECTED_FRONT = "slot_highlight_front";
    static final String BAR_BASE = "bundle_progressbar_border";
    static final String BAR_FILL = "bundle_progressbar_fill";
    static final String BAR_FULL = "bundle_progressbar_full";

    interface Canvas {
        void sprite(String name, int left, int top, int width, int height);
        void item(ItemStack stack, int itemX, int itemY);
        void text(Component text, int textX, int textY, int color);
        void line(FormattedCharSequence text, int textX, int textY, int color);
        void selectedName(ItemStack stack, int centerX, int gridY, int gridBottom);
    }

    private static Component vanillaText(String suffix) {
        String vanilla = "item.minecraft.bundle." + suffix;
        return Component.translatable(Language.getInstance().has(vanilla) ? vanilla : "tooltip." + Petroleum.ID + ".bag." + suffix);
    }

    private static int contentHeight(BagTooltip data, Font font) {
        return data.items().isEmpty() ? font.split(vanillaText("empty.description"), WIDTH).size() * 9 : CELL * data.rows();
    }

    static int height(BagTooltip data, Font font) { return contentHeight(data, font) + 21; }

    static int width(BagTooltip data, Font font) { return WIDTH; }

    static void draw(BagTooltip data, Font font, int tooltipX, int tooltipY, int width, Canvas draw) {
        int gridX = tooltipX + (width - WIDTH) / 2;
        int gridY = tooltipY;
        int visible = data.shownItems();
        int cells = data.rows() * BagTooltip.COLUMNS;
        boolean overflow = data.items().size() > BagTooltip.MAX_VISIBLE;
        for (int index = 0; index < visible; index++) {
            int cell = cells - 1 - index - (overflow ? 1 : 0);
            int left = gridX + cell % BagTooltip.COLUMNS * CELL;
            int top = gridY + cell / BagTooltip.COLUMNS * CELL;
            int item = visible - 1 - index;
            boolean selected = item == data.selected();
            draw.sprite(selected ? SELECTED_BACK : SLOT, left, top, CELL, CELL);
            draw.item(data.items().get(item), left + 4, top + 4);
            if (selected) draw.sprite(SELECTED_FRONT, left, top, CELL, CELL);
        }
        if (overflow) {
            Component more = Component.literal("+" + data.hiddenCount());
            draw.text(more, gridX + WIDTH - (CELL + font.width(more)) / 2,
                    gridY + (data.rows() - 1) * CELL + 8, 0xFFFFFFFF);
        }
        if (data.items().isEmpty()) {
            int lineY = gridY;
            for (var line : font.split(vanillaText("empty.description"), WIDTH)) {
                draw.line(line, gridX, lineY, 0xFFAAAAAA);
                lineY += 9;
            }
        }
        int barY = gridY + contentHeight(data, font) + 4;
        int progress = data.progress();
        if (progress > 0) draw.sprite(progress == BagTooltip.PROGRESS_WIDTH ? BAR_FULL : BAR_FILL,
                gridX + 1, barY, progress, 13);
        draw.sprite(BAR_BASE, gridX, barY, WIDTH, 13);
        Component fullness = data.items().isEmpty() ? vanillaText("empty") :
                data.progress() == BagTooltip.PROGRESS_WIDTH ? vanillaText("full") : null;
        if (fullness != null) draw.text(fullness, gridX + (WIDTH - font.width(fullness)) / 2, barY + 3, 0xFFFFFFFF);
        if (data.selected() >= 0 && data.selected() < data.shownItems()) {
            draw.selectedName(data.items().get(data.selected()), gridX + WIDTH / 2,
                    gridY, gridY + height(data, font));
        }
    }

    static int textureWidth(String name) {
        return name.equals(BAR_FULL) || name.equals(BAR_FILL) ? 94
                : name.startsWith("bundle_progressbar") ? 96 : CELL;
    }

    static int textureHeight(String name) { return name.startsWith("bundle_progressbar") ? 13 : CELL; }

    interface PopupCanvas {
        void fill(int left, int top, int right, int bottom, int color);
        void text(Component text, int textX, int textY, int color);
    }

    static Component clampName(Font font, Component label, int screenWidth) {
        int maxWidth = Math.max(1, screenWidth - 10);
        if (font.width(label) > maxWidth) {
            return Component.literal(font.plainSubstrByWidth(label.getString(), Math.max(0, maxWidth - font.width("…"))) + "…");
        }
        return label;
    }

    static void popup(Font font, Component label, int centerX, int gridY, int gridBottom,
                      int screenWidth, int screenHeight, PopupCanvas canvas) {
        label = clampName(font, label, screenWidth);
        int width = font.width(label), height = font.lineHeight;
        int x = nameX(centerX, width, screenWidth), y = nameY(gridY, gridBottom, screenHeight, height);
        // A separate Minecraft-style tooltip background and border.
        canvas.fill(x - 4, y - 4, x + width + 4, y + height + 4, 0xF0100010);
        canvas.fill(x - 3, y - 3, x + width + 3, y - 2, 0xFF5030A0);
        canvas.fill(x - 3, y + height + 2, x + width + 3, y + height + 3, 0xFF301060);
        canvas.fill(x - 3, y - 2, x - 2, y + height + 2, 0xFF402080);
        canvas.fill(x + width + 2, y - 2, x + width + 3, y + height + 2, 0xFF402080);
        canvas.text(label, x, y, 0xFFFFFFFF);
    }

    // Selected item name belongs to an independent popup, never the main tooltip content.
    static int nameX(int center, int width, int screenWidth) {
        return Math.max(5, Math.min(center - width / 2, screenWidth - width - 5));
    }

    static int nameY(int gridY, int gridBottom, int screenHeight, int fontHeight) {
        int above = gridY - fontHeight - 18;
        return above >= 5 ? above : Math.max(5, Math.min(gridBottom + 6, screenHeight - fontHeight - 5));
    }
}
