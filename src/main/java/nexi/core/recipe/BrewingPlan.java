package nexi.core.recipe;

import java.util.List;

/** A full native brewing batch transforms three bottles using one reagent; fuel stays user-managed. */
public final class BrewingPlan {
    private BrewingPlan() {}
    public static <T> MaterialPlan.Formula<T> batch(String id, T input, T reagent, T output) {
        return new MaterialPlan.Formula<>(id, output, 3,
                List.of(new MaterialPlan.Part<>(input, 3), new MaterialPlan.Part<>(reagent, 1)));
    }
}
