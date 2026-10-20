package nexi.core.recipe;

import java.util.List;
import java.util.function.Predicate;
import nexi.core.recipe.IngredientAllocation.Supply;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NetworkFillPlanTest {
    @Test
    void tagChoiceUsesCombinedLocalAndNetworkCountsInsteadOfFirstRow() {
        var result = NetworkFillPlan.choose("", 1, List.of(0), List.<Predicate<String>>of(item -> true),
                List.of(new Supply<>("oak", 10), new Supply<>("birch", 7), new Supply<>("birch", 7)));
        assertEquals("birch", result.grid().getFirst());
    }

    @Test
    void maximumUsesRawAbundanceWhenCompleteBatchCountsTie() {
        var result = NetworkFillPlan.maximum("", 1, List.of(0), List.<Predicate<String>>of(item -> true),
                List.of(new Supply<>("oak", 65), new Supply<>("birch", 127)), item -> 64);
        assertEquals("birch", result.grid().getFirst());
    }

    @Test
    void maximumSelectsAbundantExactVariantAndPreservesScarceSpecificInput() {
        var plan = NetworkFillPlan.maximum("", 3, List.of(0, 1),
                List.<Predicate<String>>of(item -> item.equals("oak") || item.equals("birch"), "oak"::equals),
                List.of(new Supply<>("oak", 64), new Supply<>("birch", 64)), item -> 64);
        assertTrue(plan.complete());
        assertEquals("birch", plan.grid().get(0));
        assertEquals("oak", plan.grid().get(1));
    }

    @Test
    void narrowShapedPatternsUsePhysicalTerminalRowsWithHoles() {
        var plan = NetworkFillPlan.choose("", 1, List.of(0, -1, 1),
                List.<Predicate<String>>of("iron"::equals, "stick"::equals),
                List.of(new Supply<>("iron", 1), new Supply<>("stick", 1)));
        assertTrue(plan.complete());
        assertEquals(List.of("iron", "", "", "", "", "", "stick", "", ""), plan.grid());
    }

    @Test
    void twoByTwoShapeDoesNotBecomeFourInputsInOneRow() {
        var plan = NetworkFillPlan.choose("", 2, List.of(0, 1, 2, 3),
                List.<Predicate<String>>of("plank"::equals, "plank"::equals, "plank"::equals, "plank"::equals),
                List.of(new Supply<>("plank", 4)));
        assertTrue(plan.complete());
        assertEquals(List.of("plank", "plank", "", "plank", "plank", "", "", "", ""), plan.grid());
    }

    @Test
    void shapelessUsesRowMajorPhysicalGridWithoutViewerCentering() {
        var plan = NetworkFillPlan.choose("", 3, List.of(0, 1, 2, 3, 4),
                java.util.Collections.nCopies(5, (Predicate<String>) "iron"::equals), List.of(new Supply<>("iron", 5)));
        assertTrue(plan.complete());
        assertEquals(List.of("iron", "iron", "iron", "iron", "iron", "", "", "", ""), plan.grid());
    }

    @Test
    void overlappingInputsAndExactComponentsUseOneSharedBudget() {
        var plan = NetworkFillPlan.choose("", 3, List.of(0, 1),
                List.<Predicate<String>>of(item -> item.startsWith("book:"), "book:mending"::equals),
                List.of(new Supply<>("book:mending", 1), new Supply<>("book:sharpness", 1)));
        assertTrue(plan.complete());
        assertEquals(List.of("book:sharpness", "book:mending", "", "", "", "", "", "", ""), plan.grid());
    }

    @Test
    void shortageReturnsNoPartiallyChosenGrid() {
        var plan = NetworkFillPlan.choose("", 3, List.of(0, 1),
                List.<Predicate<String>>of("iron"::equals, "iron"::equals), List.of(new Supply<>("iron", 1)));
        assertFalse(plan.complete());
        assertEquals(java.util.Collections.nCopies(9, ""), plan.grid());
    }

    @Test
    void impossibleAndOversizedLayoutsCannotSendMalformedGrid() {
        assertFalse(NetworkFillPlan.<String>choose("", 3, List.of(), List.of(), List.of()).complete());
        assertThrows(IllegalArgumentException.class,
                () -> NetworkFillPlan.<String>choose("", 4, List.of(0), List.of(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> NetworkFillPlan.<String>choose("", 1, List.of(-1, -1, -1, -1), List.of(), List.of()));
    }
}
