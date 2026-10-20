package nexi.core.recipe;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Aggregate exact variants across sources before preferring abundance; equal counts retain source order. */
public final class StockPreference {
    private StockPreference() {}

    public static <T> List<IngredientAllocation.Supply<T>> mostFirst(List<IngredientAllocation.Supply<T>> stock) {
        Map<T, Long> totals = new LinkedHashMap<>();
        stock.stream().filter(supply -> supply.count() > 0)
                .forEach(supply -> totals.merge(supply.resource(), (long) supply.count(), Long::sum));
        return totals.entrySet().stream().sorted(Map.Entry.<T, Long>comparingByValue().reversed())
                .map(entry -> new IngredientAllocation.Supply<>(entry.getKey(), (int) Math.min(Integer.MAX_VALUE, entry.getValue())))
                .toList();
    }
}
