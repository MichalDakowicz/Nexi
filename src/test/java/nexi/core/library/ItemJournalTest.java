package nexi.core.library;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;

class ItemJournalTest {
    private record Entry(String item, String components, String recipe, boolean uses) {
        boolean same(Entry other) {
            return this.item.equals(other.item) && this.components.equals(other.components)
                    && Objects.equals(this.recipe, other.recipe);
        }
    }

    private static Entry item(String name) { return new Entry(name, "", null, false); }

    @Test
    void togglesKeepPinOrderAndRemoveMatchingEntry() {
        var journal = new ItemJournal<Entry>(Entry::same, 3, 3);
        assertEquals(ItemJournal.Toggle.ADDED, journal.toggle(item("iron")));
        journal.toggle(item("gold"));
        assertEquals(ItemJournal.Toggle.REMOVED, journal.toggle(item("iron")));
        assertEquals(List.of(item("gold")), journal.favorites());
        journal.toggle(item("iron"));
        assertEquals(List.of(item("gold"), item("iron")), journal.favorites());
    }

    @Test
    void fullListRejectsNewPinWithoutEvictingExistingOne() {
        var journal = new ItemJournal<Entry>(Entry::same, 1, 3);
        journal.toggle(item("iron"));
        assertEquals(ItemJournal.Toggle.FULL, journal.toggle(item("gold")));
        assertEquals(List.of(item("iron")), journal.favorites());
        assertEquals(ItemJournal.Toggle.REMOVED, journal.toggle(item("iron")));
    }

    @Test
    void recentLookupMovesToFrontAndKeepsLatestModeWithoutDuplicate() {
        var journal = new ItemJournal<Entry>(Entry::same, 3, 2);
        journal.remember(item("iron"));
        journal.remember(item("gold"));
        var uses = new Entry("iron", "", null, true);
        journal.remember(uses);
        assertEquals(List.of(uses, item("gold")), journal.recent());
        journal.remember(item("copper"));
        assertEquals(List.of(item("copper"), uses), journal.recent());
    }

    @Test
    void componentVariantsAndDifferentRecipesRemainSeparate() {
        var journal = new ItemJournal<Entry>(Entry::same, 4, 4);
        var healing = new Entry("potion", "healing", null, false);
        var poison = new Entry("potion", "poison", null, false);
        var smelt = new Entry("iron", "", "smelting", false);
        var blast = new Entry("iron", "", "blasting", false);
        for (var entry : List.of(healing, poison, smelt, blast)) {
            journal.toggle(entry);
        }
        assertEquals(List.of(healing, poison, smelt, blast), journal.favorites());
        journal.toggle(smelt);
        assertEquals(List.of(healing, poison, blast), journal.favorites());
    }

