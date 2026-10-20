package nexi.core.recipe;

import java.util.LinkedHashMap;
import java.util.Map;
import nexi.core.recipe.MaterialPlan.Formula;

/** Merges consumption, reusable reserves and durability before a shared dependency is rounded. */
final class MaterialDemand<T> {
    private final Map<T, Long> consumed = new LinkedHashMap<>();
    private final Map<T, Long> reusable = new LinkedHashMap<>();
    private final Map<T, Map<Long, Long>> uses = new LinkedHashMap<>();
    private final Map<T, Long> tools = new LinkedHashMap<>();
    private final Map<T, Long> seed = new LinkedHashMap<>();
    private final Map<T, Long> declaredWear = new LinkedHashMap<>();

    void require(T resource, long amount) { this.consumed.merge(resource, amount, Math::addExact); }

    long required(T resource) {
        long tools = 0;
        for (var group : this.uses.getOrDefault(resource, Map.of()).entrySet()) {
            tools = Math.addExact(tools, 1 + (group.getValue() - 1) / group.getKey());
        }
        tools = Math.max(tools, this.tools.getOrDefault(resource, 0L));
        return Math.max(this.seed.getOrDefault(resource, 0L), Math.addExact(
                Math.addExact(this.consumed.getOrDefault(resource, 0L), tools), this.reusable.getOrDefault(resource, 0L)));
    }

    void add(Formula<T> formula, long batches, boolean readiness) {
        if (batches == 0) return;
        for (var input : formula.inputs()) {
            T resource = input.resource();
            long reusable = formula.effects().catalysts().stream().filter(part -> part.resource().equals(resource))
                    .mapToLong(MaterialPlan.Part::count).sum();
            long toolCount = 0;
            for (var tool : formula.effects().tools()) {
                if (!tool.resource().equals(resource)) continue;
                toolCount = Math.addExact(toolCount, tool.count());
                this.declaredWear.merge(resource, Math.multiplyExact(Math.multiplyExact(tool.count(), batches), tool.damage()), Math::addExact);
                long life = 1 + (tool.durability() - 1) / tool.damage();
                this.uses.computeIfAbsent(resource, ignored -> new LinkedHashMap<>())
                        .merge(life, Math.multiplyExact(tool.count(), batches), Math::addExact);
            }
            if (toolCount > 0) this.tools.merge(resource, toolCount, Math::max);
            long regular = input.count() - reusable - toolCount;
            var chance = formula.effects().consumption().getOrDefault(resource, CostFraction.ONE);
            if (chance.equals(CostFraction.ZERO)) { reusable = Math.addExact(reusable, regular); regular = 0; }
            else if (!chance.equals(CostFraction.ONE)) this.seed.merge(resource, input.count(), Math::max);
            long amount = Math.multiplyExact(regular, batches);
            if (!readiness) amount = chance.multiply(CostFraction.of(amount, 1)).ceil();
            // Shared reusable tools/catalysts are reserved once for sequential recipe execution. They
            // remain distinct from consumed units of the same resource so a plan cannot spend its seed.
            this.require(resource, amount);
            if (reusable > 0) this.reusable.merge(resource, reusable, Math::max);
        }
    }

    static <T> long batches(Formula<T> formula, long required) {
        return required == 0 ? 0 : CostFraction.of(required, formula.count()).divide(formula.effects().production()).ceil();
    }

    static <T> long ready(Formula<T> formula, long maximum, Map<T, Long> stock) {
        long low = 0, high = maximum;
        while (low < high) {
            long middle = low + (high - low) / 2 + 1;
            boolean fits;
            try {
                var demand = new MaterialDemand<T>();
                demand.add(formula, middle, true);
                fits = formula.inputs().stream().allMatch(input -> demand.required(input.resource()) <= stock.getOrDefault(input.resource(), 0L));
            } catch (ArithmeticException exception) { fits = false; }
            if (fits) low = middle; else high = middle - 1;
        }
        return low;
    }
}
