package nexi.core.recipe;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.OptionalLong;

/** Navigation handshake only. A fill may follow an acknowledged target once, never a guessed page. */
public final class StationHandoff {
    public static final long HOME = Long.MIN_VALUE;
    public enum Step { WAIT, FILL, CANCEL, TIMEOUT }
    public record Candidate<T>(long link, long station, T type, boolean loaded, boolean linked) {}

    private final long origin;
    private final long target;
    private final long started;
    private final long timeout;
    private int settled;
    private boolean finished;

    public StationHandoff(long origin, long target, long started, long timeout) {
        if (timeout < 1) throw new IllegalArgumentException("Invalid station handoff timeout");
        this.origin = origin;
        this.target = target;
        this.started = started;
        this.timeout = timeout;
    }

    public static <T> OptionalLong choose(List<Candidate<T>> candidates, T required, long selected) {
        var available = candidates.stream().filter(row -> row.loaded() && row.linked() && Objects.equals(row.type(), required))
                .sorted(Comparator.<Candidate<T>>comparingLong(Candidate::link).thenComparingLong(Candidate::station)).toList();
        if (available.stream().anyMatch(row -> row.station() == selected)) return OptionalLong.of(selected);
        return available.isEmpty() ? OptionalLong.empty() : OptionalLong.of(available.getFirst().station());
    }

    public Step observe(boolean validHost, long selected, boolean matchingType, long now) {
        if (this.finished) return Step.CANCEL;
        if (!validHost) return this.finish(Step.CANCEL);
        if (now - this.started >= this.timeout) return this.finish(Step.TIMEOUT);
        if (selected == this.target) {
            if (!matchingType) return this.finish(Step.CANCEL);
            // An inline snapshot and the host inventory/state can arrive as separate packets. Wait a
            // complete client tick after seeing the target before constructing the guarded fill request.
            return ++this.settled >= 2 ? this.finish(Step.FILL) : Step.WAIT;
        }
        if (this.settled > 0 || selected != this.origin && selected != HOME) return this.finish(Step.CANCEL);
        return Step.WAIT;
    }

    private Step finish(Step step) { this.finished = true; return step; }
}
