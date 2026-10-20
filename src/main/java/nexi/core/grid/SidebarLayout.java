package nexi.core.grid;

import java.util.Optional;

/**
 * Matches EMI's transparent right index: top paging, an 18-pixel item grid and a centered bottom search.
 * The native container determines the available width. Small controls become local cell exclusions instead
 * of extending that container to the screen edge and accidentally hiding the entire index.
 */
public record SidebarLayout(int x, int y, int columns, int rows, int screenWidth, int screenHeight, boolean header) {
    public SidebarLayout(int x, int y, int columns, int rows, int screenWidth, int screenHeight) {
        this(x, y, columns, rows, screenWidth, screenHeight, true);
    }
    public static final int CELL = 18;
    private static final int EDGE = 2;
    private static final int HEADER = 18;

    public static Optional<SidebarLayout> fit(int screenWidth, int screenHeight, int occupiedRight) {
        int available = screenWidth - EDGE - Math.max(EDGE, occupiedRight + EDGE);
        int columns = Math.min(12, available / CELL);
        int rows = (screenHeight - 21 - 4 - EDGE - HEADER) / CELL;
        if (columns < 3 || rows < 1) {
            return Optional.empty();
        }
        return Optional.of(new SidebarLayout(screenWidth - EDGE - columns * CELL, EDGE,
                columns, rows, screenWidth, screenHeight));
    }

    public static Optional<SidebarLayout> fitLeft(int screenWidth, int screenHeight, int occupiedLeft) {
        int columns = Math.min(12, (occupiedLeft - EDGE * 2) / CELL);
        int rows = (screenHeight - 21 - 4 - EDGE - HEADER) / CELL;
        if (columns < 3 || rows < 1) {
            return Optional.empty();
        }
        return Optional.of(new SidebarLayout(EDGE, EDGE, columns, rows, screenWidth, screenHeight));
    }

    public int width() {
        return this.columns * CELL;
    }

    public int height() {
        return this.rows * CELL + (this.header ? HEADER : 0);
    }

    public int gridX() {
        return this.x;
    }

    public int gridY() {
        return this.y + (this.header ? HEADER : 0);
    }

    public int pagerY() {
        return this.y;
    }

    public int searchY() {
        return this.screenHeight - 21;
    }

    public Bounds sidebarBounds() {
        return new Bounds(this.x, this.y, this.width(), this.height());
    }

    public Bounds searchBounds() {
        int searchWidth = Math.min(160, this.screenWidth - EDGE * 2);
        return new Bounds((this.screenWidth - searchWidth) / 2, this.searchY(), searchWidth, 20);
    }

    public Bounds sideSearchBounds() {
        return new Bounds(this.x, this.searchY(), this.width(), 20);
    }

    public int cellAt(double mouseX, double mouseY) {
        if (mouseX < this.gridX() || mouseY < this.gridY()
                || mouseX >= this.gridX() + this.columns * CELL || mouseY >= this.gridY() + this.rows * CELL) {
            return -1;
        }
        return (int) ((mouseY - this.gridY()) / CELL) * this.columns + (int) ((mouseX - this.gridX()) / CELL);
    }

    public record Bounds(int x, int y, int width, int height) {
        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= this.x && mouseX < this.x + this.width
                    && mouseY >= this.y && mouseY < this.y + this.height;
        }

        public boolean intersects(Bounds other) {
            return this.width > 0 && this.height > 0 && other.width > 0 && other.height > 0
                    && this.x < other.x + other.width && this.x + this.width > other.x
                    && this.y < other.y + other.height && this.y + this.height > other.y;
        }
    }
}
