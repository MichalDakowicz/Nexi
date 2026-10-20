package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecipePageLayoutTest {
    @Test
    void compactCraftingPagesKeepEveryRecipeInOrder() {
        List<Integer> heights = List.of(54, 54, 54, 54, 54, 54, 54);
        List<Integer> visited = new ArrayList<>();
        var first = RecipePageLayout.fit(640, 360, heights, 0);
        for (int page = 0; page < first.pageCount(); page++) {
            var layout = RecipePageLayout.fit(640, 360, heights, page);
            layout.rows().forEach(row -> visited.add(row.index()));
            assertEquals(layout.panel().y() + 37, layout.rows().getFirst().y());
        }
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6), visited);
        assertEquals(3, first.rows().size());
    }

    @Test
    void shortRecipesUseTheirActualHeightAndTenPixelGap() {
        var layout = RecipePageLayout.fit(640, 360, List.of(18, 18, 18, 18, 18, 18, 18), 0);
        assertEquals(7, layout.rows().size());
        assertEquals(28, layout.rows().get(1).y() - layout.rows().getFirst().y());
        assertTrue(layout.rows().getLast().y() + 18 <= layout.panel().y() + layout.panel().height() - 32);
    }

    @Test
    void mixedHeightsBreakBeforeAnOverflowingRecipe() {
        var first = RecipePageLayout.fit(640, 360, List.of(54, 18, 38, 54), 0);
        assertEquals(List.of(0, 1, 2), first.rows().stream().map(RecipePageLayout.Row::index).toList());
        assertEquals(64, first.rows().get(1).y() - first.rows().getFirst().y());
        assertEquals(28, first.rows().get(2).y() - first.rows().get(1).y());
        assertEquals(3, RecipePageLayout.fit(640, 360, List.of(54, 18, 38, 54), 1).rows().getFirst().index());
    }

    @Test
    void resizeAndFilterClampPageWithoutOverlappingWorkstations() {
        var layout = RecipePageLayout.fit(320, 240, List.of(54, 54), 12);
        assertEquals(1, layout.page());
        assertEquals(1, layout.rows().size());
        assertTrue(layout.rows().getFirst().y() + 54 < layout.panel().y() + layout.panel().height() - 28);
        assertTrue(layout.tab(0, true).y() >= 0);
    }

    @Test
    void emptyLookupHasOneEmptyPageAndUsableHeader() {
        var layout = RecipePageLayout.fit(640, 360, List.of(), 12);
        assertEquals(0, layout.page());
        assertEquals(1, layout.pageCount());
        assertTrue(layout.rows().isEmpty());
        assertFalse(layout.categoryName().intersects(layout.nextPage()));
    }

    @Test
    void selectedTabsExtendUpwardWithoutMovingTheirHitRegionsIntoHeader() {
        var layout = RecipePageLayout.fit(640, 360, List.of(54), 0);
        var inactive = layout.tab(0, false);
        var active = layout.tab(0, true);
        assertEquals(inactive.y() - 2, active.y());
        assertEquals(inactive.y() + inactive.height(), active.y() + active.height());
        assertTrue(active.contains(active.x() + 4, active.y() + 4));
        assertFalse(active.intersects(layout.categoryName()));
        assertFalse(layout.tab(layout.tabCapacity() - 1, false).intersects(layout.nextTabs()));
    }

    @Test
    void oversizedAndInvalidRecipesAreRejectedRatherThanCoveringControls() {
        assertThrows(IllegalArgumentException.class, () -> RecipePageLayout.fit(640, 360, List.of(0), 0));
        assertThrows(IllegalArgumentException.class, () -> RecipePageLayout.fit(640, 360, List.of(500), 0));
    }

    @Test
    void historyButtonsFitViewportAndAvoidNativePageControls() {
        for (int width : List.of(80, 200, 320, 641)) {
            var layout = RecipePageLayout.fit(width, 240, List.of(54), 0);
            assertTrue(layout.back().x() >= 0);
            assertTrue(layout.forward().x() + layout.forward().width() <= width);
            assertFalse(layout.back().intersects(layout.previousCategory()));
            assertFalse(layout.forward().intersects(layout.nextCategory()));
            assertFalse(layout.back().intersects(layout.forward()));
        }
    }
}
