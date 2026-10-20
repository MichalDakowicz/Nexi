package nexi.core.recipe;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IncrementalFilterTest {
    @Test void largeCatalogNeverExceedsSliceBudgetAndEventuallyPublishesEveryMatch() {
        var scan = new IncrementalFilter<Integer>();
        scan.restart(IntStream.range(0, 10_000).boxed().toList(), false);
        int processed = 0;
        while (scan.scanning()) {
            int count = scan.step(12, value -> value % 3 == 0);
            assertTrue(count <= 12);
            processed += count;
        }
        assertEquals(10_000, processed);
        assertEquals(3334, scan.publish().size());
        assertEquals(9999, scan.publish().getLast());
    }

    @Test void changedStockDropsStaleResultsImmediatelyAndNeverRetainsPriorPendingRows() {
        var scan = new IncrementalFilter<String>();
        scan.restart(List.of("old-a", "old-b"), false);
        scan.step(1, ignored -> true);
        assertEquals(List.of("old-a"), scan.publish());
        scan.restart(List.of("new"), false);
        assertTrue(scan.publish().isEmpty());
        scan.step(12, ignored -> true);
        assertEquals(List.of("new"), scan.publish());
    }

    @Test void unchangedStockRescanReplacesAtomicallyWithoutSidebarFlicker() {
        var scan = new IncrementalFilter<Integer>();
        scan.restart(List.of(1, 2), false);
        scan.step(2, ignored -> true);
        assertEquals(List.of(1, 2), scan.publish());
        scan.restart(List.of(3, 4), true);
        scan.step(1, ignored -> true);
        assertEquals(List.of(1, 2), scan.publish());
        scan.step(1, ignored -> true);
        assertEquals(List.of(3, 4), scan.publish());
    }

    @Test void badCustomHandlerOmitsOnlyItsCandidateAndSnapshotsStayImmutable() {
        var scan = new IncrementalFilter<Integer>();
        scan.restart(List.of(1, 2, 3), false);
        scan.step(3, value -> { if (value == 2) throw new IllegalStateException("custom handler"); return true; });
        assertEquals(List.of(1, 3), scan.publish());
        assertThrows(UnsupportedOperationException.class, () -> scan.publish().clear());
    }

    @Test void clearReleasesPreviousCatalogAndCannotPublishOldWorldRows() {
        var scan = new IncrementalFilter<Integer>();
        scan.restart(List.of(1, 2, 3), false);
        scan.step(1, ignored -> true);
        scan.restart(List.of(), false);
        assertFalse(scan.scanning());
        assertTrue(scan.publish().isEmpty());
        assertEquals(0, scan.step(10, ignored -> true));
        assertThrows(IllegalArgumentException.class, () -> scan.step(0, ignored -> true));
    }
}
