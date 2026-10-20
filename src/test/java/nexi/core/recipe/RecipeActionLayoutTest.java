package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import nexi.core.grid.SidebarLayout.Bounds;
import org.junit.jupiter.api.Test;

class RecipeActionLayoutTest {
    @Test void actionsStayInsideRecipeWidthForWideAndNarrowPages() {
        for (int screen : List.of(200, 320, 640)) for (int width : List.of(76, 112, 144)) {
            var page = RecipePageLayout.fit(screen, 240, List.of(54), 0, width + 32, 256);
            var bounds = new Bounds(page.panel().x() + (page.panel().width() - width) / 2, page.rows().getFirst().y(), width, 38);
            var actions = RecipeActionLayout.below(bounds);
            var buttons = List.of(actions.screenshot(), actions.favorite(), actions.tree(), actions.fill());
            for (var button : buttons) {
                assertTrue(button.x() >= bounds.x());
                assertTrue(button.x() + button.width() <= bounds.x() + width);
                assertTrue(button.y() >= bounds.y() + bounds.height());
                assertTrue(button.y() + button.height() <= page.panel().y() + page.panel().height() - 32);
                assertFalse(button.intersects(new Bounds(bounds.x() - 4, bounds.y() - 4, bounds.width() + 8, bounds.height() + 8)), "Recipe screenshot must exclude footer controls");
            }
            for (int i = 0; i < buttons.size(); i++) for (int j = i + 1; j < buttons.size(); j++) assertFalse(buttons.get(i).intersects(buttons.get(j)));
        }
    }
}
