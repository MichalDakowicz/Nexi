package nexi.client.recipe;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import nexi.Nexi;

/** EMI MicroTextRenderer glyph coordinates adapted to retained GUI extraction. EMI MIT notice bundled. */
public final class MicroAmounts {
    private record Glyph(int width, int u, int v) {}
    private MicroAmounts() {}
    private static Glyph glyph(char c) {
        if (c >= '0' && c <= '9') return new Glyph(5, (c - '0') * 5, 0);
        return switch (c) {
            case '.' -> new Glyph(3, 0, 14); case 'k' -> new Glyph(5, 3, 14);
            case 'M' -> new Glyph(5, 8, 14); case 'B' -> new Glyph(5, 13, 14);
            case 'T' -> new Glyph(5, 18, 14); case 'L' -> new Glyph(5, 0, 28);
            case 'd' -> new Glyph(5, 5, 28); case 'm' -> new Glyph(5, 10, 28);
            default -> null;
        };
    }
    public static void draw(GuiGraphicsExtractor graphics, String text, int right, int bottom, int maximumWidth) {
        int width = 1;
        for (char c : text.toCharArray()) { var glyph = glyph(c); if (glyph == null) { fallback(graphics, text, right, bottom, maximumWidth); return; } width += glyph.width() - 1; }
        if (width > maximumWidth) { fallback(graphics, text, right, bottom, maximumWidth); return; }
        int x = right - width;
        for (char c : text.toCharArray()) {
            var glyph = glyph(c);
            graphics.blit(RenderPipelines.GUI_TEXTURED, Nexi.id("textures/gui/emi/microfont.png"), x, bottom - 7, glyph.u(), glyph.v(), glyph.width(), 7, 256, 256);
            graphics.blit(RenderPipelines.GUI_TEXTURED, Nexi.id("textures/gui/emi/microfont.png"), x, bottom - 7, glyph.u(), glyph.v() + 7, glyph.width(), 7, 256, 256);
            x += glyph.width() - 1;
        }
    }
    private static void fallback(GuiGraphicsExtractor graphics, String text, int right, int bottom, int maximumWidth) {
        var font = net.minecraft.client.Minecraft.getInstance().font;
        if (font.width(text) / 2 > maximumWidth) text = "+";
        graphics.pose().pushMatrix();
        try { graphics.pose().translate(right - font.width(text) / 2f, bottom - 5); graphics.pose().scale(.5f, .5f); graphics.text(font, text, 0, 0, 0xFFFFFFFF, true); }
        finally { graphics.pose().popMatrix(); }
    }
}
