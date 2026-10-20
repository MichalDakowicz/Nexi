package nexi.core.search;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class SearchSessionTest {
    private static final SearchDocument ITEM = new SearchDocument("test:sword", "Sword", "Example Tools",
            List.of("c:weapons"), List.of("Sharpness IV"));

    @Test void sharedTextSurvivesSuccessiveSurfaceCatalogsWithoutCachingTheirDocuments() {
        var session = new SearchSession(36);
        session.edit("$sharpness", false);
        assertEquals(List.of(ITEM), session.filter(List.of(ITEM), item -> item));
        assertTrue(session.filter(List.<SearchDocument>of(), item -> item).isEmpty());
        assertEquals("$sharpness", session.text());
        assertEquals(List.of(ITEM), session.filter(List.of(ITEM), item -> item));
    }

    @Test void optionsRecompileLiveButKeepTextHistoryAndHighlightChoice() {
        var session = new SearchSession(36);
        session.edit("sharpness", false);
        session.history().commit("iron");
        session.toggleHighlight();
        assertTrue(session.filter(List.of(ITEM), item -> item).isEmpty());
        int revision = session.revision();
        session.options(new SearchQuery.Options(false, false, true));
        assertTrue(session.revision() > revision);
        assertEquals(List.of(ITEM), session.filter(List.of(ITEM), item -> item));
        assertTrue(session.highlighting());
        assertEquals(List.of("iron"), session.history().entries());
        assertEquals("sharpness", session.text());
    }

    @Test void syntaxErrorsRecoverWithoutKeepingOldResultsOrDefeatingNegation() {
        var session = new SearchSession(36);
        session.edit("-/[a-/", false);
        assertTrue(session.filter(List.of(ITEM), item -> item).isEmpty());
        assertEquals(SearchQuery.Issue.INVALID_REGEX, session.feedback());
        session.edit("/sword/", false);
        assertEquals(List.of(ITEM), session.filter(List.of(ITEM), item -> item));
        assertEquals(SearchQuery.Issue.NONE, session.feedback());
    }

    @Test void historyNavigationRetainsDraftAcrossSharedQueryChanges() {
        var session = new SearchSession(36);
        session.history().commit("iron"); session.history().commit("gold");
        session.edit("draft", false);
        session.edit(session.history().previous(session.text()), true);
        assertEquals("gold", session.text());
        session.edit(session.history().next(session.text()), true);
        assertEquals("draft", session.text());
        session.edit("edited draft", false);
        session.edit(session.history().previous(session.text()), true);
        session.edit(session.history().next(session.text()), true);
        assertEquals("edited draft", session.text());
    }

    @Test void clearChangesOnlySearchAndEmptyQueryNeverRequiresInventoryActions() {
        var session = new SearchSession(36);
        session.edit("sword", false);
        session.history().commit(session.text());
        session.toggleHighlight();
        session.edit("", false);
        assertFalse(session.query().hasTerms());
        assertEquals(List.of(ITEM), session.filter(List.of(ITEM), item -> item));
        assertEquals(List.of("sword"), session.history().entries());
        assertTrue(session.highlighting());
    }
}
