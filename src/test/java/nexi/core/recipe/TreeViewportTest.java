package nexi.core.recipe;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TreeViewportTest {
    @Test
    void zoomKeepsCursorOverSameWorldPoint() {
        var camera = new TreeViewport();
        camera.reset(17, -40);
        double x = camera.worldX(143), y = camera.worldY(27);
        camera.zoom(3, 143, 27);
        assertEquals(x, camera.worldX(143), 1e-9);
        assertEquals(y, camera.worldY(27), 1e-9);
        assertEquals(143, camera.screenX(x), 1e-9);
        assertEquals(27, camera.screenY(y), 1e-9);
    }

    @Test
    void panUsesScreenPixelsAtEveryZoomAndResetRestoresCamera() {
        var camera = new TreeViewport();
        camera.zoom(5, 0, 0);
        double before = camera.screenX(24);
        camera.pan(11, -9);
        assertEquals(before + 11, camera.screenX(24), 1e-9);
        assertEquals(-9, camera.screenY(0), 1e-9);
        camera.reset(20, 30);
        assertEquals(1, camera.zoom());
        assertEquals(44, camera.screenX(24));
        assertEquals(30, camera.screenY(0));
    }

    @Test
    void clampsZoomAndIgnoresNonfiniteEvents() {
        var camera = new TreeViewport();
        camera.zoom(100, 9, 11);
        assertEquals(2.5, camera.zoom());
        camera.zoom(-100, 9, 11);
        assertEquals(0.4, camera.zoom());
        double x = camera.x(), y = camera.y();
        camera.zoom(Double.NaN, 0, 0);
        camera.pan(Double.POSITIVE_INFINITY, 1);
        assertEquals(x, camera.x());
        assertEquals(y, camera.y());
        assertThrows(IllegalArgumentException.class, () -> camera.reset(Double.NaN, 0));
    }

    @Test void fitCentersAllVisibleNodesAndKeepsTheirBoundsInsideViewport() {
        var camera = new TreeViewport();
        camera.fit(-100, 0, 100, 200, 240, 240);
        assertEquals(120, camera.screenX(0), 1e-9);
        assertEquals(120, camera.screenY(100), 1e-9);
        assertTrue(camera.screenX(-100) >= 0);
        assertTrue(camera.screenX(100) <= 240);
        assertTrue(camera.screenY(200) <= 240);
    }

    @Test void fitIgnoresInvalidBoundsAndRetainsZoomLimitsForHugeTrees() {
        var camera = new TreeViewport();
        camera.reset(7, 9);
        camera.fit(0, 0, 0, 100, 200, 200);
        assertEquals(7, camera.x());
        camera.fit(0, 0, 10_000, 10_000, 100, 100);
        assertEquals(0.4, camera.zoom());
        camera.fit(0, 0, 1, 1, 1_000, 1_000);
        assertEquals(2.5, camera.zoom());
    }
}
