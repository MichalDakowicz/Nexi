package nexi.core.recipe;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/** Bounded back/forward navigation; caller snapshots include item, mode, category and page. */
public final class LookupHistory<T> {
    private final Deque<T> entries = new ArrayDeque<>();
    private final Deque<T> future = new ArrayDeque<>();
    private final int limit;

    public LookupHistory(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("History limit must be positive");
        }
        this.limit = limit;
    }

    public void push(T entry) {
        append(this.entries, entry);
        this.future.clear();
    }

    public Optional<T> back(T current) {
        T previous = this.entries.pollLast();
        if (previous == null) return Optional.empty();
        append(this.future, current);
        return Optional.of(previous);
    }

    public Optional<T> forward(T current) {
        T next = this.future.pollLast();
        if (next == null) return Optional.empty();
        append(this.entries, current);
        return Optional.of(next);
    }

    public boolean canForward() { return !this.future.isEmpty(); }

    private void append(Deque<T> stack, T entry) {
        if (stack.size() == this.limit) stack.removeFirst();
        stack.addLast(java.util.Objects.requireNonNull(entry));
    }
}
