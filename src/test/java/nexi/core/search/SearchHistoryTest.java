package nexi.core.search;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class SearchHistoryTest {
    @Test void commitsBoundedUniqueMostRecentQueriesWithoutChangingQuerySyntax() {
        var history = new SearchHistory(3);
        history.commit("iron"); history.commit("gold"); history.commit("/iron|gold/"); history.commit("gold");
        history.commit("  ");
        assertEquals(List.of("gold", "/iron|gold/", "iron"), history.entries());
        history.commit("$\"sharpness iv\"");
        assertEquals(List.of("$\"sharpness iv\"", "gold", "/iron|gold/"), history.entries());
        assertThrows(UnsupportedOperationException.class, () -> history.entries().clear());
    }

    @Test void upDownRestoreUncommittedDraftWithoutAddingItToHistory() {
        var history = new SearchHistory(3);
        history.commit("iron"); history.commit("gold");
        assertEquals("gold", history.previous("draft"));
        assertEquals("iron", history.previous("gold"));
        assertEquals("iron", history.previous("iron"));
        assertEquals("gold", history.next("iron"));
        assertEquals("draft", history.next("gold"));
        assertEquals(List.of("gold", "iron"), history.entries());
    }

    @Test void latestCommittedCurrentQueryIsSkippedAndRestoredOnDown() {
        var history = new SearchHistory(3);
        history.commit("iron"); history.commit("gold");
        assertEquals("iron", history.previous("gold"));
        assertEquals("gold", history.next("iron"));
        assertEquals("iron", history.previous("gold"));
    }

    @Test void emptyHistoryAndDirectionLimitsLeaveDraftUsable() {
        var history = new SearchHistory(1);
        assertEquals("draft", history.previous("draft"));
        assertEquals("draft", history.next("draft"));
        history.commit("iron");
        assertEquals("iron", history.previous("draft"));
        assertEquals("draft", history.next("iron"));
    }

    @Test void editingAndCommittingResetNavigationWithoutLosingPreviousEntries() {
        var history = new SearchHistory(3);
        history.commit("iron"); history.commit("gold");
        history.previous("draft");
        history.reset();
        assertEquals("gold", history.previous("new draft"));
        assertEquals("new draft", history.next("gold"));
        history.commit("edited");
        assertEquals(List.of("edited", "gold", "iron"), history.entries());
    }
}
