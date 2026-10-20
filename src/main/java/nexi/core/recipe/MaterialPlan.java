package nexi.core.recipe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/** Exact deterministic bill of materials. Shared nodes aggregate demand before any batch is rounded. */
public final class MaterialPlan {
    private MaterialPlan() {}

    public enum Reason { RECIPE, RAW, CYCLE, UNSUPPORTED, LIMIT, AMOUNT_LIMIT }

    public record Part<T>(T resource, long count) {
        public Part {
            Objects.requireNonNull(resource);
            if (count < 1) throw new IllegalArgumentException("Material amount must be positive");
        }
    }

    public record Formula<T>(String id, T output, long count, List<Part<T>> inputs, RecipeEffects<T> effects) {
        public Formula(String id, T output, long count, List<Part<T>> inputs) {
            this(id, output, count, inputs, RecipeEffects.none());
        }
        public Formula {
            Objects.requireNonNull(id);
            Objects.requireNonNull(output);
            if (id.isEmpty() || count < 1) throw new IllegalArgumentException("Invalid material recipe");
            var merged = new LinkedHashMap<T, Long>();
            inputs.forEach(part -> merged.merge(part.resource(), part.count(), Math::addExact));
            inputs = merged.entrySet().stream().map(entry -> new Part<>(entry.getKey(), entry.getValue())).toList();
            Objects.requireNonNull(effects);
            var reserved = new LinkedHashMap<T, Long>();
            effects.catalysts().forEach(part -> reserved.merge(part.resource(), part.count(), Math::addExact));
            effects.tools().forEach(tool -> reserved.merge(tool.resource(), tool.count(), Math::addExact));
            if (reserved.entrySet().stream().anyMatch(entry -> entry.getValue() > merged.getOrDefault(entry.getKey(), 0L))
                    || effects.consumption().keySet().stream().anyMatch(resource -> !merged.containsKey(resource))) {
                throw new IllegalArgumentException("Recipe effects do not match inputs");
            }
        }
    }

    public record Choice<T>(Optional<Formula<T>> formula, Reason reason) {
        public Choice {
            Objects.requireNonNull(formula);
            Objects.requireNonNull(reason);
            if (formula.isPresent() != (reason == Reason.RECIPE)) throw new IllegalArgumentException("Invalid material choice");
        }
        public static <T> Choice<T> recipe(Formula<T> recipe) { return new Choice<>(Optional.of(recipe), Reason.RECIPE); }
        public static <T> Choice<T> raw() { return blocked(Reason.RAW); }
        public static <T> Choice<T> blocked(Reason reason) { return new Choice<>(Optional.empty(), reason); }
    }

    public record Node<T>(T resource, long required, long batches, long produced, long surplus, int depth,
            Choice<T> choice) {}

    public record Problem<T>(T resource, Reason reason, long required) {}

    public record Plan<T>(T root, long requested, List<Node<T>> nodes, List<Part<T>> materials,
            List<Part<T>> surplus, List<Problem<T>> problems, boolean calculable, List<Part<T>> returned) {
        public Plan(T root, long requested, List<Node<T>> nodes, List<Part<T>> materials,
                List<Part<T>> surplus, List<Problem<T>> problems, boolean calculable) {
            this(root, requested, nodes, materials, surplus, problems, calculable, List.of());
        }
        public Plan {
            nodes = List.copyOf(nodes);
            materials = List.copyOf(materials);
            surplus = List.copyOf(surplus);
            problems = List.copyOf(problems);
            returned = List.copyOf(returned);
        }
        public boolean complete() { return this.calculable && this.problems.isEmpty(); }
        public boolean estimated() { return this.nodes.stream().anyMatch(node -> node.choice().formula()
                .map(formula -> formula.effects().estimated()).orElse(false)); }
    }

    public static <T> Plan<T> calculate(T root, long requested, Function<T, Choice<T>> resolver) {
        return calculate(root, requested, resolver, 32, 512);
    }

    public static <T> Plan<T> calculate(T root, long requested, Function<T, Choice<T>> resolver, int maxDepth, int maxNodes) {
        Objects.requireNonNull(root);
        Objects.requireNonNull(resolver);
        if (requested < 1 || maxDepth < 1 || maxDepth > 128 || maxNodes < 1 || maxNodes > 4096) {
            throw new IllegalArgumentException("Invalid material plan limits");
        }
        var graph = new LinkedHashMap<T, Choice<T>>();
        expand(root, resolver, graph, new ArrayList<>(), maxDepth, maxNodes);
        try {
            return totals(root, requested, graph);
        } catch (ArithmeticException exception) {
            // Saturated totals would look like real costs. Refuse the entire numeric summary instead.
            return new Plan<>(root, requested, List.of(), List.of(), List.of(),
                    List.of(new Problem<>(root, Reason.AMOUNT_LIMIT, requested)), false);
        }
    }

