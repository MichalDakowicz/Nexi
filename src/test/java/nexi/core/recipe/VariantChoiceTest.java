package nexi.core.recipe;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VariantChoiceTest {
    @Test void preservesMostStockedOrderWhenFirstJointChoiceAssemblesExactOutput() {
        assertEquals(List.of("oak", "iron"), VariantChoice.choose(List.of(List.of("oak", "birch"), List.of("iron", "gold")),
                ignored -> true, 10).orElseThrow());
    }

    @Test void triesJointAlternativesWhenFirstNativeAssemblyHasWrongComponents() {
        assertEquals(List.of("plain", "gold"), VariantChoice.choose(List.of(List.of("named", "plain"), List.of("iron", "gold")),
                value -> value.equals(List.of("plain", "gold")), 10).orElseThrow());
    }

    @Test void fixedUserVariantNeverSilentlySubstitutesAnotherVariant() {
        assertTrue(VariantChoice.choose(List.of(List.of("named"), List.of("iron", "gold")), value -> value.getFirst().equals("plain"), 10).isEmpty());
    }

    @Test void workLimitAndEmptySlotsRefuseWithoutPartialSelection() {
        var count = new AtomicInteger();
        assertTrue(VariantChoice.choose(List.of(List.of(1, 2, 3), List.of(1, 2, 3)), value -> { count.incrementAndGet(); return false; }, 4).isEmpty());
        assertEquals(4, count.get());
        assertTrue(VariantChoice.choose(List.of(List.of("a"), List.of()), ignored -> true, 4).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> VariantChoice.choose(List.of(), ignored -> true, 0));
    }

    @Test void selectedSnapshotCannotBeMutatedByLaterEnumeration() {
        var chosen = VariantChoice.choose(List.of(List.of("a", "b")), value -> value.getFirst().equals("b"), 2).orElseThrow();
        assertEquals(List.of("b"), chosen);
        assertThrows(UnsupportedOperationException.class, () -> chosen.clear());
    }
}
