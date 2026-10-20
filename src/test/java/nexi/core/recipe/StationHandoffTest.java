package nexi.core.recipe;

import java.util.List;
import nexi.core.recipe.StationHandoff.Candidate;
import nexi.core.recipe.StationHandoff.Step;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StationHandoffTest {
    @Test
    void keepsMatchingSelectedStationInsteadOfChoosingAnotherFurnace() {
        assertEquals(40, StationHandoff.choose(List.of(new Candidate<>(1, 20, "furnace", true, true),
                new Candidate<>(2, 40, "furnace", true, true)), "furnace", 40).orElseThrow());
    }

    @Test
    void choosesDeterministicallyAndRequiresExactLoadedLinkedType() {
        var rows = List.of(new Candidate<>(0, 10, "smoker", true, true),
                new Candidate<>(1, 11, "furnace", false, true), new Candidate<>(2, 12, "furnace", true, false),
                new Candidate<>(9, 90, "furnace", true, true), new Candidate<>(3, 30, "furnace", true, true));
        assertEquals(30, StationHandoff.choose(rows, "furnace", 10).orElseThrow());
        assertEquals(30, StationHandoff.choose(rows.reversed(), "furnace", 11).orElseThrow());
        assertTrue(StationHandoff.choose(rows, "blast furnace", 10).isEmpty());
        assertTrue(StationHandoff.choose(List.of(), "furnace", 10).isEmpty());
    }

    @Test
    void waitsForNativeCloseAndTwoTargetSnapshotsThenFillsOnce() {
        var handoff = new StationHandoff(10, 20, 100, 1000);
        assertEquals(Step.WAIT, handoff.observe(true, 10, false, 101));
        assertEquals(Step.WAIT, handoff.observe(true, StationHandoff.HOME, false, 102));
        assertEquals(Step.WAIT, handoff.observe(true, 20, true, 103));
        assertEquals(Step.FILL, handoff.observe(true, 20, true, 104));
        assertEquals(Step.CANCEL, handoff.observe(true, 20, true, 105));
    }

    @Test
    void homeIsAcknowledgedTargetForCrafting() {
        var handoff = new StationHandoff(10, StationHandoff.HOME, 0, 1000);
        assertEquals(Step.WAIT, handoff.observe(true, 10, false, 1));
        assertEquals(Step.WAIT, handoff.observe(true, StationHandoff.HOME, true, 2));
        assertEquals(Step.FILL, handoff.observe(true, StationHandoff.HOME, true, 3));
    }

    @Test
    void changedHostOrUnexpectedPageCancelsPermanently() {
        var host = new StationHandoff(10, 20, 0, 1000);
        assertEquals(Step.CANCEL, host.observe(false, 20, true, 1));
        assertEquals(Step.CANCEL, host.observe(true, 20, true, 2));
        var manual = new StationHandoff(10, 20, 0, 1000);
        assertEquals(Step.CANCEL, manual.observe(true, 30, true, 1));
        assertEquals(Step.CANCEL, manual.observe(true, 20, true, 2));
    }

    @Test
    void leavingAcknowledgedTargetOrReceivingWrongTypeCancels() {
        var leave = new StationHandoff(10, 20, 0, 1000);
        assertEquals(Step.WAIT, leave.observe(true, 20, true, 1));
        assertEquals(Step.CANCEL, leave.observe(true, StationHandoff.HOME, false, 2));
        var changedBlock = new StationHandoff(10, 20, 0, 1000);
        assertEquals(Step.CANCEL, changedBlock.observe(true, 20, false, 1));
    }

    @Test
    void timeoutNeverFillsLateAndInvalidTimeoutRejects() {
        var handoff = new StationHandoff(10, 20, 100, 50);
        assertEquals(Step.WAIT, handoff.observe(true, 10, false, 149));
        assertEquals(Step.TIMEOUT, handoff.observe(true, 20, true, 150));
        assertEquals(Step.CANCEL, handoff.observe(true, 20, true, 151));
        assertThrows(IllegalArgumentException.class, () -> new StationHandoff(10, 20, 0, 0));
    }
}
