package nexi.core.search;

import java.util.ArrayList;
import java.util.List;

/** Session-only query history; item lookup/crafting history is deliberately unrelated. */
public final class SearchHistory {
    private final int limit;
    private final List<String> entries = new ArrayList<>();
    private int index = -1;
    private String draft = "";

    public SearchHistory(int limit) {
        if (limit < 1) throw new IllegalArgumentException("Positive search history limit required");
        this.limit = limit;
    }

    public void commit(String text) {
        if (!text.isBlank()) {
            this.entries.remove(text);
            this.entries.addFirst(text);
            if (this.entries.size() > this.limit) this.entries.removeLast();
        }
        this.reset();
    }

    public void reset() { this.index = -1; this.draft = ""; }

    public String previous(String current) {
        if (this.entries.isEmpty()) return current;
        if (this.index == -1) {
            this.draft = current;
            this.index = this.entries.getFirst().equals(current) && this.entries.size() > 1 ? 1 : 0;
        } else if (this.index + 1 < this.entries.size()) this.index++;
        return this.entries.get(this.index);
    }

    public String next(String current) {
        if (this.index == -1) return current;
        if (this.index == 0 || this.index == 1 && this.entries.getFirst().equals(this.draft)) {
            this.index = -1;
            return this.draft;
        }
        return this.entries.get(--this.index);
    }

    public List<String> entries() { return List.copyOf(this.entries); }
}
