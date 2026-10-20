package nexi.core.search;

import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SearchQueryTest {
    private static final SearchDocument IRON = new SearchDocument("minecraft:iron_ingot", "Iron Ingot",
            "Minecraft", List.of("c:ingots", "c:ingots/iron"), List.of("A refined metal"));
    private static final SearchDocument SWORD = new SearchDocument("example:iron_sword", "Iron Sword",
            "Example Tools", List.of("minecraft:swords"), List.of("Sharpness IV", "7 Attack Damage"));

    @Test
    void combinesTermsWithinBranchesBeforeOrAndAppliesNegationToItsOwnTerm() {
        SearchQuery query = SearchQuery.compile("iron -sword | @example $sharpness");
        assertTrue(query.test(IRON));
        assertTrue(query.test(SWORD));
        assertFalse(SearchQuery.compile("iron -sword").test(SWORD));
        assertFalse(SearchQuery.compile("@minecraft $sharpness | gold").test(SWORD));
    }

    @Test
    void matchesFieldPrefixesWithoutLeakingOtherFields() {
        assertTrue(SearchQuery.compile("@\"example tools\" #swords $\"sharpness iv\"").test(SWORD));
        assertFalse(SearchQuery.compile("$iron").test(IRON));
        assertFalse(SearchQuery.compile("#example").test(SWORD));
        assertFalse(SearchQuery.compile("sharpness").test(SWORD));
        assertTrue(SearchQuery.compile("minecraft:iron_ingot").test(IRON));
    }

    @Test
    void preservesQuotedOperatorsAndEscapes() {
        var special = new SearchDocument("example:sign", "Iron | Gold \"Edition\"", "Example", List.of(), List.of());
        assertTrue(SearchQuery.compile("\"iron | gold\"").test(special));
        assertFalse(SearchQuery.compile("\"iron | gold\"").test(IRON));
        assertTrue(SearchQuery.compile("\"gold \\\"edition\\\"\"").test(special));
    }

    @Test
    void toleratesIncompleteLiveInputAndEmptyBranchesWithoutMatchingEverything() {
        assertTrue(SearchQuery.compile("- @ # $ | & \"\"").test(IRON));
        assertTrue(SearchQuery.compile("\"iron ing").test(IRON));
        assertFalse(SearchQuery.compile("| gold ||").test(IRON));
        assertFalse(SearchQuery.compile("iron&-ingot").test(IRON));
        assertTrue(SearchQuery.compile("-#swords").test(IRON));
    }

    @Test
    void normalizesIndependentlyOfMachineLocale() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            var item = new SearchDocument("minecraft:IRON_INGOT", "IRON INGOT", "MINECRAFT", List.of(), List.of());
            assertTrue(SearchQuery.compile("IRON @MINECRAFT").test(item));
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void snapshotsInputListsAndDoesNotMatchPhrasesAcrossTooltipLines() {
        var lines = new java.util.ArrayList<>(List.of("Sharpness", "IV"));
        var item = new SearchDocument("example:sword", "Sword", "Example", List.of(), lines);
        lines.clear();
        assertTrue(SearchQuery.compile("$sharpness").test(item));
        assertFalse(SearchQuery.compile("$\"sharpness iv\"").test(item));
    }
}
