package com.amalitech.odorides.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.amalitech.odorides.settlement.ControlTotals;
import com.amalitech.odorides.settlement.SettlementReport;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExpectedResultTest {

    private static final ControlTotals NO_CONTROLS = new ControlTotals(0, 0, Map.of());
    private static final SettlementReport REPORT =
            new SettlementReport(Map.of("D1", 800L, "D2", 350L), 500, 1, NO_CONTROLS);

    @TempDir
    Path directory;

    @Test
    void parsesThreeCommaSeparatedValues() {
        assertEquals(new ExpectedResult(31961066, 2916834, 662),
                ExpectedResult.parse("31961066,2916834,662"));
    }

    @Test
    void ignoresTheTrailingNewlineOfAFile() {
        assertEquals(new ExpectedResult(1, 2, 3), ExpectedResult.parse("1,2,3\n"));
    }

    @Test
    void writesBackWhatItParses() {
        assertEquals("31961066,2916834,662", ExpectedResult.parse("31961066,2916834,662").toLine());
    }

    @Test
    void rejectsTooFewValues() {
        assertThrows(IllegalArgumentException.class, () -> ExpectedResult.parse("1,2"));
    }

    @Test
    void rejectsValuesThatAreNotNumbers() {
        assertThrows(IllegalArgumentException.class, () -> ExpectedResult.parse("1,two,3"));
    }

    @Test
    void readsTheAnswerFromAFile() throws IOException {
        Path file = directory.resolve(ExpectedResult.FILE_NAME);
        Files.writeString(file, "10,20,3\n");

        assertEquals(new ExpectedResult(10, 20, 3), ExpectedResult.fromFile(file));
    }

    @Test
    void matchesAReportWithTheSameTotalsAndNotes() {
        assertTrue(new ExpectedResult(1150, 500, 1).matches(REPORT));
    }

    @Test
    void doesNotMatchWhenTheGrandTotalDiffers() {
        assertFalse(new ExpectedResult(1149, 500, 1).matches(REPORT));
    }

    @Test
    void doesNotMatchWhenThePoolFaresDiffer() {
        assertFalse(new ExpectedResult(1150, 499, 1).matches(REPORT));
    }

    @Test
    void doesNotMatchWhenThePoolNoteCountDiffers() {
        assertFalse(new ExpectedResult(1150, 500, 2).matches(REPORT));
    }
}
