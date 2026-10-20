package nexi.core.grid;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SidebarLayoutTest {
    @org.junit.jupiter.api.Test
    void leftGridFitsBesideNativePanelAndKeepsWholeCells() {
        var left = SidebarLayout.fitLeft(640, 360, 232).orElseThrow();
        assertEquals(2, left.x());
        assertEquals(12, left.columns());
        assertTrue(left.x() + left.width() <= 230);
        assertEquals(0, left.cellAt(left.gridX(), left.gridY()));
    }

    @org.junit.jupiter.api.Test
    void leftGridHidesWhenThreeColumnsCannotFit() {
        assertTrue(SidebarLayout.fitLeft(320, 240, 57).isEmpty());
        assertEquals(3, SidebarLayout.fitLeft(320, 240, 58).orElseThrow().columns());
    }
    @Test
    void minimumVanillaViewportLeavesThreeColumnsBesideInventory() {
        var layout = SidebarLayout.fit(320, 240, 248).orElseThrow();
        assertEquals(3, layout.columns());
        assertTrue(layout.x() >= 252);
        assertEquals(318, layout.x() + layout.width());
        assertEquals(2, layout.y());
        assertTrue(layout.y() + layout.height() < layout.searchY());
    }

    @Test
    void wideViewportsCapWidthAndKeepSidebarAtRightEdge() {
        var layout = SidebarLayout.fit(960, 540, 568).orElseThrow();
        assertEquals(12, layout.columns());
        assertEquals(958, layout.x() + layout.width());
        assertEquals(2, layout.pagerY());
        assertEquals(480, layout.searchBounds().x() + layout.searchBounds().width() / 2);
        assertEquals(519, layout.searchY());
    }

    @Test
    void hidesWhenContainerOrRecipeBookLeavesTooLittleSpace() {
        assertTrue(SidebarLayout.fit(320, 240, 282).isEmpty());
        assertTrue(SidebarLayout.fit(320, 40, 248).isEmpty());
        assertTrue(SidebarLayout.fit(320, 240, 400).isEmpty());
    }

    @Test
    void gridUsesHalfOpenBoundsAndCannotHitHeaderOrBottomSearch() {
        var layout = SidebarLayout.fit(320, 240, 248).orElseThrow();
        assertTrue(layout.sidebarBounds().contains(layout.x(), layout.y()));
        assertFalse(layout.sidebarBounds().contains(layout.x() + layout.width(), layout.y()));
        assertFalse(layout.sidebarBounds().contains(layout.x(), layout.y() + layout.height()));
        assertEquals(0, layout.cellAt(layout.gridX(), layout.gridY()));
        assertEquals(-1, layout.cellAt(layout.gridX() - 0.1, layout.gridY()));
        assertEquals(-1, layout.cellAt(layout.gridX(), layout.gridY() - 0.1));
        assertEquals(-1, layout.cellAt(layout.gridX(), layout.pagerY()));
        assertEquals(-1, layout.cellAt(layout.gridX(), layout.searchY()));
        assertEquals(-1, layout.cellAt(layout.gridX() + layout.columns() * SidebarLayout.CELL, layout.gridY()));
    }

    @Test
    void partialLastPageDoesNotExposeAnEmptySidebarTile() {
        var layout = SidebarLayout.fit(320, 240, 248).orElseThrow();
        var space = new SidebarSpace(layout, java.util.List.of());
        var page = new GridPage(space.capacity(), 1, space.capacity() + 1, 1);
        assertEquals(space.capacity(), space.itemAt(page, layout.gridX(), layout.gridY()));
        assertEquals(-1, space.itemAt(page, layout.gridX() + SidebarLayout.CELL, layout.gridY()));
    }
}