    private static <T> void expand(T resource, Function<T, Choice<T>> resolver, Map<T, Choice<T>> graph,
            List<T> path, int maxDepth, int maxNodes) {
        int cycle = path.indexOf(resource);
        if (cycle >= 0) {
            // Cut only actual cycle members. A material used elsewhere outside the cycle is still raw
            // or expandable; it must not inherit a cycle label merely because it follows a cyclic node.
            for (int index = cycle; index < path.size(); index++) graph.put(path.get(index), Choice.blocked(Reason.CYCLE));
            return;
        }
        if (graph.containsKey(resource)) return;
        if (path.size() >= maxDepth) {
            graph.put(resource, Choice.blocked(Reason.LIMIT));
            return;
        }
        Choice<T> choice;
        try {
            choice = Objects.requireNonNull(resolver.apply(resource));
            if (choice.formula().isPresent() && !choice.formula().get().output().equals(resource)) {
                choice = Choice.blocked(Reason.UNSUPPORTED);
            }
        } catch (RuntimeException exception) {
            choice = Choice.blocked(Reason.UNSUPPORTED);
        }
        graph.put(resource, choice);
        if (choice.formula().isEmpty()) return;
        path.add(resource);
        try {
            for (var input : choice.formula().get().inputs()) {
                if (!graph.containsKey(input.resource()) && graph.size() >= maxNodes) {
                    graph.put(resource, Choice.blocked(Reason.LIMIT));
                    break;
                }
                expand(input.resource(), resolver, graph, path, maxDepth, maxNodes);
                if (graph.get(resource).formula().isEmpty()) break;
            }
        } finally {
            path.removeLast();
        }
    }

    private static <T> Plan<T> totals(T root, long requested, Map<T, Choice<T>> graph) {
        var depths = new LinkedHashMap<T, Integer>();
        var pending = new ArrayDeque<T>();
        depths.put(root, 0);
        pending.add(root);
        while (!pending.isEmpty()) {
            T resource = pending.removeFirst();
            for (var input : inputs(graph.get(resource))) {
                if (!depths.containsKey(input.resource())) {
                    depths.put(input.resource(), depths.get(resource) + 1);
                    pending.addLast(input.resource());
                }
            }
        }
        var parents = new LinkedHashMap<T, Integer>();
        depths.keySet().forEach(resource -> parents.put(resource, 0));
        depths.keySet().forEach(resource -> inputs(graph.get(resource)).forEach(input ->
                parents.compute(input.resource(), (ignored, count) -> count + 1)));
        parents.forEach((resource, count) -> { if (count == 0) pending.addLast(resource); });
        var demands = new MaterialDemand<T>();
        demands.require(root, requested);
        var returned = new LinkedHashMap<T, Long>();
        var nodes = new ArrayList<Node<T>>();
        var raw = new ArrayList<Part<T>>();
        var surplus = new ArrayList<Part<T>>();
        var problems = new ArrayList<Problem<T>>();
        while (!pending.isEmpty()) {
            T resource = pending.removeFirst();
            Choice<T> choice = graph.get(resource);
            long required = demands.required(resource);
            long batches = 0, produced = 0, extra = 0;
            if (choice.formula().isPresent()) {
                Formula<T> recipe = choice.formula().get();
                batches = MaterialDemand.batches(recipe, required);
                produced = Math.multiplyExact(batches, recipe.count());
                extra = recipe.effects().production().equals(CostFraction.ONE) ? produced - required : 0;
                if (extra > 0) surplus.add(new Part<>(resource, extra));
                demands.add(recipe, batches, false);
                for (var remainder : recipe.effects().returned()) returned.merge(remainder.resource(),
                        Math.multiplyExact(batches, remainder.count()), Math::addExact);
                for (var input : recipe.inputs()) {
                    // Longest parent path keeps a shared node to the right of every dependency edge,
                    // including an intermediate also requested directly by the root.
                    depths.merge(input.resource(), depths.get(resource) + 1, Math::max);
                    int remaining = parents.compute(input.resource(), (ignored, count) -> count - 1);
                    if (remaining == 0) pending.addLast(input.resource());
                }
            } else if (required > 0 && choice.reason() == Reason.RAW) {
                raw.add(new Part<>(resource, required));
            } else if (required > 0) {
                problems.add(new Problem<>(resource, choice.reason(), required));
            }
            nodes.add(new Node<>(resource, required, batches, produced, extra, depths.get(resource), choice));
        }
        if (nodes.size() != depths.size()) throw new IllegalStateException("Uncut material cycle");
        return new Plan<>(root, requested, nodes, raw, surplus, problems, true, returned.entrySet().stream()
                .map(entry -> new Part<>(entry.getKey(), entry.getValue())).toList());
    }

    private static <T> List<Part<T>> inputs(Choice<T> choice) {
        return choice.formula().map(Formula::inputs).orElse(List.of());
    }
}
