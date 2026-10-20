package nexi.core.recipe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/** Capacitated matching: broad alternatives must not steal the only supply for a narrower ingredient. */
public final class IngredientAllocation {
    private IngredientAllocation() {}

    public record Supply<T>(T resource, int count) {
        public Supply {
            if (count < 0) {
                throw new IllegalArgumentException("Negative supply");
            }
        }
    }

    public record Demand<T>(Predicate<T> accepts, int count) {
        public Demand {
            if (count < 1) {
                throw new IllegalArgumentException("Nonpositive demand");
            }
        }
    }

    public record Result(List<List<Integer>> taken, List<Integer> missing) {
        public Result {
            taken = taken.stream().map(List::copyOf).toList();
            missing = List.copyOf(missing);
        }

        public boolean complete() {
            return this.missing.stream().allMatch(count -> count == 0);
        }
    }

    public static <T> Result allocate(List<Supply<T>> supplies, List<Demand<T>> demands) {
        // Menus are small. A residual network gives polynomial, bounded work without expanding stacks
        // into individual items or relying on ingredient order, unlike greedy first-match allocation.
        int source = supplies.size() + demands.size();
        int sink = source + 1;
        int[][] capacity = new int[sink + 1][sink + 1];
        for (int demand = 0; demand < demands.size(); demand++) {
            Demand<T> requirement = demands.get(demand);
            capacity[source][demand] = requirement.count();
            for (int supply = 0; supply < supplies.size(); supply++) {
                Supply<T> available = supplies.get(supply);
                if (available.count() > 0 && requirement.accepts().test(available.resource())) {
                    capacity[demand][demands.size() + supply] = Math.min(requirement.count(), available.count());
                }
            }
        }
        for (int supply = 0; supply < supplies.size(); supply++) {
            capacity[demands.size() + supply][sink] = supplies.get(supply).count();
        }
        int[] previous = new int[sink + 1];
        while (true) {
            Arrays.fill(previous, -1);
            previous[source] = source;
            var queue = new ArrayDeque<Integer>();
            queue.add(source);
            while (!queue.isEmpty() && previous[sink] == -1) {
                int node = queue.remove();
                for (int next = 0; next <= sink; next++) {
                    if (previous[next] == -1 && capacity[node][next] > 0) {
                        previous[next] = node;
                        queue.add(next);
                    }
                }
            }
            if (previous[sink] == -1) {
                break;
            }
            int amount = Integer.MAX_VALUE;
            for (int node = sink; node != source; node = previous[node]) {
                amount = Math.min(amount, capacity[previous[node]][node]);
            }
            for (int node = sink; node != source; node = previous[node]) {
                capacity[previous[node]][node] -= amount;
                capacity[node][previous[node]] += amount;
            }
        }
        List<List<Integer>> taken = new ArrayList<>();
        List<Integer> missing = new ArrayList<>();
        for (int demand = 0; demand < demands.size(); demand++) {
            List<Integer> row = new ArrayList<>();
            for (int supply = 0; supply < supplies.size(); supply++) {
                row.add(capacity[demands.size() + supply][demand]);
            }
            taken.add(row);
            missing.add(capacity[source][demand]);
        }
        return new Result(taken, missing);
    }
}
