package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class AsyncTaskGateTest {
    @Test void disconnectCancelsLateReadbackWithoutCompletingNextWorldCapture() {
        var gate = new AsyncTaskGate();
        long oldWorld = gate.begin();
        gate.cancel();
        long newWorld = gate.begin();
        assertFalse(gate.current(oldWorld));
        assertFalse(gate.complete(oldWorld));
        assertTrue(gate.busy());
        assertTrue(gate.current(newWorld));
        assertTrue(gate.complete(newWorld));
        assertFalse(gate.busy());
    }
    @Test void duplicateCallbacksCannotReleaseAnotherActiveCapture() {
        var gate = new AsyncTaskGate();
        long first = gate.begin(); assertTrue(gate.complete(first));
        long second = gate.begin();
        assertFalse(gate.complete(first));
        assertTrue(gate.current(second));
        assertThrows(IllegalStateException.class, gate::begin);
    }
    @Test void repeatedCancellationDropsOwnershipEvenWithoutAnotherFrame() {
        var gate = new AsyncTaskGate();
        long ticket = gate.begin(); gate.cancel(); gate.cancel();
        assertFalse(gate.busy()); assertFalse(gate.current(ticket)); assertFalse(gate.complete(ticket));
    }
}
