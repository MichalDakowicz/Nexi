package nexi.client.search;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import nexi.core.search.SearchQuery;
import org.lwjgl.glfw.GLFW;

/** Same native edit behavior, colored syntax, history and focus semantics on every NEXI search surface. */
public class SearchBox extends EditBox {
    private Runnable changed = () -> {};
    private int seen;
    private boolean synchronizing;
    private boolean navigating;
    public boolean rendered;

    public SearchBox(int x, int y, int width) {
        super(Minecraft.getInstance().font, x, y, width, 20, Component.translatable("screen.nexi.search"));
        this.setMaxLength(SearchQuery.MAX_QUERY);
        this.setHint(Component.translatable("screen.nexi.search"));
        this.setValue(SearchController.text());
        this.seen = SearchController.revision();
        this.setResponder(value -> {
            if (!this.synchronizing) SearchController.edit(value, this.navigating);
            this.seen = SearchController.revision();
            this.changed.run();
        });
        this.addFormatter(this::format);
    }

    public void onSearchChanged(Runnable callback) { this.changed = callback; }

    public void synchronize() {
        int revision = SearchController.revision();
        if (revision == this.seen) return;
        this.synchronizing = true;
        try {
            if (!this.getValue().equals(SearchController.text())) this.setValue(SearchController.text());
            else this.changed.run();
            this.seen = revision;
        } finally { this.synchronizing = false; }
    }

    private FormattedCharSequence format(String text, int offset) {
        SearchQuery query = SearchController.query();
        return sink -> {
            for (int index = 0; index < text.length();) {
                int codepoint = text.codePointAt(index);
                var color = query.colorAt(offset + index);
                if (!sink.accept(index, Style.EMPTY.withColor(color.rgb()), codepoint)) return false;
                index += Character.charCount(codepoint);
            }
            return true;
        };
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (this.isFocused() && (event.key() == GLFW.GLFW_KEY_UP || event.key() == GLFW.GLFW_KEY_DOWN)) {
            this.navigating = true;
            try {
                this.setValue(event.key() == GLFW.GLFW_KEY_UP ? SearchController.history().previous(this.getValue())
                        : SearchController.history().next(this.getValue()));
                this.moveCursorToEnd(false);
            } finally { this.navigating = false; }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override public void setFocused(boolean focused) {
        if (this.isFocused() && !focused) SearchController.history().commit(this.getValue());
        super.setFocused(focused);
    }

    @Override public boolean mouseClicked(MouseButtonEvent mouse, boolean doubleClick) {
        if (!this.visible || !this.isMouseOver(mouse.x(), mouse.y())) return false;
        if (mouse.button() == 1) {
            this.setValue("");
            this.setFocused(true);
            return true;
        }
        if (mouse.button() == 0 && doubleClick) {
            SearchController.toggleHighlight();
            this.setFocused(true);
            return true;
        }
        return super.mouseClicked(mouse, doubleClick);
    }

    public Component help() {
        var issue = SearchController.feedback();
        var level = nexi.client.library.LibraryConfig.HELP_LEVEL.get();
        var result = Component.translatable(level == nexi.client.library.LibraryConfig.HelpLevel.FULL ? "search.nexi.help" : "screen.nexi.search_help");
        if (issue != SearchQuery.Issue.NONE) result = Component.translatable(issue.translationKey()).append("\n").append(result);
        if (SearchController.highlighting()) result.append("\n").append(Component.translatable("search.nexi.highlight_on"));
        return result;
    }

    @Override public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.synchronize();
        this.rendered = true;
        super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
        var issue = SearchController.feedback();
        if (issue != SearchQuery.Issue.NONE || SearchController.highlighting()) {
            int color = issue.fatal() ? 0xFFFF5555 : issue != SearchQuery.Issue.NONE ? 0xFFFFCC55 : 0xFFFFDD66;
            int x = this.getX(), y = this.getY(), right = x + this.getWidth(), bottom = y + this.getHeight();
            graphics.fill(x, y, right, y + 1, color);
            graphics.fill(x, bottom - 1, right, bottom, color);
        }
        if (this.isMouseOver(mouseX, mouseY) && (nexi.client.library.LibraryConfig.HELP_LEVEL.get() != nexi.client.library.LibraryConfig.HelpLevel.NONE || issue != SearchQuery.Issue.NONE)) {
            graphics.setTooltipForNextFrame(nexi.client.TooltipLines.wrap(this.help(), graphics.guiWidth()), mouseX, mouseY);
        }
    }
}
