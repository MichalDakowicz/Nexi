package nexi.core.recipe;

/** Cancelling a world-scoped task must prevent its late callback from completing a newer task. */
public final class AsyncTaskGate {
    private long generation;
    private boolean active;
    public synchronized boolean busy() { return this.active; }
    public synchronized long begin() {
        if (this.active) throw new IllegalStateException("A task is already active");
        this.active = true;
        return ++this.generation;
    }
    public synchronized boolean current(long ticket) { return this.active && ticket == this.generation; }
    public synchronized boolean complete(long ticket) {
        if (!this.current(ticket)) return false;
        this.active = false;
        return true;
    }
    public synchronized void cancel() { this.generation++; this.active = false; }
}
