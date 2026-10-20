package nexi.core.recipe;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/** Resolve a stable recipe id against the current native choices, never an old/global/client button index. */
public final class RecipeSelection {
    private RecipeSelection() {}

    public static <T, K> int find(List<T> choices, K requested, Function<T, Optional<K>> identity, Predicate<T> accepts) {
        for (int index = 0; index < choices.size(); index++) {
            T choice = choices.get(index);
            if (identity.apply(choice).filter(requested::equals).isPresent() && accepts.test(choice)) return index;
        }
        return -1;
    }
}
