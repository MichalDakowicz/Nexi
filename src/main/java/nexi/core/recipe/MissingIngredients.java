package nexi.core.recipe;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Stable display-slot deficits after shared-count matching, independent of the currently cycling icon. */
public final class MissingIngredients {
    private MissingIngredients() {}

    public record Requirement<T>(int slot, java.util.function.Predicate<T> accepts, int count) {}

    public static <T> Set<Integer> find(List<IngredientAllocation.Supply<T>> stock, List<Requirement<T>> requirements) {
        // Filter before building the matching matrix: large networks contain many unrelated item rows.
        var relevant = stock.stream().filter(supply -> supply.count() > 0 && requirements.stream()
                .anyMatch(requirement -> requirement.accepts().test(supply.resource()))).toList();
        var allocation = IngredientAllocation.allocate(relevant, requirements.stream()
                .map(requirement -> new IngredientAllocation.Demand<>(requirement.accepts(), requirement.count())).toList());
        return java.util.stream.IntStream.range(0, requirements.size())
                .filter(index -> allocation.missing().get(index) > 0).mapToObj(index -> requirements.get(index).slot())
                .collect(Collectors.toUnmodifiableSet());
    }
}
