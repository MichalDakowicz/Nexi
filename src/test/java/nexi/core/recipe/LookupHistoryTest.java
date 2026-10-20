package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class LookupHistoryTest {
    private record Lookup(String item, String category, int page) {}

    @Test
    void nestedNavigationRestoresCategoryAndPage() {
        var history = new LookupHistory<Lookup>(64);
        var previous = new Lookup("iron", "smelting", 3);
        var next = new Lookup("ore", "crafting", 0);
        history.push(previous);
        history.push(next);
        assertEquals(next, history.back(new Lookup("current", "crafting", 0)).orElseThrow());
        assertEquals(previous, history.back(next).orElseThrow());
        assertTrue(history.back(previous).isEmpty());
    }

    @Test
    void capacityEvictsOldestLookupRatherThanNewest() {
        var history = new LookupHistory<String>(2);
        history.push("old");
        history.push("middle");
        history.push("new");
        assertEquals("new", history.back("current").orElseThrow());
        assertEquals("middle", history.back("new").orElseThrow());
        assertTrue(history.back("middle").isEmpty());
    }

    @Test
    void rejectsUnusableCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new LookupHistory<>(0));
    }

    @Test
    void backAndForwardRestoreUpdatedCategoryAndPage() {
        var history = new LookupHistory<Lookup>(64);
        var ore = new Lookup("ore", "smelting", 2);
        var ingot = new Lookup("ingot", "crafting", 4);
        var changedOre = new Lookup("ore", "blasting", 1);
        history.push(ore);
        assertEquals(ore, history.back(ingot).orElseThrow());
        assertTrue(history.canForward());
        assertEquals(ingot, history.forward(changedOre).orElseThrow());
        assertEquals(changedOre, history.back(ingot).orElseThrow());
    }

    @Test
    void newLookupAfterBackClearsOldForwardBranch() {
        var history = new LookupHistory<String>(3);
        history.push("first");
        assertEquals("first", history.back("old_branch").orElseThrow());
        history.push("first");
        assertFalse(history.canForward());
        assertTrue(history.forward("new_branch").isEmpty());
        assertEquals("first", history.back("new_branch").orElseThrow());
        assertEquals("new_branch", history.forward("first").orElseThrow());
    }

    @Test
    void emptyDirectionsDoNotCreateOrDiscardHistory() {
        var history = new LookupHistory<String>(1);
        assertTrue(history.forward("root").isEmpty());
        assertTrue(history.back("root").isEmpty());
        history.push("root");
        assertEquals("root", history.back("leaf").orElseThrow());
        assertTrue(history.back("root").isEmpty());
        assertEquals("leaf", history.forward("root").orElseThrow());
        assertFalse(history.canForward());
    }
}
