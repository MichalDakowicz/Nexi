package nexi.core.search;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class AdvancedSearchQueryTest {
    private static final SearchDocument INGOT = new SearchDocument("minecraft:iron_ingot", "Iron Ingot", "Minecraft",
            List.of("c:ingots/iron"), List.of("A refined metal"));
    private static final SearchDocument SWORD = new SearchDocument("example:steel_sword", "Steel Sword", "Example Tools",
            List.of("c:tools/sword"), List.of("Sharpness IV", "7 Attack Damage"));

    @Test void regexSupportsAllFieldsAndBooleanCombinations() {
        assertTrue(SearchQuery.compile("/^iron.*ingot$/ @/^mine/ #/ingots\\/iron$/ $/refined|precious/").test(INGOT));
        assertTrue(SearchQuery.compile("@/example tools/ #/sword$/ $/^sharpness [iv]+$/").test(SWORD));
        assertTrue(SearchQuery.compile("/^iron/ -#swords | @/^example$/ $/attack.*damage/").test(SWORD));
        assertFalse(SearchQuery.compile("-$/sharpness/").test(SWORD));
        assertFalse(SearchQuery.compile("#/example/").test(SWORD));
    }

    @Test void regexPreservesEscapesSpacesAlternationAndUppercaseSyntax() {
        var document = new SearchDocument("test:item", "A/B + C", "Test", List.of(), List.of("Word 42"));
        assertTrue(SearchQuery.compile("/a\\/b \\+ c/").test(document));
        assertTrue(SearchQuery.compile("$/\\bWORD \\d{2}\\b/").test(document));
        assertFalse(SearchQuery.compile("$/\\D{2}$/").test(document));
        assertEquals(SearchQuery.Issue.NONE, SearchQuery.compile("/iron|gold/|steel").issue());
    }

    @Test void invalidRegexCannotBecomeMatchAllThroughNegationOrAnOrBranch() {
        for (String text : List.of("/[a-/", "-/[a-/", "iron | /[a-/", "/iron/i")) {
            var query = SearchQuery.compile(text);
            assertEquals(SearchQuery.Issue.INVALID_REGEX, query.issue(), text);
            assertFalse(query.test(INGOT), text);
            assertTrue(query.scan(List.of(INGOT, SWORD), item -> item).items().isEmpty());
        }
    }

    @Test void unclosedRegexHasVisibleFatalStateWhileIncompleteQuotesRemainUseful() {
        var regex = SearchQuery.compile("#/ingots");
        assertEquals(SearchQuery.Issue.INCOMPLETE_REGEX, regex.issue());
        assertFalse(regex.test(INGOT));
        var quote = SearchQuery.compile("\"iron ing");
        assertEquals(SearchQuery.Issue.INCOMPLETE_QUOTE, quote.issue());
        assertTrue(quote.test(INGOT));
        assertFalse(quote.test(SWORD));
    }

    @Test void unprefixedOptionsExpandOnlyUnprefixedTerms() {
        var all = new SearchQuery.Options(true, true, true);
        assertFalse(SearchQuery.compile("sharpness").test(SWORD));
        assertTrue(SearchQuery.compile("sharpness", all).test(SWORD));
        assertTrue(SearchQuery.compile("example tools", all).test(SWORD));
        assertTrue(SearchQuery.compile("tools/sword", all).test(SWORD));
        assertFalse(SearchQuery.compile("$steel", all).test(SWORD));
        assertFalse(SearchQuery.compile("#example", all).test(SWORD));
        assertFalse(SearchQuery.compile("@sharpness", all).test(SWORD));
    }

    @Test void independentlyConfiguredFieldsAndRegexRespectSameOptions() {
        var tooltip = new SearchQuery.Options(false, false, true);
        var mod = new SearchQuery.Options(true, false, false);
        var tags = new SearchQuery.Options(false, true, false);
        assertTrue(SearchQuery.compile("/sharp.*iv/", tooltip).test(SWORD));
        assertFalse(SearchQuery.compile("/sharp.*iv/", mod).test(SWORD));
        assertTrue(SearchQuery.compile("tools/sword", tags).test(SWORD));
        assertFalse(SearchQuery.compile("tools/sword", mod).test(SWORD));
        assertTrue(SearchQuery.compile("\"example tools\"", mod).test(SWORD));
        assertFalse(SearchQuery.compile("\"example tools\"", tooltip).test(SWORD));
    }

    @Test void phrasesAndRegexNeverJoinSeparateTooltipLines() {
        var document = new SearchDocument("test:item", "Item", "Test", List.of(), List.of("Sharpness", "IV"));
        assertFalse(SearchQuery.compile("$/sharpness.*iv/").test(document));
        assertFalse(SearchQuery.compile("\"sharpness iv\"", new SearchQuery.Options(false, false, true)).test(document));
    }

    @Test void escapedLiteralOperatorsAndQuotesStayLiteral() {
        var document = new SearchDocument("test:sign", "Iron | Gold \"Edition\"", "Test", List.of(), List.of());
        assertTrue(SearchQuery.compile("iron \\| gold").test(document));
        assertTrue(SearchQuery.compile("\\\"edition\\\"").test(document));
        assertFalse(SearchQuery.compile("iron \\| gold").test(INGOT));
    }

    @Test void syntaxSpansCoverFieldsOperatorsRegexAndInvalidTokens() {
        String text = "@mod -#tag | $/sharp/";
        var query = SearchQuery.compile(text);
        assertEquals(SearchQuery.Color.MOD, query.colorAt(1));
        assertEquals(SearchQuery.Color.OPERATOR, query.colorAt(text.indexOf('-')));
        assertEquals(SearchQuery.Color.TAG, query.colorAt(text.indexOf('#')));
        assertEquals(SearchQuery.Color.OPERATOR, query.colorAt(text.indexOf('|')));
        assertEquals(SearchQuery.Color.REGEX, query.colorAt(text.indexOf('$')));
        assertEquals(SearchQuery.Color.ERROR, SearchQuery.compile("/[a-/").colorAt(2));
        assertTrue(query.spans().stream().allMatch(span -> span.start() >= 0 && span.end() <= text.length()));
    }

    @Test void partialPrefixesAndEmptyOrBranchesWarnWithoutInventingPositiveMatches() {
        assertEquals(SearchQuery.Issue.EMPTY_TERM, SearchQuery.compile("@ ").issue());
        var query = SearchQuery.compile("gold ||");
        assertEquals(SearchQuery.Issue.EMPTY_BRANCH, query.issue());
        assertFalse(query.test(INGOT));
        assertTrue(SearchQuery.compile("- @ # $ | & \"\"").test(INGOT));
    }

    @Test void expressionAndTextSizeLimitsAreExplicit() {
        assertEquals(SearchQuery.Issue.QUERY_TOO_LONG, SearchQuery.compile("x".repeat(257)).issue());
        assertEquals(SearchQuery.Issue.REGEX_LIMIT, SearchQuery.compile("/" + ".".repeat(129) + "/").issue());
        var huge = new SearchDocument("test:item", "a".repeat(1025), "Test", List.of(), List.of());
        assertEquals(SearchQuery.Issue.REGEX_LIMIT, SearchQuery.compile("/^a+$/").scan(List.of(huge), item -> item).issue());
        assertTrue(SearchQuery.compile("aaa").test(huge));
    }

    @Test void catastrophicBacktrackingIsStoppedForPositiveAndNegativePatterns() {
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            var hostile = new SearchDocument("test:item", "a".repeat(100), "Test", List.of(), List.of());
            for (String text : List.of("/(a+)+b/", "-/(a+)+b/", "/a*a*a*a*b/", "-/a*a*a*a*b/")) {
                var query = SearchQuery.compile(text);
                assertEquals(SearchQuery.Issue.REGEX_LIMIT, query.scan(List.of(hostile), item -> item).issue(), text);
                assertFalse(query.test(hostile));
            }
        });
    }

    @Test void repeatedEmptyGroupsHugeCountsAndZeroWidthBranchProductsAreRejectedBeforeMatching() {
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            for (String text : List.of("/(?:){2147483647}/", "/(?:(?:){256}){256}/", "/(|)(|)(|)(|)$/",
                    "/(?=a)*/", "/a{999999999}/", "/(a)\\1/")) {
                var query = SearchQuery.compile(text);
                assertEquals(SearchQuery.Issue.REGEX_LIMIT, query.issue(), text);
                assertFalse(query.test(INGOT));
            }
        });
    }

    @Test void boundedCommonGroupQuantifiersClassesAndUnicodePropertiesRemainSupported() {
        var item = new SearchDocument("test:item", "Gold Ingot", "Test", List.of(), List.of());
        assertTrue(SearchQuery.compile("/^(iron|gold) ingots?$/").test(item));
        assertTrue(SearchQuery.compile("/gold(?: ingot)?/").test(item));
        assertTrue(SearchQuery.compile("/^[a-z]{1,6} \\p{L}+$/").test(item));
        assertTrue(SearchQuery.compile("/g(?:ol|il){1,2}d/").test(item));
    }

    @Test void wholeCatalogBudgetDiscardsAllPartialMatchesDeterministically() {
        var entries = new ArrayList<SearchDocument>();
        entries.add(new SearchDocument("test:match", "z", "Test", List.of(), List.of()));
        entries.addAll(Collections.nCopies(10_000, new SearchDocument("test:other", "a".repeat(512), "Test", List.of(), List.of())));
        var query = SearchQuery.compile("/z/");
        var result = query.scan(entries, item -> item);
        assertEquals(SearchQuery.Issue.REGEX_LIMIT, result.issue());
        assertTrue(result.items().isEmpty());
        assertEquals(SearchQuery.Issue.NONE, query.scan(List.of(entries.getFirst()), item -> item).issue());
    }

    @Test void emptyRegexIsExplicitWhileEmptyTextDoesNotEnableHighlightMatching() {
        assertFalse(SearchQuery.compile("").hasTerms());
        assertTrue(SearchQuery.compile("//").hasTerms());
        assertTrue(SearchQuery.compile("//").test(INGOT));
        assertTrue(SearchQuery.compile(" ").scan(List.of(INGOT, SWORD), item -> item).items().containsAll(List.of(INGOT, SWORD)));
    }
}
