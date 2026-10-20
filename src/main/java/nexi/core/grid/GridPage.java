package nexi.core.grid;

/** Shares page clamping and tile indexing between drawing and hit testing, including after a resize. */
public record GridPage(int columns, int rows, int itemCount, int page) {
    public GridPage {
        if (columns < 1 || rows < 1 || itemCount < 0) {
            throw new IllegalArgumentException("Positive grid dimensions and nonnegative item count required");
        }
        int capacity = Math.multiplyExact(columns, rows);
        int pages = itemCount == 0 ? 1 : 1 + (itemCount - 1) / capacity;
        page = Math.clamp(page, 0, pages - 1);
    }

    public int capacity() {
        return this.columns * this.rows;
    }

    public int pageCount() {
        return this.itemCount == 0 ? 1 : 1 + (this.itemCount - 1) / this.capacity();
    }

    public int firstIndex() {
        return this.page * this.capacity();
    }

    public int endIndex() {
        return (int) Math.min(this.itemCount, (long) this.firstIndex() + this.capacity());
    }

    public int indexAt(int column, int row) {
        if (column < 0 || column >= this.columns || row < 0 || row >= this.rows) {
            return -1;
        }
        long index = (long) this.firstIndex() + row * this.columns + column;
        return index < this.itemCount ? (int) index : -1;
    }
}
