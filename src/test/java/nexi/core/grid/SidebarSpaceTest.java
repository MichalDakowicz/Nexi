package nexi.core.grid;

import java.util.HashSet;
import java.util.List;
import nexi.core.grid.SidebarLayout.Bounds;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SidebarSpaceTest {
    @Test
    void detachedVirtualTerminalPaneOwnsPressesAcrossBothSidebarGrids() {
        var left = SidebarLayout.fitLeft(1000, 480, 412).orElseThrow();
        var right = SidebarLayout.fit(1000, 480, 588).orElseThrow();
        // A backpack's custom-drawn item column has no native Slot or AbstractWidget. Reserve its complete
        // window: both an occupied virtual cell and empty deposit space must bypass NEXI hit ownership.
        var pane = new Bounds(left.gridX() + 18, 30, left.width() - 36, 280);
        var rail = new Bounds(right.gridX() + 18, 36, 36, 54);
        var leftSpace = new SidebarSpace(left, List.of(pane, rail), false);
        var rightSpace = new SidebarSpace(right, List.of(pane, rail));
        assertFalse(leftSpace.contains(pane.x() + 8, pane.y() + 8));
        assertFalse(leftSpace.contains(pane.x() + 8, pane.y() + 180));
        assertFalse(rightSpace.contains(rail.x() + 8, rail.y() + 8));
        assertEquals(-1, leftSpace.itemAt(new GridPage(leftSpace.capacity(), 1, 1000, 0), pane.x() + 8, pane.y() + 8));
        assertTrue(leftSpace.capacity() > 0);
        assertTrue(rightSpace.capacity() > 0);
        var closed = new SidebarSpace(left, List.of(), false);
        assertTrue(closed.contains(pane.x() + 8, pane.y() + 8));
        assertTrue(closed.capacity() > leftSpace.capacity());
    }

    @org.junit.jupiter.api.Test
    void leftGridDoesNotCaptureTheRightIndexSearch() {
        var layout = SidebarLayout.fitLeft(640, 360, 232).orElseThrow();
        var space = new SidebarSpace(layout, java.util.List.of(), false);
        assertTrue(space.contains(layout.gridX() + 1, layout.gridY() + 1));
        assertFalse(space.contains(320, layout.searchY() + 2));
        assertEquals(0, space.searchBounds().width());
    }
    @Test
    void rightCornerButtonExcludesLocalCellsInsteadOfHidingWholeInventoryIndex() {
        var layout = SidebarLayout.fit(640, 360, 408).orElseThrow();
        var cornerButton = new Bounds(620, 2, 18, 20);
        var space = new SidebarSpace(layout, List.of(cornerButton));
        assertTrue(space.capacity() > layout.columns() * (layout.rows() - 1));
        assertFalse(space.contains(625, 10));
        assertTrue(space.contains(layout.gridX() + 1, layout.gridY() + 1));
        assertEquals(layout.columns(), space.physicalCell(layout.columns() - 1));
    }

    @Test
    void excludedCellsCannotLoseItemsBetweenPagesOrDisagreeWithHitTesting() {
        var layout = SidebarLayout.fit(640, 360, 408).orElseThrow();
        var exclusion = new Bounds(layout.gridX() + 18, layout.gridY() + 18, 20, 40);
        var space = new SidebarSpace(layout, List.of(exclusion));
        int count = space.capacity() * 2 + 3;
        var seen = new HashSet<Integer>();
        int pages = new GridPage(space.capacity(), 1, count, 0).pageCount();
        for (int number = 0; number < pages; number++) {
            var page = new GridPage(space.capacity(), 1, count, number);
            for (int item = page.firstIndex(); item < page.endIndex(); item++) {
                int cell = space.physicalCell(item - page.firstIndex());
                double x = layout.gridX() + cell % layout.columns() * SidebarLayout.CELL + 1;
                double y = layout.gridY() + cell / layout.columns() * SidebarLayout.CELL + 1;
                assertFalse(exclusion.contains(x, y));
                assertEquals(item, space.itemAt(page, x, y));
                assertTrue(seen.add(item));
            }
            assertEquals(-1, space.itemAt(page, exclusion.x() + 1, exclusion.y() + 1));
        }
        assertEquals(count, seen.size());
        assertTrue(seen.contains(count - 1));
    }

    @Test
    void centeredSearchAndRightGridDoNotCaptureInventoryBetweenThem() {
        var layout = SidebarLayout.fit(640, 360, 408).orElseThrow();
        var space = new SidebarSpace(layout, List.of());
        assertEquals(240, space.searchBounds().x());
        assertTrue(space.contains(320, 345));
        assertFalse(space.contains(320, 180));
        assertFalse(space.contains(410, 345));
        assertTrue(space.contains(layout.x() + 1, layout.y() + 1));
    }

    @Test
    void searchFallsBackToBottomRightIfCenteredBarOverlapsNativeContainer() {
        var layout = SidebarLayout.fit(320, 240, 248).orElseThrow();
        var container = new Bounds(72, 9, 176, 222);
        var space = new SidebarSpace(layout, List.of(container));
        assertEquals(layout.x(), space.searchBounds().x());
        assertFalse(space.contains(160, 222));
        assertTrue(space.contains(layout.x() + 1, 222));
    }

    @Test
    void fullyCoveredSearchAreasAreNotClickableButDoNotHideGrid() {
        var layout = SidebarLayout.fit(640, 360, 408).orElseThrow();
        var space = new SidebarSpace(layout, List.of(new Bounds(0, layout.searchY(), 640, 20)));
        assertEquals(0, space.searchBounds().width());
        assertFalse(space.contains(320, 345));
        assertEquals(layout.columns() * layout.rows(), space.capacity());
    }

    @Test
    void nativeSlotAtGridEdgeKeepsItsInputAndOnlyRemovesIntersectingCells() {
        var layout = SidebarLayout.fit(640, 360, 408).orElseThrow();
        var slot = new Bounds(layout.gridX() - 1, layout.gridY() + 17, 18, 18);
        var space = new SidebarSpace(layout, List.of(slot));
        var page = new GridPage(space.capacity(), 1, 1000, 0);
        assertFalse(space.contains(slot.x() + 8, slot.y() + 8));
        assertEquals(-1, space.itemAt(page, slot.x() + 8, slot.y() + 8));
        assertTrue(space.capacity() >= layout.columns() * layout.rows() - 2);
    }

    @Test
    void fullyExcludedGridHasNoPageTargets() {
        var layout = SidebarLayout.fit(640, 360, 408).orElseThrow();
        var space = new SidebarSpace(layout, List.of(layout.sidebarBounds()));
        assertEquals(0, space.capacity());
        assertEquals(-1, space.itemAt(new GridPage(1, 1, 0, 0), layout.gridX(), layout.gridY()));
    }

    @Test
    void touchingRectangleEdgesDoNotExcludeNeighbors() {
        var layout = SidebarLayout.fit(640, 360, 408).orElseThrow();
        var space = new SidebarSpace(layout,
                List.of(new Bounds(layout.x() - 18, layout.gridY(), 18, 18)));
        assertEquals(layout.columns() * layout.rows(), space.capacity());
    }
}
