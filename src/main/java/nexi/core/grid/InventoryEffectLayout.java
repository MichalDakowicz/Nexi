package nexi.core.grid;

import java.util.ArrayList;
import java.util.List;
import nexi.core.grid.SidebarLayout.Bounds;

/** Mirrors native effect background sizes; unoccupied screen width must stay available to item cells. */
public final class InventoryEffectLayout {
    private InventoryEffectLayout() {}
    public static List<Bounds> bounds(int x, int y, int availableWidth, boolean compact, List<Integer> textWidths) {
        int count = textWidths.size();
        int step = count > 5 ? 132 / (count - 1) : 33;
        var result = new ArrayList<Bounds>();
        for (int index = 0; index < count; index++) {
            int width = compact ? 32 : Math.min(availableWidth - 7, 39 + textWidths.get(index));
            result.add(new Bounds(x, y + index * step, Math.max(0, width), 32));
        }
        return List.copyOf(result);
    }
}