    @Test
    void restoreDeduplicatesWithoutReversingPersistedOrderAndSnapshotsAreImmutable() {
        var journal = new ItemJournal<Entry>(Entry::same, 3, 2);
        journal.restore(List.of(item("iron"), item("iron"), item("gold")),
                List.of(item("copper"), item("gold"), item("iron")));
        var snapshot = journal.favorites();
        assertEquals(List.of(item("iron"), item("gold")), snapshot);
        assertEquals(List.of(item("copper"), item("gold")), journal.recent());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(item("copper")));
        journal.toggle(item("iron"));
        assertEquals(2, snapshot.size());
    }

    @Test
    void invalidLimitsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ItemJournal<>(Objects::equals, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new ItemJournal<>(Objects::equals, 1, 0));
    }

    @Test
    void filteredInsertionPreservesHiddenRowsAndExactAnchor() {
        var journal = new ItemJournal<Entry>(Entry::same, 8, 4);
        journal.restore(List.of(item("hidden-mod-item"), item("iron"), item("hidden-potion"), item("gold")), List.of());
        assertTrue(journal.insertBefore(item("copper"), item("gold")));
        assertEquals(List.of(item("hidden-mod-item"), item("iron"), item("hidden-potion"), item("copper"), item("gold")),
                journal.favorites());
    }

    @Test
    void reorderingAtCapacityDoesNotEvictOrDuplicateAndRecentIsIndependent() {
        var journal = new ItemJournal<Entry>(Entry::same, 3, 3);
        journal.restore(List.of(item("iron"), item("gold"), item("copper")), List.of(item("gold")));
        assertTrue(journal.insertBefore(item("copper"), item("iron")));
        assertEquals(List.of(item("copper"), item("iron"), item("gold")), journal.favorites());
        assertFalse(journal.insertBefore(item("diamond"), item("iron")));
        assertEquals(List.of(item("copper"), item("iron"), item("gold")), journal.favorites());
        assertEquals(List.of(item("gold")), journal.recent());
    }

    @Test
    void movingBeforeSelfIsStableAndEmptyOrStaleAnchorsAppend() {
        var journal = new ItemJournal<Entry>(Entry::same, 3, 3);
        journal.restore(List.of(item("iron"), item("gold")), List.of());
        journal.insertBefore(item("iron"), item("iron"));
        assertEquals(List.of(item("iron"), item("gold")), journal.favorites());
        journal.insertBefore(item("iron"), null);
        assertEquals(List.of(item("gold"), item("iron")), journal.favorites());
        journal.insertBefore(item("gold"), item("missing"));
        assertEquals(List.of(item("iron"), item("gold")), journal.favorites());
    }

    @Test
    void dragIdentityKeepsRecipeAndItemPinsAndComponentsSeparate() {
        var journal = new ItemJournal<Entry>(Entry::same, 5, 5);
        var smelt = new Entry("iron", "", "smelt/0", false);
        var blast = new Entry("iron", "", "blast/0", false);
        var named = new Entry("iron", "named", null, false);
        journal.restore(List.of(item("iron"), smelt, blast, named), List.of(smelt));
        journal.insertBefore(blast, item("iron"));
        assertTrue(journal.removeFavorite(smelt));
        assertFalse(journal.removeFavorite(smelt));
        assertEquals(List.of(blast, item("iron"), named), journal.favorites());
        assertEquals(List.of(smelt), journal.recent());
    }

    @Test
    void independentCraftHistoryIsNewestFirstAndBoundedWithoutChangingLookups() {
        var lookup = new ItemJournal<Entry>(Entry::same, 3, 3);
        var crafted = new ItemJournal<Entry>(Entry::same, 1, 2);
        lookup.toggle(item("gold"));
        lookup.remember(item("diamond"));
        crafted.remember(item("iron"));
        crafted.remember(item("copper"));
        crafted.remember(item("iron"));
        crafted.remember(item("gold"));
        assertEquals(List.of(item("gold"), item("iron")), crafted.recent());
        assertEquals(List.of(item("diamond")), lookup.recent());
        assertEquals(List.of(item("gold")), lookup.favorites());
    }

    @Test
    void randomMovesConserveEveryPinAndLimit() {
        var journal = new ItemJournal<Integer>(Objects::equals, 32, 4);
        List<Integer> pins = java.util.stream.IntStream.range(0, 32).boxed().toList();
        journal.restore(pins, List.of());
        var random = new java.util.Random(1781);
        for (int step = 0; step < 2000; step++) {
            int moved = random.nextInt(32);
            Integer anchor = random.nextBoolean() ? random.nextInt(32) : null;
            assertTrue(journal.insertBefore(moved, anchor));
            assertEquals(32, journal.favorites().size());
            assertEquals(new java.util.HashSet<>(pins), new java.util.HashSet<>(journal.favorites()));
            if (anchor != null && anchor != moved) {
                assertEquals(journal.favorites().indexOf(anchor) - 1, journal.favorites().indexOf(moved));
            }
        }
    }
}
