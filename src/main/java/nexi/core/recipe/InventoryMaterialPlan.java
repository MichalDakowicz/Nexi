package nexi.core.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.core.recipe.MaterialPlan.Part;
import nexi.core.recipe.MaterialPlan.Plan;
import nexi.core.recipe.MaterialPlan.Problem;
import nexi.core.recipe.MaterialPlan.Reason;

/** Read-only progress over an already resolved tree. Stock never changes its routes or full costs. */
public final class InventoryMaterialPlan {
    private InventoryMaterialPlan() {}

    public record Progress(long required, long available, long used, long remaining, long batches,
            long produced, long surplus, long craftableBatches) {}

    public record Result<T>(Map<T, Progress> nodes, List<Part<T>> materials, List<Part<T>> surplus,
            List<Problem<T>> problems, boolean calculable, List<Part<T>> returned) {
        public Result(Map<T, Progress> nodes, List<Part<T>> materials, List<Part<T>> surplus,
                List<Problem<T>> problems, boolean calculable) {
            this(nodes, materials, surplus, problems, calculable, List.of());
        }
        public Result {
            nodes = Collections.unmodifiableMap(new LinkedHashMap<>(nodes));
            materials = List.copyOf(materials);
            surplus = List.copyOf(surplus);
            problems = List.copyOf(problems);
            returned = List.copyOf(returned);
        }
        public boolean complete() { return this.calculable && this.problems.isEmpty(); }
    }

    public static <T> Result<T> calculate(Plan<T> plan, List<Supply<T>> stock) {
        if (!plan.calculable()) return new Result<>(Map.of(), List.of(), List.of(), plan.problems(), false);
        try {
            var available = new LinkedHashMap<T, Long>();
            for (var supply : stock) available.merge(supply.resource(), (long) supply.count(), Math::addExact);
            var demands = new MaterialDemand<T>();
            demands.require(plan.root(), plan.requested());
            var returned = new LinkedHashMap<T, Long>();
            var nodes = new LinkedHashMap<T, Progress>();
            var materials = new ArrayList<Part<T>>();
            var surplus = new ArrayList<Part<T>>();
            var problems = new ArrayList<Problem<T>>();
            // MaterialPlan orders every parent before its inputs, including shared nodes at different
            // depths. Aggregate their reduced demands first, then deduct each exact stock resource once.
            // Subtracting from the original leaf totals would miss owned intermediate/final products.
            for (var node : plan.nodes()) {
                T resource = node.resource();
                long required = demands.required(resource);
                long owned = available.getOrDefault(resource, 0L);
                long used = Math.min(required, owned);
                long remaining = required - used;
                long batches = 0, produced = 0, extra = 0, craftable = 0;
                if (remaining > 0 && node.choice().formula().isPresent()) {
                    var formula = node.choice().formula().get();
                    batches = MaterialDemand.batches(formula, remaining);
                    produced = Math.multiplyExact(batches, formula.count());
                    extra = formula.effects().production().equals(CostFraction.ONE) ? produced - remaining : 0;
                    craftable = MaterialDemand.ready(formula, batches, available);
                    demands.add(formula, batches, false);
                    for (var remainder : formula.effects().returned()) returned.merge(remainder.resource(),
                            Math.multiplyExact(batches, remainder.count()), Math::addExact);
                    if (extra > 0) surplus.add(new Part<>(resource, extra));
                } else if (remaining > 0 && node.choice().reason() == Reason.RAW) {
                    materials.add(new Part<>(resource, remaining));
                } else if (remaining > 0) {
                    problems.add(new Problem<>(resource, node.choice().reason(), remaining));
                }
                // Readiness is per recipe, not a reservation or a promise that all recipes can run
                // together. Execution still validates the current host, predicates and slot permissions.
                nodes.put(resource, new Progress(required, owned, used, remaining, batches, produced, extra, craftable));
            }
            return new Result<>(nodes, materials, surplus, problems, true, returned.entrySet().stream()
                    .map(entry -> new Part<>(entry.getKey(), entry.getValue())).toList());
        } catch (ArithmeticException exception) {
            return new Result<>(Map.of(), List.of(), List.of(),
                    List.of(new Problem<>(plan.root(), Reason.AMOUNT_LIMIT, plan.requested())), false);
        }
    }
}
