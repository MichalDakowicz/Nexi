package nexi.core.recipe;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExpandedPageLayoutTest {
    @Test void configuredPageDimensionsPreserveEveryRecipeAcrossPages() {
        var heights = List.of(72, 90, 54, 108, 72);
        var first = RecipePageLayout.fit(800, 600, heights, 0, 320, 400);
        assertEquals(320, first.panel().width());
        assertEquals(400, first.panel().height());
        var seen = new java.util.ArrayList<Integer>();
        for (int page = 0; page < first.pageCount(); page++) {
            var layout = RecipePageLayout.fit(800, 600, heights, page, 320, 400);
            layout.rows().forEach(row -> {
                seen.add(row.index());
                assertTrue(row.y() + heights.get(row.index()) <= layout.panel().y() + layout.panel().height() - 32);
            });
        }
        assertEquals(List.of(0, 1, 2, 3, 4), seen);
    }

    @Test void preferredDimensionsAreConstrainedByViewport() {
        var layout = RecipePageLayout.fit(400, 300, List.of(54), 0, 500, 700);
        assertEquals(376, layout.panel().width());
        assertEquals(228, layout.panel().height());
    }
}
