package nexi.core.recipe;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CheatActionTest {
    @Test void permissionsAreServerOwned() {
        for (boolean creative : new boolean[]{false, true}) for (boolean operator : new boolean[]{false, true}) {
            assertFalse(CheatAction.allowed(CheatAction.Mode.DISABLED, creative, operator));
            assertEquals(creative, CheatAction.allowed(CheatAction.Mode.CREATIVE_ONLY, creative, operator));
            assertEquals(creative || operator, CheatAction.allowed(CheatAction.Mode.ENABLED, creative, operator));
        }
    }
    @Test void rejectInvalidCreationAmounts() {
        assertFalse(CheatAction.validAmount(0, 64)); assertFalse(CheatAction.validAmount(-1, 64));
        assertFalse(CheatAction.validAmount(65, 64)); assertFalse(CheatAction.validAmount(2, 1));
        assertTrue(CheatAction.validAmount(64, 64)); assertTrue(CheatAction.validAmount(1, 1));
        assertFalse(CheatAction.validAmount(Integer.MAX_VALUE, Integer.MAX_VALUE));
    }
}
