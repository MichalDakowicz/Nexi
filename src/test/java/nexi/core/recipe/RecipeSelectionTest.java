package nexi.core.recipe;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecipeSelectionTest {
    record Choice(String recipe, String input, String output) {}

    private static int select(List<Choice> choices, String recipe, String input) {
        return RecipeSelection.find(choices, recipe, choice -> Optional.ofNullable(choice.recipe()),
                choice -> choice.input().equals(input));
    }

    @Test
    void sameOutputDoesNotSelectDifferentRecipe() {
        var choices = List.of(new Choice("cut:first", "stone", "slab"), new Choice("cut:exact", "stone", "slab"));
        assertEquals(1, select(choices, "cut:exact", "stone"));
    }

    @Test
    void inputChangeUsesCurrentFilteredOrdering() {
        var slab = new Choice("cut:slab", "stone", "slab");
        var stairs = new Choice("cut:stairs", "stone", "stairs");
        assertEquals(1, select(List.of(slab, stairs), "cut:stairs", "stone"));
        assertEquals(0, select(List.of(stairs), "cut:stairs", "stone"));
        assertEquals(-1, select(List.of(slab), "cut:stairs", "stone"));
    }

    @Test
    void matchingIdStillRequiresCurrentComponentPredicate() {
        assertEquals(-1, select(List.of(new Choice("cut:exact", "stone:polished", "slab")), "cut:exact", "stone:raw"));
    }

    @Test
    void unavailableIdentityAndEmptyChoicesReject() {
        assertEquals(-1, select(List.of(new Choice(null, "stone", "slab")), "cut:exact", "stone"));
        assertEquals(-1, select(List.of(), "cut:exact", "stone"));
    }
}
