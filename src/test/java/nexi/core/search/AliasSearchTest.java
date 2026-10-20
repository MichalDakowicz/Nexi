package nexi.core.search;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AliasSearchTest {
    private final SearchDocument document = new SearchDocument("minecraft:stick", "Stick", "Minecraft",
            List.of(), List.of(), List.of("Wooden Shaft", "Trzonek"));

    @Test void aliasesParticipateInPlainPhraseNegationAndRegex() {
        assertTrue(SearchQuery.compile("shaft").test(this.document));
        assertTrue(SearchQuery.compile("\"wooden shaft\"").test(this.document));
        assertTrue(SearchQuery.compile("/trzo.*/").test(this.document));
        assertFalse(SearchQuery.compile("-shaft").test(this.document));
    }

    @Test void explicitFieldsRemainIsolated() {
        assertFalse(SearchQuery.compile("$shaft").test(this.document));
        assertFalse(SearchQuery.compile("#shaft").test(this.document));
        assertFalse(SearchQuery.compile("@shaft").test(this.document));
    }
}
