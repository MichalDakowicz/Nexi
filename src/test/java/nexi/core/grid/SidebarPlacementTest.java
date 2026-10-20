package nexi.core.grid;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.grid.SidebarPlacement.*;

class SidebarPlacementTest {
    @Test void everySideAndAlignmentStaysInsideViewportAndOutsideContainer() {
        var occupied = new Bounds(200, 160, 176, 120);
        for (Side side : Side.values()) for (Align horizontal : Align.values()) for (Align vertical : Align.values()) {
            var result = SidebarPlacement.fit(800, 600, occupied, side, 12, 64, 2, horizontal, vertical, true);
            if (side == Side.HIDDEN) { assertTrue(result.isEmpty()); continue; }
            var layout = result.orElseThrow();
            assertFalse(layout.sidebarBounds().intersects(occupied));
            assertTrue(layout.x() >= 2 && layout.y() >= 2);
            assertTrue(layout.x() + layout.width() <= 798);
            assertTrue(layout.y() + layout.height() <= 573);
            for (int cell = 0; cell < layout.columns() * layout.rows(); cell++) assertEquals(cell,
                    layout.cellAt(layout.gridX() + cell % layout.columns() * 18 + 9, layout.gridY() + cell / layout.columns() * 18 + 9));
        }
    }
    @Test void hiddenHeadersGiveGridTheirSpaceAndTinyViewportsRefuse() {
        var layout = SidebarPlacement.fit(400, 300, new Bounds(100, 80, 176, 120), Side.LEFT, 4, 12, 2, Align.START, Align.START, false).orElseThrow();
        assertEquals(layout.y(), layout.gridY()); assertEquals(layout.rows() * 18, layout.height());
        assertTrue(SidebarPlacement.fit(30, 30, new Bounds(0, 0, 30, 30), Side.TOP, 12, 64, 2, Align.START, Align.START, true).isEmpty());
    }
}
