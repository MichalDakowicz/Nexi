package nexi.core.recipe;

/** Screen-space camera with zoom anchored to the cursor, independent of retained GUI rendering. */
public final class TreeViewport {
    private double x;
    private double y;
    private double zoom = 1;

    public double x() { return this.x; }
    public double y() { return this.y; }
    public double zoom() { return this.zoom; }
    public double screenX(double world) { return this.x + world * this.zoom; }
    public double screenY(double world) { return this.y + world * this.zoom; }
    public double worldX(double screen) { return (screen - this.x) / this.zoom; }
    public double worldY(double screen) { return (screen - this.y) / this.zoom; }

    public void pan(double dx, double dy) {
        if (!Double.isFinite(dx) || !Double.isFinite(dy)) return;
        this.x += dx;
        this.y += dy;
    }

    public void zoom(double steps, double anchorX, double anchorY) {
        if (!Double.isFinite(steps) || !Double.isFinite(anchorX) || !Double.isFinite(anchorY)) return;
        double worldX = this.worldX(anchorX), worldY = this.worldY(anchorY);
        this.zoom = Math.clamp(this.zoom * Math.pow(1.15, Math.clamp(steps, -64, 64)), 0.4, 2.5);
        this.x = anchorX - worldX * this.zoom;
        this.y = anchorY - worldY * this.zoom;
    }

    public void reset(double x, double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) throw new IllegalArgumentException("Invalid camera origin");
        this.x = x;
        this.y = y;
        this.zoom = 1;
    }

    public void fit(double left, double top, double right, double bottom, double width, double height) {
        if (!Double.isFinite(left + top + right + bottom + width + height)
                || right <= left || bottom <= top || width <= 0 || height <= 0) return;
        this.zoom = Math.clamp(Math.min(width / (right - left + 24), height / (bottom - top + 24)), 0.4, 2.5);
        this.x = width / 2 - (left + right) / 2 * this.zoom;
        this.y = height / 2 - (top + bottom) / 2 * this.zoom;
    }
}
