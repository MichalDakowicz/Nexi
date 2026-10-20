package nexi.core.recipe;

import java.util.ArrayList;
import java.util.List;
import nexi.core.grid.SidebarLayout.Bounds;

/** EMI's default page dimensions and compact recipe packing, shared by rendering and hit testing. */
public record RecipePageLayout(Bounds panel, int page, int pageCount, List<Row> rows) {
    public RecipePageLayout {
        rows = List.copyOf(rows);
    }

    public static RecipePageLayout fit(int screenWidth, int screenHeight, List<Integer> heights, int requestedPage) {
        return fit(screenWidth, screenHeight, heights, requestedPage, 176, 256);
    }

    public static RecipePageLayout fit(int screenWidth, int screenHeight, List<Integer> heights, int requestedPage,
            int preferredWidth, int preferredHeight) {
        return fit(screenWidth, screenHeight, heights, requestedPage, preferredWidth, preferredHeight, false);
    }
    public static RecipePageLayout fit(int screenWidth, int screenHeight, List<Integer> heights, int requestedPage,
            int preferredWidth, int preferredHeight, boolean stationsAbove) {
        int width = Math.min(Math.max(56, preferredWidth), Math.max(56, screenWidth - 24));
        int height = Math.min(Math.max(123, preferredHeight), Math.max(123, screenHeight - 72));
        Bounds panel = new Bounds((screenWidth - width) / 2, (screenHeight - height) / 2 + 1, width, height);
        int space = height - 69;
        List<List<Row>> pages = new ArrayList<>();
        List<Row> current = new ArrayList<>();
        int offset = 0;
        for (int index = 0; index < heights.size(); index++) {
            int recipeHeight = heights.get(index);
            if (recipeHeight < 1 || recipeHeight > space) {
                throw new IllegalArgumentException("Recipe does not fit the page");
            }
            if (!current.isEmpty() && offset + recipeHeight > space) {
                pages.add(List.copyOf(current));
                current.clear();
                offset = 0;
            }
            current.add(new Row(index, panel.y() + (stationsAbove ? 65 : 37) + offset));
            offset += recipeHeight + 10;
        }
        if (!current.isEmpty() || pages.isEmpty()) {
            pages.add(List.copyOf(current));
        }
        int page = Math.clamp(requestedPage, 0, pages.size() - 1);
        return new RecipePageLayout(panel, page, pages.size(), pages.get(page));
    }

    public int tabCapacity() {
        return Math.max(1, (this.panel.width() - 32) / 24);
    }

    public Bounds tab(int visibleIndex, boolean selected) {
        int extra = (this.panel.width() - 32) % 24 / 2;
        return new Bounds(this.panel.x() + extra + 16 + visibleIndex * 24,
                this.panel.y() - 24 - (selected ? 2 : 0), 24, 27 + (selected ? 2 : 0));
    }

    public Bounds previousCategory() { return new Bounds(this.panel.x() + 5, this.panel.y() + 5, 12, 12); }
    public Bounds nextCategory() { return new Bounds(this.panel.x() + this.panel.width() - 17, this.panel.y() + 5, 12, 12); }
    public Bounds previousPage() { return new Bounds(this.panel.x() + 5, this.panel.y() + 19, 12, 12); }
    public Bounds nextPage() { return new Bounds(this.panel.x() + this.panel.width() - 17, this.panel.y() + 19, 12, 12); }
    public Bounds categoryName() { return new Bounds(this.panel.x() + 19, this.panel.y() + 5, this.panel.width() - 38, 12); }
    public Bounds back() { return new Bounds(Math.max(0, this.panel.x() - 16), this.panel.y() + 5, 12, 12); }
    public Bounds forward() {
        int rightEdge = this.panel.x() * 2 + this.panel.width();
        return new Bounds(Math.max(0, Math.min(this.panel.x() + this.panel.width() + 4, rightEdge - 12)),
                this.panel.y() + 5, 12, 12);
    }
    public Bounds previousTabs() { return new Bounds(this.panel.x() + 2, this.panel.y() - 18, 12, 12); }
    public Bounds nextTabs() { return new Bounds(this.panel.x() + this.panel.width() - 14, this.panel.y() - 18, 12, 12); }

    public record Row(int index, int y) {}
}
