package com.amalitech.odorides.verification;

import java.util.ArrayList;
import java.util.List;

/** What a stress session found, printable in the same format the starter used. */
public record StressResult(
        int runs, int threads, int wrongRuns, int failedRuns,
        int readersOpened, int readersClosed, List<String> failureExamples) {

    public StressResult {
        failureExamples = List.copyOf(failureExamples);
    }

    public int correctRuns() {
        return runs - wrongRuns;
    }

    public List<String> lines() {
        List<String> lines = new ArrayList<>(failureExamples);
        lines.add("--- " + runs + " runs on " + threads + " threads: " + wrongRuns + " wrong, "
                + failedRuns + " with a crashed worker, " + correctRuns() + " correct");
        lines.add("--- log readers opened: " + readersOpened + ", closed: " + readersClosed);
        return lines;
    }
}
