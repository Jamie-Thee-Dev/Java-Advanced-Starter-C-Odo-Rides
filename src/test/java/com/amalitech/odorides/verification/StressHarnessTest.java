package com.amalitech.odorides.verification;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.amalitech.odorides.logs.DirectoryTripLogStore;
import com.amalitech.odorides.logs.TripLogReader;
import com.amalitech.odorides.settlement.EarningsCalculator;
import com.amalitech.odorides.settlement.SettlementJob;
import com.amalitech.odorides.trip.TripParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StressHarnessTest {

    private static final ExpectedResult CORRECT = new ExpectedResult(1150, 500, 1);
    private static final int THREADS = 4;

    @TempDir
    Path directory;

    @Test
    void countsEveryRunCorrectWhenTheJobMatchesTheExpectedAnswer() throws IOException {
        StressResult result = stress(directory, CORRECT, 5);

        assertAll(
                () -> assertEquals(5, result.runs()),
                () -> assertEquals(0, result.wrongRuns()),
                () -> assertEquals(0, result.failedRuns()),
                () -> assertEquals(List.of(), result.failureExamples()));
    }

    @Test
    void reportsHowManyReadersWereOpenedAndClosed() throws IOException {
        StressResult result = stress(directory, CORRECT, 3);

        assertAll(
                () -> assertEquals(3, result.readersOpened()),
                () -> assertEquals(3, result.readersClosed()));
    }

    @Test
    void countsARunWrongWhenTheAnswerDiffersAndDescribesIt() throws IOException {
        StressResult result = stress(directory, new ExpectedResult(9999, 500, 1), 2);

        assertAll(
                () -> assertEquals(2, result.wrongRuns()),
                () -> assertEquals(0, result.failedRuns()),
                () -> assertEquals("run 0: grand 1150 (expected 9999), pool fares 500 "
                        + "(expected 500), pool settlement notes 1 (expected 1)",
                        result.failureExamples().get(0)));
    }

    @Test
    void showsAtMostTenFailureExamples() throws IOException {
        StressResult result = stress(directory, new ExpectedResult(9999, 500, 1), 15);

        assertAll(
                () -> assertEquals(15, result.wrongRuns()),
                () -> assertEquals(10, result.failureExamples().size()));
    }

    @Test
    void countsARunThatFailedAsBothFailedAndWrong() throws IOException {
        StressResult result = stress(directory.resolve("missing"), CORRECT, 2);

        assertAll(
                () -> assertEquals(2, result.failedRuns()),
                () -> assertEquals(2, result.wrongRuns()),
                () -> assertEquals(0, result.correctRuns()),
                () -> assertTrue(result.failureExamples().get(0).contains("the job failed")));
    }

    private StressResult stress(Path dataDirectory, ExpectedResult expected, int runs)
            throws IOException {
        Files.writeString(directory.resolve("trips_001.log"),
                "D1,T1,STANDARD,1000\nD2,T2,POOL,500\n");
        CountingTripLogStore store =
                new CountingTripLogStore(new DirectoryTripLogStore(dataDirectory));
        SettlementJob job = new SettlementJob(
                new TripLogReader(store, new TripParser()), new EarningsCalculator());
        return new StressHarness(() -> job, store, expected).run(runs, THREADS);
    }
}
