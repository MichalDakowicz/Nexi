package nexi.core.search;

import java.util.List;
import java.util.function.Function;

/** Shared session strings/settings only; switching UI owners never retains a game catalog or screen. */
public final class SearchSession {
    private final SearchHistory history;
    private String text = "";
    private SearchQuery.Options options = SearchQuery.Options.DEFAULT;
    private SearchQuery compiled = SearchQuery.compile("");
    private SearchQuery.Issue feedback = SearchQuery.Issue.NONE;
    private boolean highlighting;
    private int revision;

    public SearchSession(int historyLimit) { this.history = new SearchHistory(historyLimit); }
    public String text() { return this.text; }
    public SearchQuery query() { return this.compiled; }
    public SearchQuery.Issue feedback() { return this.feedback; }
    public void feedback(SearchQuery.Issue issue) { this.feedback = issue; }
    public SearchHistory history() { return this.history; }
    public boolean highlighting() { return this.highlighting; }
    public void toggleHighlight() { this.highlighting = !this.highlighting; }
    public int revision() { return this.revision; }

    public void edit(String replacement, boolean navigating) {
        if (!navigating) this.history.reset();
        if (replacement.equals(this.text)) return;
        this.text = replacement;
        this.recompile();
    }

    public void options(SearchQuery.Options replacement) {
        if (!this.options.equals(replacement)) { this.options = replacement; this.recompile(); }
    }

    private void recompile() {
        this.compiled = SearchQuery.compile(this.text, this.options);
        this.feedback = this.compiled.issue();
        this.revision++;
    }

    public <T> List<T> filter(List<T> values, Function<T, SearchDocument> document) {
        var result = this.compiled.scan(values, document);
        this.feedback = result.issue();
        return result.items();
    }
}
