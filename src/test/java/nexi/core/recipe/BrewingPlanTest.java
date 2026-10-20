package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BrewingPlanTest {
    @Test void threePotionsConsumeOneReagentAtEachBrewingStep() {
        Map<String, MaterialPlan.Formula<String>> recipes = Map.of(
                "strong", BrewingPlan.batch("glowstone", "healing", "glowstone", "strong"),
                "healing", BrewingPlan.batch("melon", "awkward", "glistering_melon", "healing"),
                "awkward", BrewingPlan.batch("wart", "water", "nether_wart", "awkward"),
                "water", new MaterialPlan.Formula<>("fill", "water", 1, List.of(new MaterialPlan.Part<>("bottle", 1))));
        var plan = MaterialPlan.calculate("strong", 3, key -> recipes.containsKey(key)
                ? MaterialPlan.Choice.recipe(recipes.get(key)) : MaterialPlan.Choice.raw());
        assertTrue(plan.complete());
        assertEquals(Map.of("bottle", 3L, "nether_wart", 1L, "glistering_melon", 1L, "glowstone", 1L), amounts(plan.materials()));
        assertTrue(plan.surplus().isEmpty());
        assertFalse(amounts(plan.materials()).containsKey("blaze_powder"));
    }
    @Test void partialBatchShowsActualBottlesAndUnusedPotionOutputs() {
        var formula = BrewingPlan.batch("brew", "water", "sugar", "swiftness");
        var plan = MaterialPlan.calculate("swiftness", 1, key -> key.equals("swiftness")
                ? MaterialPlan.Choice.recipe(formula) : MaterialPlan.Choice.raw());
        assertEquals(Map.of("water", 3L, "sugar", 1L), amounts(plan.materials()));
        assertEquals(Map.of("swiftness", 2L), amounts(plan.surplus()));
    }
    @Test void countBeyondOneBatchRoundsReagentAndBottlesTogether() {
        var plan = MaterialPlan.calculate("splash", 4, key -> key.equals("splash")
                ? MaterialPlan.Choice.recipe(BrewingPlan.batch("splash", "healing", "gunpowder", "splash")) : MaterialPlan.Choice.raw());
        assertEquals(Map.of("healing", 6L, "gunpowder", 2L), amounts(plan.materials()));
        assertEquals(Map.of("splash", 2L), amounts(plan.surplus()));
    }
    private static Map<String, Long> amounts(List<MaterialPlan.Part<String>> parts) {
        return parts.stream().collect(java.util.stream.Collectors.toMap(MaterialPlan.Part::resource, MaterialPlan.Part::count));
    }
}
