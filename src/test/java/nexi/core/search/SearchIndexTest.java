package nexi.core.search;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SearchIndexTest {
    private final List<SearchDocument> documents = List.of(
            new SearchDocument("mod:water", "Water", "Example", List.of("c:water"), List.of("1000/3 mB"), List.of("aqua")),
            new SearchDocument("mod:iron", "Iron", "Example", List.of("c:ingots"), List.of("cold metal")),
            new SearchDocument("other:lava", "Lava", "Other", List.of("c:hot"), List.of("very hot")));
    @Test void indexPreservesBooleanFieldsRegexAliasesAndOptions() {
        var index = new SearchIndex<>(this.documents, value -> value);
        for (String text : List.of("", "water", "aqua | iron", "-water", "@mod #ingots", "$\"1000/3\"", "/water|lava/", "hot & -iron", "#c:water | @other")) {
            for (var options : List.of(SearchQuery.Options.DEFAULT, new SearchQuery.Options(true, true, true))) {
                var query = SearchQuery.compile(text, options);
                assertEquals(query.scan(this.documents, value -> value), index.search(query, () -> false), text);
            }
        }
    }
    @Test void staleResultsAreDiscardedBeforePublish() {
        var index = new SearchIndex<>(this.documents, value -> value);
        assertNull(index.search(SearchQuery.compile("water"), () -> true));
        var checks = new java.util.concurrent.atomic.AtomicInteger();
        assertNull(index.search(SearchQuery.compile(""), () -> checks.incrementAndGet() >= 3));
    }
}
