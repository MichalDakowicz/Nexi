package nexi.core.library;

/** A canceled press still owns its release; it must never fall through into a native item drop. */
public final class FavoriteGesture {
    private final double startX;
    private final double startY;
    private boolean dragged;
    private boolean canceled;

    public FavoriteGesture(double x, double y) { this.startX = x; this.startY = y; }

    public void move(double x, double y) {
        if (Math.hypot(x - this.startX, y - this.startY) >= 5) this.dragged = true;
    }

    public void cancel() { this.canceled = true; }
    public boolean dragging() { return this.dragged && !this.canceled; }
    public Result release(double x, double y) {
        this.move(x, y);
        return this.canceled ? Result.CANCEL : this.dragged ? Result.DROP : Result.CLICK;
    }
    public enum Result { CLICK, DROP, CANCEL }
}
