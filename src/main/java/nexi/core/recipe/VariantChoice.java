package nexi.core.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Stable, bounded joint alternative search. A fixed user choice is represented by a singleton slot. */
public final class VariantChoice {
    private VariantChoice() {}

    public static <T> Optional<List<T>> choose(List<List<T>> slots, Predicate<List<T>> accepts, int limit) {
        if (limit < 1 || slots.size() > 128) throw new IllegalArgumentException("Invalid variant limits");
        if (slots.stream().anyMatch(List::isEmpty)) return Optional.empty();
        int[] indices = new int[slots.size()];
        for (int attempt = 0; attempt < limit; attempt++) {
            var candidate = new ArrayList<T>();
            for (int slot = 0; slot < slots.size(); slot++) candidate.add(slots.get(slot).get(indices[slot]));
            var snapshot = List.copyOf(candidate);
            if (accepts.test(snapshot)) return Optional.of(snapshot);
            int slot = slots.size() - 1;
            while (slot >= 0 && ++indices[slot] == slots.get(slot).size()) { indices[slot] = 0; slot--; }
            if (slot < 0) break;
        }
        return Optional.empty();
    }
}
