package nexi.core.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import nexi.core.recipe.MaterialPlan.Plan;
import nexi.core.recipe.MaterialPlan.Reason;

/** Detached synthetic favorites; they never enter the persistent favorites journal. */
public final class CraftingPlanEntries {
    private CraftingPlanEntries() {}

    public enum State { MISSING, SOME_INPUTS, ALL_INPUTS, UNRESOLVED }

    public record Entry<T>(T resource, Optional<String> recipe, long total, long remaining, long batches,
            long craftableBatches, State state, boolean estimated) {
        public Entry(T resource, Optional<String> recipe, long total, long remaining, long batches,
                long craftableBatches, State state) { this(resource, recipe, total, remaining, batches, craftableBatches, state, false); }
    }

    public static <T> List<Entry<T>> create(Plan<T> plan, InventoryMaterialPlan.Result<T> progress) {
        if (!progress.calculable()) return List.of();
        var recipes = new ArrayList<Entry<T>>();
        var materials = new ArrayList<Entry<T>>();
        for (var node : plan.nodes()) {
            var current = progress.nodes().get(node.resource());
            if (current == null || current.remaining() == 0) continue;
            var formula = node.choice().formula();
            State state = formula.isEmpty() ? node.choice().reason() == Reason.RAW ? State.MISSING : State.UNRESOLVED
                    : current.craftableBatches() == current.batches() ? State.ALL_INPUTS
                    : current.craftableBatches() > 0 ? State.SOME_INPUTS : State.MISSING;
            var entry = new Entry<>(node.resource(), formula.map(MaterialPlan.Formula::id), node.required(),
                    current.remaining(), current.batches(), current.craftableBatches(), state, plan.estimated());
            (formula.isPresent() ? recipes : materials).add(entry);
        }
        recipes.addAll(materials);
        return List.copyOf(recipes);
    }
}
