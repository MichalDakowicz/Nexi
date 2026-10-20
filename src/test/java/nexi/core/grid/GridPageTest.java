package nexi.core.grid;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GridPageTest {
    @Test
    void lastPageCannotHitEmptyTilesOrOutsideColumns() {
        var grid = new GridPage(3, 2, 8, 1);
        assertEquals(6, grid.indexAt(0, 0));
        assertEquals(7, grid.indexAt(1, 0));
        assertEquals(-1, grid.indexAt(2, 0));
        assertEquals(-1, grid.indexAt(0, 1));
        assertEquals(-1, grid.indexAt(-1, 0));
        assertEquals(-1, grid.indexAt(3, 0));
        assertEquals(-1, grid.indexAt(0, 2));
    }

    @Test
    void clampsPageAfterFilterOrResizeAndHandlesNoResults() {
        var filtered = new GridPage(6, 4, 3, 12);
        assertEquals(0, filtered.page());
        assertEquals(3, filtered.endIndex());
        var empty = new GridPage(6, 4, 0, -1);
        assertEquals(1, empty.pageCount());
        assertEquals(0, empty.endIndex());
        assertEquals(-1, empty.indexAt(0, 0));
    }

    @Test
    void fullPageHasNoTrailingBlankPage() {
        var grid = new GridPage(3, 2, 12, 2);
        assertEquals(2, grid.pageCount());
        assertEquals(1, grid.page());
        assertEquals(12, grid.endIndex());
    }

    @Test
    void rejectsInvalidDimensionsAndHandlesLargeCatalogBoundaries() {
        assertThrows(IllegalArgumentException.class, () -> new GridPage(0, 1, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new GridPage(1, 1, -1, 0));
        var grid = new GridPage(10, 10, Integer.MAX_VALUE, Integer.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, grid.endIndex());
        assertEquals(-1, grid.indexAt(9, 9));
    }
}
