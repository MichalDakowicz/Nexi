package nexi.core.recipe;

import java.util.List;
import nexi.core.recipe.IngredientAllocation.Supply;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StockPreferenceTest {
    @Test
    void exactVariantsStaySeparateAndEqualTotalsKeepStableOrder() {
        var result = StockPreference.mostFirst(List.of(new Supply<>("oak:named", 5), new Supply<>("oak:plain", 10),
                new Supply<>("oak:named", 5), new Supply<>("empty", 0)));
        assertEquals(List.of(new Supply<>("oak:named", 10), new Supply<>("oak:plain", 10)), result);
    }

    @Test
    void largeNetworkTotalsRankBeforeSaturatingAllocationCounts() {
        var result = StockPreference.mostFirst(List.of(new Supply<>("oak", Integer.MAX_VALUE),
                new Supply<>("birch", Integer.MAX_VALUE), new Supply<>("birch", Integer.MAX_VALUE)));
        assertEquals("birch", result.getFirst().resource());
        assertEquals(Integer.MAX_VALUE, result.getFirst().count());
        assertTrue(result.stream().allMatch(supply -> supply.count() > 0));
    }
}
