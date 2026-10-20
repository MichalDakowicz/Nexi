package nexi.core.grid;

import java.util.Optional;
import nexi.core.grid.SidebarLayout.Bounds;

/** Four-side placement stays within free space; native exclusions still remove individual cells. */
public final class SidebarPlacement {
    public enum Side { LEFT, RIGHT, TOP, BOTTOM, HIDDEN }
    public enum Align { START, CENTER, END }
    private SidebarPlacement() {}
    public static Optional<SidebarLayout> fit(int width, int height, Bounds occupied, Side side, int columns,
            int rows, int margin, Align horizontal, Align vertical, boolean header) {
        if (side == Side.HIDDEN || width < 1 || height < 1) return Optional.empty();
        margin = Math.clamp(margin, 0, 64); columns = Math.clamp(columns, 1, 32); rows = Math.clamp(rows, 1, 64);
        int left = margin, top = margin, right = width - margin, bottom = height - 25 - margin;
        switch (side) {
            case LEFT -> right = Math.min(right, occupied.x() - margin);
            case RIGHT -> left = Math.max(left, occupied.x() + occupied.width() + margin);
            case TOP -> bottom = Math.min(bottom, occupied.y() - margin);
            case BOTTOM -> top = Math.max(top, occupied.y() + occupied.height() + margin);
            default -> { }
        }
        int headerHeight = header ? 18 : 0;
        columns = Math.min(columns, (right - left) / 18);
        rows = Math.min(rows, (bottom - top - headerHeight) / 18);
        if (columns < (header ? 3 : 1) || rows < 1) return Optional.empty();
        int x = align(left, right, columns * 18, horizontal);
        int y = align(top, bottom, rows * 18 + headerHeight, vertical);
        return Optional.of(new SidebarLayout(x, y, columns, rows, width, height, header));
    }
    private static int align(int start, int end, int size, Align align) {
        return switch (align) { case START -> start; case CENTER -> start + (end - start - size) / 2; case END -> end - size; };
    }
}
