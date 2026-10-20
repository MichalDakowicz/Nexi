package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;

import nexi.core.recipe.CraftingTakePlan.Destination;
import org.junit.jupiter.api.Test;

class CraftingGestureTest {
    @Test void plainAndFillModifiersDoNotBecomeCrafts() {
        for (boolean shift : new boolean[]{false, true}) for (boolean control : new boolean[]{false, true}) {
            assertNull(CraftingGesture.mouse(0, false, shift, control, true));
        }
        assertNull(CraftingGesture.mouse(2, true, true, false, true));
        assertNull(CraftingGesture.mouse(0, true, true, false, false));
    }

    @Test void explicitAltSelectsDestinationAndCtrlWinsOverShift() {
        assertEquals(new CraftingGesture(Destination.INVENTORY, false), CraftingGesture.mouse(0, true, false, false, true));
        assertEquals(new CraftingGesture(Destination.CURSOR, true), CraftingGesture.mouse(1, true, true, false, true));
        assertEquals(new CraftingGesture(Destination.CURSOR, false), CraftingGesture.mouse(1, true, true, true, true));
    }
}
