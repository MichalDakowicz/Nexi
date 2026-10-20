package nexi.core.library;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class FavoriteGestureTest {
    @Test
    void clickJitterStillOpensLookup() {
        var gesture = new FavoriteGesture(10, 20);
        gesture.move(12, 21);
        assertFalse(gesture.dragging());
        assertEquals(FavoriteGesture.Result.CLICK, gesture.release(12, 21));
    }

    @Test
    void thresholdUsesGuiDistanceAndReleaseCatchesMissingMotionEvent() {
        assertEquals(FavoriteGesture.Result.DROP, new FavoriteGesture(0, 0).release(3, 4));
        assertEquals(FavoriteGesture.Result.CLICK, new FavoriteGesture(0, 0).release(3, 3));
        assertEquals(FavoriteGesture.Result.DROP, new FavoriteGesture(0, 0).release(-5, 0));
    }

    @Test
    void returningToOriginAfterDragDoesNotBecomeClick() {
        var gesture = new FavoriteGesture(10, 20);
        gesture.move(90, 30);
        gesture.move(10, 20);
        assertTrue(gesture.dragging());
        assertEquals(FavoriteGesture.Result.DROP, gesture.release(10, 20));
    }

    @Test
    void escapeOrInvalidationNeverBecomesDropOrClickAfterMoreMotion() {
        var gesture = new FavoriteGesture(0, 0);
        gesture.move(10, 0);
        gesture.cancel();
        gesture.move(20, 0);
        assertFalse(gesture.dragging());
        assertEquals(FavoriteGesture.Result.CANCEL, gesture.release(40, 40));
    }

    @Test
    void canceledPendingPressCannotOpenLookup() {
        var gesture = new FavoriteGesture(0, 0);
        gesture.cancel();
        assertEquals(FavoriteGesture.Result.CANCEL, gesture.release(0, 0));
    }
}
