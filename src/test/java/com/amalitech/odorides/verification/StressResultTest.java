package com.amalitech.odorides.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class StressResultTest {

    @Test
    void printsTheSameSummaryLinesAsTheStarter() {
        StressResult result = new StressResult(200, 16, 56, 53, 30000, 29990, List.of());

        assertEquals(List.of(
                "--- 200 runs on 16 threads: 56 wrong, 53 with a crashed worker, 144 correct",
                "--- log readers opened: 30000, closed: 29990"),
                result.lines());
    }

    @Test
    void printsFailureExamplesBeforeTheSummary() {
        StressResult result = new StressResult(1, 2, 1, 0, 3, 3, List.of("run 0: grand 1"));

        assertEquals("run 0: grand 1", result.lines().get(0));
    }

    @Test
    void countsRunsThatWereNotWrongAsCorrect() {
        assertEquals(7, new StressResult(10, 2, 3, 0, 0, 0, List.of()).correctRuns());
    }

    @Test
    void keepsItsOwnCopyOfTheExamples() {
        List<String> examples = new ArrayList<>(List.of("run 0"));
        StressResult result = new StressResult(1, 1, 1, 0, 0, 0, examples);

        examples.add("run 1");

        assertEquals(List.of("run 0"), result.failureExamples());
    }

    @Test
    void doesNotAllowTheExamplesToBeChanged() {
        StressResult result = new StressResult(1, 1, 1, 0, 0, 0, List.of("run 0"));

        assertThrows(UnsupportedOperationException.class,
                () -> result.failureExamples().add("run 1"));
    }
}
