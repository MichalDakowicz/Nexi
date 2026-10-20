package nexi.core.recipe;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/** Candidate indexes never replace exact component predicates. Unknown adapters remain in the fallback. */
public final class RecipeIndex<K, R> {
    private final List<R> recipes;
    private final Map<K, BitSet> byKey = new HashMap<>();
    private final BitSet fallback = new BitSet();

    public RecipeIndex(List<R> recipes, Function<R, List<K>> keys, Predicate<R> needsFallback) {
        this.recipes = List.copyOf(recipes);
        for (int index = 0; index < recipes.size(); index++) {
            R recipe = recipes.get(index);
            for (K key : keys.apply(recipe)) this.byKey.computeIfAbsent(key, ignored -> new BitSet()).set(index);
            if (needsFallback.test(recipe)) this.fallback.set(index);
        }
    }

    public List<R> find(K key, Predicate<R> exactMatch) {
        BitSet candidates = (BitSet) this.fallback.clone();
        BitSet keyed = this.byKey.get(key);
        if (keyed != null) candidates.or(keyed);
        List<R> matches = new ArrayList<>();
        for (int index = candidates.nextSetBit(0); index >= 0; index = candidates.nextSetBit(index + 1)) {
            R recipe = this.recipes.get(index);
            if (exactMatch.test(recipe)) matches.add(recipe);
        }
        return List.copyOf(matches);
    }
}
