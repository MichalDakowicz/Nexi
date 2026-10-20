package nexi.core.recipe;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import nexi.core.recipe.MaterialPlan.Part;

/** Declared per-batch effects. Unknown native behavior must remain unresolved, never inferred as chance. */
public record RecipeEffects<T>(List<Part<T>> returned, List<Part<T>> catalysts, List<Tool<T>> tools,
        Map<T, CostFraction> consumption, CostFraction production) {
    public record Tool<T>(T resource, long count, long damage, long durability) {
        public Tool {
            Objects.requireNonNull(resource);
            if (count < 1 || damage < 1 || durability < damage) throw new IllegalArgumentException("Invalid tool wear");
        }
    }

    public RecipeEffects {
        returned = List.copyOf(returned);
        catalysts = List.copyOf(catalysts);
        tools = List.copyOf(tools);
        consumption = Map.copyOf(consumption);
        if (!production.probability() || production.equals(CostFraction.ZERO)
                || consumption.values().stream().anyMatch(chance -> !chance.probability())) {
            throw new IllegalArgumentException("Invalid recipe chance");
        }
    }

    public static <T> RecipeEffects<T> none() {
        return new RecipeEffects<>(List.of(), List.of(), List.of(), Map.of(), CostFraction.ONE);
    }

    public boolean estimated() {
        return !this.production.equals(CostFraction.ONE) || this.consumption.values().stream()
                .anyMatch(chance -> !chance.equals(CostFraction.ONE) && !chance.equals(CostFraction.ZERO));
    }
}
