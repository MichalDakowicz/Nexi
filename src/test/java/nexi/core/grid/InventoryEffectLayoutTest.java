package nexi.core.grid;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class InventoryEffectLayoutTest {
    @Test void wideEffectsReserveOnlyDrawnBackgroundsAndLeaveNeighboringCellsAvailable() {
        var effects = InventoryEffectLayout.bounds(300, 80, 400, false, List.of(50, 78, 44));
        assertEquals(List.of(89, 117, 83), effects.stream().map(SidebarLayout.Bounds::width).toList());
        assertEquals(List.of(80, 113, 146), effects.stream().map(SidebarLayout.Bounds::y).toList());
        var space = new SidebarSpace(new SidebarLayout(300, 20, 20, 15, 800, 400), effects);
        assertTrue(space.isFree(new SidebarLayout.Bounds(426, 110, 18, 18)));
        assertFalse(space.isFree(new SidebarLayout.Bounds(318, 110, 18, 18)));
    }
    @Test void compactAndCrowdedEffectsMatchNativeStackingAndClipping() {
        var compact = InventoryEffectLayout.bounds(20, 40, 500, true, List.of(200));
        assertEquals(32, compact.getFirst().width());
        var crowded = InventoryEffectLayout.bounds(300, 80, 120, false, List.of(200, 200, 200, 200, 200, 200));
        assertEquals(113, crowded.getFirst().width());
        assertEquals(26, crowded.get(1).y() - crowded.getFirst().y());
        assertTrue(InventoryEffectLayout.bounds(0, 0, 300, false, List.of()).isEmpty());
    }
}
