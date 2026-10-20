package nexi.core.recipe;

/** Maps a recipe's stored cells into a centered display, retaining shaped holes and duplicate ingredients. */
public record RecipeGrid(int columns, int rows, int ingredientCount, boolean shaped) {
    public RecipeGrid {
        if (columns < 1 || rows < 1 || ingredientCount < 0 || ingredientCount > (long) columns * rows) {
            throw new IllegalArgumentException("Invalid recipe dimensions");
        }
    }

    public Cell cell(int index) {
        if (index < 0 || index >= this.ingredientCount) {
            throw new IndexOutOfBoundsException(index);
        }
        int displayColumns = Math.max(3, this.columns);
        int displayRows = Math.max(3, this.rows);
        // EMI centers one-wide/one-high recipes by a whole slot. Two-wide/two-high recipes retain the
        // top-left origin; the previous half-slot offsets did not match its crafting layout.
        int xOffset = this.shaped ? (displayColumns - this.columns) / 2 * 18 : 0;
        int yOffset = this.shaped ? (displayRows - this.rows) / 2 * 18 : 0;
        return new Cell(xOffset + index % this.columns * 18, yOffset + index / this.columns * 18);
    }

    public int width() {
        return Math.max(3, this.columns) * 18;
    }

    public int height() {
        return Math.max(3, this.rows) * 18;
    }

    public record Cell(int x, int y) {}
}
