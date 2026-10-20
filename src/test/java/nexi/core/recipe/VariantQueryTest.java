package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class VariantQueryTest {
    private record Stack(String item, String components) {}
    private static boolean matches(Stack output, Stack query) {
        return VariantQuery.matches(output, query, new Stack(query.item(), "default"),
                (left, right) -> left.item().equals(right.item()), (left, right) -> left.equals(right));
    }
    @Test void plainFireworkIndexEntriesFindStarsFadesAndFlights() {
        for (String component : new String[]{"red star", "blue fade", "trail twinkle"}) {
            assertTrue(matches(new Stack("star", component), new Stack("star", "default")));
        }
        for (int flight = 1; flight <= 3; flight++) assertTrue(matches(new Stack("rocket", "flight=" + flight), new Stack("rocket", "default")));
    }
    @Test void configuredAndNamedQueriesKeepTheirExactComponentsAndType() {
        assertTrue(matches(new Stack("star", "red"), new Stack("star", "red")));
        assertFalse(matches(new Stack("star", "red"), new Stack("star", "blue")));
        assertFalse(matches(new Stack("star", "red"), new Stack("star", "custom name")));
        assertFalse(matches(new Stack("rocket", "flight=3"), new Stack("rocket", "flight=1")));
        assertFalse(matches(new Stack("star", "red"), new Stack("rocket", "default")));
    }
}
