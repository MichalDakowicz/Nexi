package nexi.core.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Bounded catalog filtering with atomic replacement on unchanged-stock rescans. */
public final class IncrementalFilter<T> {
    private List<T> source = List.of();
    private final List<T> pending = new ArrayList<>();
    private List<T> published = List.of();
    private int cursor;
    private boolean incremental;

    public void restart(List<T> source, boolean keepPublished) {
        this.source = List.copyOf(source);
        this.cursor = 0;
        this.pending.clear();
        this.incremental = !keepPublished;
        if (!keepPublished || source.isEmpty()) this.published = List.of();
    }

    public int step(int maximum, Predicate<T> accepts) {
        if (maximum < 1) throw new IllegalArgumentException("Positive scan budget required");
        int count = 0;
        while (this.cursor < this.source.size() && count < maximum) {
            T candidate = this.source.get(this.cursor++);
            count++;
            try { if (accepts.test(candidate)) this.pending.add(candidate); }
            catch (RuntimeException exception) {
                // One broken custom ingredient/handler must not abort the remainder of a sidebar scan.
            }
        }
        return count;
    }

    public List<T> publish() {
        if ((this.incremental || !this.scanning()) && !this.published.equals(this.pending)) this.published = List.copyOf(this.pending);
        return this.published;
    }

    public boolean scanning() { return this.cursor < this.source.size(); }
}
