package nexi.core.recipe;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecipeIndexTest {
    @Test void keepsSourceOrderAndDeduplicatesKeysAndFallback() {
        var index = new RecipeIndex<String, String>(List.of("first", "second", "third"),
                recipe -> recipe.equals("second") ? List.of("b") : List.of("a", "a"), recipe -> recipe.equals("first"));
        assertEquals(List.of("first", "third"), index.find("a", recipe -> true));
        assertEquals(List.of("first", "second"), index.find("b", recipe -> true));
        assertEquals(List.of("first"), index.find("unknown", recipe -> true));
    }

    @Test void exactComponentPredicateStillRunsAndUnrelatedRecipesDoNot() {
        var visited = new java.util.ArrayList<String>();
        var index = new RecipeIndex<String, String>(List.of("plain", "enchanted", "other"),
                recipe -> List.of(recipe.equals("other") ? "stone" : "book"), recipe -> false);
        assertEquals(List.of("enchanted"), index.find("book", recipe -> {
            visited.add(recipe);
            return recipe.equals("enchanted");
        }));
        assertEquals(List.of("plain", "enchanted"), visited);
    }
}
