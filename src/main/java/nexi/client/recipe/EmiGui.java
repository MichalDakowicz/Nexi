package nexi.client.recipe;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import nexi.Nexi;
import nexi.core.grid.SidebarLayout.Bounds;

/**
 * EMI GUI assets and nine-patch rendering adapted to 26.2's retained GUI API.
 * Upstream: EmiRenderHelper, EmiTexture and SizedButtonWidget at 81f6453c.
 * Copyright (c) 2022 Emi; MIT notice is bundled at META-INF/licenses/emi.txt.
 */
public final class EmiGui {
    private static final Identifier BACKGROUND = Nexi.id("textures/gui/emi/background.png");
    private static final Identifier WIDGETS = Nexi.id("textures/gui/emi/widgets.png");
    private static final Identifier BUTTONS = Nexi.id("textures/gui/emi/buttons.png");
    private static final int[][] SETTINGS_LETTERS = {
            {0b10001, 0b11001, 0b10101, 0b10011, 0b10001}, // N
            {0b11111, 0b10000, 0b11110, 0b10000, 0b11111}, // E
            {0b10001, 0b01010, 0b00100, 0b01010, 0b10001}, // X
            {0b11111, 0b00100, 0b00100, 0b00100, 0b11111}  // I
    };

    private EmiGui() {}

    static void patch(GuiGraphicsExtractor graphics, Bounds bounds, int u, int v, int corner, int center) {
        int[] destinationX = {bounds.x(), bounds.x() + corner, bounds.x() + bounds.width() - corner};
        int[] destinationY = {bounds.y(), bounds.y() + corner, bounds.y() + bounds.height() - corner};
        int[] widths = {corner, bounds.width() - 2 * corner, corner};
        int[] heights = {corner, bounds.height() - 2 * corner, corner};
        int[] sourceWidths = {corner, center, corner};
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                int sourceX = u + (column == 0 ? 0 : column == 1 ? corner : corner + center);
                int sourceY = v + (row == 0 ? 0 : row == 1 ? corner : corner + center);
                graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, destinationX[column], destinationY[row],
                        sourceX, sourceY, widths[column], heights[row], sourceWidths[column], sourceWidths[row], 256, 256);
            }
        }
    }

    public static void widget(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, WIDGETS, x, y, u, v, width, height, 256, 256);
    }
    public static void configButton(GuiGraphicsExtractor graphics, Bounds bounds, boolean hovered) {
        // Fixed five-pixel glyph cells keep NE and XI equally wide regardless of the active font pack.
        int color = hovered ? 0xFFFFFFFF : 0xFFDDDDDD;
        int x = bounds.x() + (bounds.width() - 12) / 2;
        int y = bounds.y() + (bounds.height() - 12) / 2;
        for (int letter = 0; letter < SETTINGS_LETTERS.length; letter++) {
            int left = x + letter % 2 * 7, top = y + letter / 2 * 7;
            for (int row = 0; row < 5; row++) for (int column = 0; column < 5; column++) {
                if ((SETTINGS_LETTERS[letter][row] & (1 << (4 - column))) != 0) {
                    graphics.fill(left + column, top + row, left + column + 1, top + row + 1, color);
                }
            }
        }
    }
    static void screenshotButton(GuiGraphicsExtractor graphics, Bounds bounds, int mouseX, int mouseY) {
        graphics.fill(bounds.x(), bounds.y(), bounds.x() + bounds.width(), bounds.y() + bounds.height(), bounds.contains(mouseX, mouseY) ? 0xFFAAAAAA : 0xFF777777);
        graphics.outline(bounds.x() + 2, bounds.y() + 3, 8, 6, 0xFF222222);
        graphics.fill(bounds.x() + 5, bounds.y() + 5, bounds.x() + 7, bounds.y() + 7, 0xFF222222);
    }

    public static void recipeFavorite(GuiGraphicsExtractor graphics, int itemX, int itemY) {
        // Same four-pixel marker as EmiRenderHelper.renderRecipeFavorite, above the item's top-right corner.
        widget(graphics, itemX + 12, itemY, 16, 252, 4, 4);
    }

    public static void arrow(GuiGraphicsExtractor graphics, Bounds bounds, boolean left, boolean enabled, int mouseX, int mouseY) {
        int v = enabled ? bounds.contains(mouseX, mouseY) ? 12 : 0 : 24;
        graphics.blit(RenderPipelines.GUI_TEXTURED, BUTTONS, bounds.x(), bounds.y(), left ? 0 : 12, v, 12, 12, 256, 256);
    }

    static void fillButton(GuiGraphicsExtractor graphics, Bounds bounds, boolean enabled, int mouseX, int mouseY) {
        int v = enabled ? bounds.contains(mouseX, mouseY) ? 12 : 0 : 24;
        graphics.blit(RenderPipelines.GUI_TEXTURED, BUTTONS, bounds.x(), bounds.y(), 24, v, 12, 12, 256, 256);
    }

    static void treeButton(GuiGraphicsExtractor graphics, Bounds bounds, int mouseX, int mouseY) {
        treeButton(graphics, bounds, true, mouseX, mouseY);
    }

    static void treeButton(GuiGraphicsExtractor graphics, Bounds bounds, boolean enabled, int mouseX, int mouseY) {
        if (bounds.width() < 1 || bounds.height() < 1) return;
        graphics.blit(RenderPipelines.GUI_TEXTURED, BUTTONS, bounds.x(), bounds.y(), 36,
                enabled ? bounds.contains(mouseX, mouseY) ? 12 : 0 : 24, 12, 12, 256, 256);
    }

    static void defaultButton(GuiGraphicsExtractor graphics, Bounds bounds, boolean selected, boolean enabled,
            int mouseX, int mouseY) {
        int v = enabled ? (selected ? 36 : 0) + (bounds.contains(mouseX, mouseY) ? 12 : 0) : 24;
        graphics.blit(RenderPipelines.GUI_TEXTURED, BUTTONS, bounds.x(), bounds.y(), 48, v, 12, 12, 256, 256);
    }
}
