package nexi.core.search;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/** Immutable detached document index. Trigrams prune only literal positive terms; predicates stay exact. */
public final class SearchIndex<T> {
    private final List<T> values;
    private final List<SearchDocument> documents;
    private final Map<String, BitSet> grams = new HashMap<>();
    public SearchIndex(List<T> values, Function<T, SearchDocument> describe) {
        this.values = List.copyOf(values);
        this.documents = this.values.stream().map(describe).toList();
        for (int index = 0; index < this.documents.size(); index++) {
            var document = this.documents.get(index);
            var strings = new ArrayList<String>();
            strings.add(document.id()); strings.add(document.name()); strings.add(document.modName());
            strings.addAll(document.tags()); strings.addAll(document.tooltip()); strings.addAll(document.aliases());
            for (var string : strings) for (int start = 0; start + 3 <= string.length(); start++) {
                this.grams.computeIfAbsent(string.substring(start, start + 3), ignored -> new BitSet()).set(index);
            }
        }
    }
    BitSet all() { BitSet result = new BitSet(); result.set(0, this.values.size()); return result; }
    BitSet containing(String literal) {
        var result = this.all();
        for (int index = 0; index + 3 <= literal.length(); index++) {
            var gram = this.grams.get(literal.substring(index, index + 3));
            if (gram == null) { result.clear(); break; }
            result.and(gram);
        }
        return result;
    }
    public SearchQuery.Result<T> search(SearchQuery query, BooleanSupplier stale) {
        if (stale.getAsBoolean()) return null;
        var candidates = query.candidates(this);
        var indices = new ArrayList<Integer>();
        for (int index = candidates.nextSetBit(0); index >= 0; index = candidates.nextSetBit(index + 1)) {
            if ((indices.size() & 127) == 0 && stale.getAsBoolean()) return null;
            indices.add(index);
        }
        var found = query.scan(indices, this.documents::get);
        if (stale.getAsBoolean()) return null;
        return new SearchQuery.Result<>(found.items().stream().map(this.values::get).toList(), found.issue());
    }
}
