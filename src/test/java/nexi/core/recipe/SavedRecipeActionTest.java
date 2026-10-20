package nexi.core.recipe;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SavedRecipeActionTest {
    @Test
    void modifiedLeftClicksChooseQuantityAndControlWinsCombinedModifiers() {
        assertEquals(SavedRecipeAction.MAXIMUM, SavedRecipeAction.of(0, true, false, true));
        assertEquals(SavedRecipeAction.ONE, SavedRecipeAction.of(0, false, true, true));
        assertEquals(SavedRecipeAction.ONE, SavedRecipeAction.of(0, true, true, true));
        assertEquals(64, SavedRecipeAction.MAXIMUM.sets());
        assertEquals(1, SavedRecipeAction.ONE.sets());
    }

    @Test
    void ordinaryClicksAndItemOnlyBookmarksKeepLookup() {
        assertEquals(SavedRecipeAction.LOOKUP, SavedRecipeAction.of(0, false, false, true));
        assertEquals(SavedRecipeAction.LOOKUP, SavedRecipeAction.of(1, true, true, true));
        assertEquals(SavedRecipeAction.LOOKUP, SavedRecipeAction.of(0, true, false, false));
        assertEquals(SavedRecipeAction.LOOKUP, SavedRecipeAction.of(0, false, true, false));
    }
}
