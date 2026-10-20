package nexi.core.recipe;

import java.util.List;
import java.util.Map;
import java.util.Set;
import nexi.core.recipe.MaterialPlan.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TreeBranchesTest {
    private Plan<String> shared() {
        var recipes = Map.of("goal", List.of(new Part<>("left", 1), new Part<>("right", 1)),
                "left", List.of(new Part<>("shared", 1), new Part<>("exclusive", 1)),
                "right", List.of(new Part<>("shared", 1)));
        return MaterialPlan.calculate("goal", 1, item -> recipes.containsKey(item)
                ? Choice.recipe(new Formula<>(item, item, 1, recipes.get(item))) : Choice.raw());
    }

    @Test
    void foldingOneParentKeepsSharedInputsReachableThroughAnother() {
        var plan = this.shared();
        assertEquals(Set.of("goal", "left", "right", "shared"), TreeBranches.visible(plan, Set.of("left")));
        assertEquals(Set.of(new Part<>("shared", 2), new Part<>("exclusive", 1)), Set.copyOf(plan.materials()));
    }

    @Test
    void foldingBothParentsHidesSharedInputAndUnfoldRestoresEverything() {
        var plan = this.shared();
        assertEquals(Set.of("goal", "left", "right"), TreeBranches.visible(plan, Set.of("left", "right")));
        assertEquals(Set.of("goal", "left", "right", "shared", "exclusive"), TreeBranches.visible(plan, Set.of()));
    }

    @Test
    void foldingRootKeepsRootAndNeverChangesMaterialTotals() {
        var plan = this.shared();
        assertEquals(Set.of("goal"), TreeBranches.visible(plan, Set.of("goal")));
        assertEquals(2, plan.materials().size());
    }

    @Test
    void staleAndLeafFoldsAreHarmlessAndVisibilityIsImmutable() {
        var plan = this.shared();
        var visible = TreeBranches.visible(plan, Set.of("removed", "exclusive"));
        assertEquals(plan.nodes().size(), visible.size());
        assertThrows(UnsupportedOperationException.class, () -> visible.clear());
        var overflow = MaterialPlan.calculate("a", Long.MAX_VALUE,
                item -> Choice.recipe(new Formula<>(item, item, 1, List.of(new Part<>("b", 2)))));
        assertTrue(TreeBranches.visible(overflow, Set.of()).isEmpty());
    }
}
