package nexi.core.grid;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import nexi.core.grid.SidebarLayout.Bounds;

/**
 * Maps logical page positions to unobstructed physical cells. Simply skipping drawing an obstructed cell
 * would permanently hide the result at that position and make paging disagree with hit testing.
 */
public final class SidebarSpace {
    private final SidebarLayout layout;
    private final List<Bounds> exclusions;
    private final List<Integer> cells;
    private final int[] logicalByCell;
    private final Bounds searchBounds;

    public SidebarSpace(SidebarLayout layout, List<Bounds> exclusions) {
        this(layout, exclusions, true);
    }

    public SidebarSpace(SidebarLayout layout, List<Bounds> exclusions, boolean includeSearch) {
        this.layout = layout;
        this.exclusions = List.copyOf(exclusions);
        this.logicalByCell = new int[layout.columns() * layout.rows()];
        Arrays.fill(this.logicalByCell, -1);
        List<Integer> cells = new ArrayList<>();
        for (int cell = 0; cell < this.logicalByCell.length; cell++) {
            Bounds bounds = new Bounds(layout.gridX() + cell % layout.columns() * SidebarLayout.CELL,
                    layout.gridY() + cell / layout.columns() * SidebarLayout.CELL, SidebarLayout.CELL, SidebarLayout.CELL);
            if (this.isFree(bounds)) {
                this.logicalByCell[cell] = cells.size();
                cells.add(cell);
            }
        }
        this.cells = List.copyOf(cells);
        this.searchBounds = !includeSearch ? new Bounds(0, 0, 0, 0)
                : this.isFree(layout.searchBounds()) ? layout.searchBounds()
                : this.isFree(layout.sideSearchBounds()) ? layout.sideSearchBounds() : new Bounds(0, 0, 0, 0);
    }

    public int capacity() {
        return this.cells.size();
    }

    public List<Bounds> exclusions() {
        return this.exclusions;
    }

    public Bounds searchBounds() {
        return this.searchBounds;
    }

    public int physicalCell(int ordinal) {
        return this.cells.get(ordinal);
    }

    public boolean isFree(Bounds bounds) {
        return this.exclusions.stream().noneMatch(bounds::intersects);
    }

    public boolean contains(double mouseX, double mouseY) {
        return (this.layout.sidebarBounds().contains(mouseX, mouseY) || this.searchBounds.contains(mouseX, mouseY))
                && this.exclusions.stream().noneMatch(bounds -> bounds.contains(mouseX, mouseY));
    }

    public int itemAt(GridPage page, double mouseX, double mouseY) {
        int cell = this.layout.cellAt(mouseX, mouseY);
        return cell < 0 || this.logicalByCell[cell] < 0 ? -1 : page.indexAt(this.logicalByCell[cell], 0);
    }
}
