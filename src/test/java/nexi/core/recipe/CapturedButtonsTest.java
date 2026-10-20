package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class CapturedButtonsTest {
    @Test
    void releaseRemainsOwnedWhenBackClickClosedModal() {
        var buttons = new CapturedButtons();
        buttons.press(0);
        // No modal-open flag is involved: its final release still belongs to the original press.
        assertTrue(buttons.release(0));
        assertFalse(buttons.release(0));
    }

    @Test
    void unrelatedReleaseCannotClearOtherCapturedPress() {
        var buttons = new CapturedButtons();
        buttons.press(0);
        buttons.press(1);
        assertFalse(buttons.release(2));
        assertTrue(buttons.release(0));
        assertTrue(buttons.any());
        assertTrue(buttons.release(1));
        assertFalse(buttons.any());
    }

    @Test
    void screenCloseReleasesAllOwnership() {
        var buttons = new CapturedButtons();
        buttons.press(0);
        buttons.clear();
        assertFalse(buttons.any());
        assertFalse(buttons.release(0));
    }
}
