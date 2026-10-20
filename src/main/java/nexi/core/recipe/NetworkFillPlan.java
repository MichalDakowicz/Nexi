package nexi.core.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Physical network terminals use a top-left 3x3 grid, independent of viewer display centering. */
public final class NetworkFillPlan {
    private NetworkFillPlan() {}

    public record Plan<T>(boolean complete, List<T> grid) {
        public Plan {
            grid = List.copyOf(grid);
        }
    }

    public static <T> Plan<T> maximum(T empty, int recipeWidth, List<Integer> slotsToIngredient,
            List<Predicate<T>> ingredients, List<IngredientAllocation.Supply<T>> stock,
            java.util.function.ToIntFunction<T> maxStackSize) {
        var preferred = StockPreference.mostFirst(stock);
        Plan<T> last = null;
        for (int sets = 64; sets >= 1; sets--) {
            int quantity = sets;
            var batches = preferred.stream().map(supply -> new IngredientAllocation.Supply<>(supply.resource(),
                    maxStackSize.applyAsInt(supply.resource()) < quantity ? 0 : supply.count() / quantity)).toList();
            last = choose(empty, recipeWidth, slotsToIngredient, ingredients, batches);
            if (last.complete()) {
                return last;
            }
        }
        return last;
    }

    public static <T> Plan<T> choose(T empty, int recipeWidth, List<Integer> slotsToIngredient,
            List<Predicate<T>> ingredients, List<IngredientAllocation.Supply<T>> stock) {
        if (recipeWidth < 1 || recipeWidth > 3 || slotsToIngredient.size() > recipeWidth * 3) {
            throw new IllegalArgumentException("Recipe does not fit a 3x3 grid");
        }
        List<Integer> targets = new ArrayList<>();
        List<IngredientAllocation.Demand<T>> demands = new ArrayList<>();
        for (int index = 0; index < slotsToIngredient.size(); index++) {
            int ingredient = slotsToIngredient.get(index);
            if (ingredient != -1) {
                if (ingredient < 0 || ingredient >= ingredients.size()) {
                    throw new IllegalArgumentException("Invalid ingredient index");
                }
                targets.add(index % recipeWidth + index / recipeWidth * 3);
                demands.add(new IngredientAllocation.Demand<>(ingredients.get(ingredient), 1));
            }
        }
        var preferred = StockPreference.mostFirst(stock);
        var allocation = IngredientAllocation.allocate(preferred, demands);
        List<T> grid = new ArrayList<>(java.util.Collections.nCopies(9, empty));
        if (demands.isEmpty() || !allocation.complete()) {
            return new Plan<>(false, grid);
        }
        for (int demand = 0; demand < demands.size(); demand++) {
            for (int supply = 0; supply < preferred.size(); supply++) {
                if (allocation.taken().get(demand).get(supply) > 0) {
                    grid.set(targets.get(demand), preferred.get(supply).resource());
                }
            }
        }
        return new Plan<>(true, grid);
    }
}
