package com.amalitech.odorides.verification;

import com.amalitech.odorides.SettlementException;
import com.amalitech.odorides.settlement.SettlementJob;
import com.amalitech.odorides.settlement.SettlementReport;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Runs the settlement many times and compares every result with the known-correct answer. */
public final class StressHarness {

    private static final int MAX_EXAMPLES = 10;

    private final Supplier<SettlementJob> jobs;
    private final CountingTripLogStore store;
    private final ExpectedResult expected;

    public StressHarness(
            Supplier<SettlementJob> jobs, CountingTripLogStore store, ExpectedResult expected) {
        this.jobs = jobs;
        this.store = store;
        this.expected = expected;
    }

    public StressResult run(int runs, int threads) {
        int wrongRuns = 0;
        int failedRuns = 0;
        List<String> examples = new ArrayList<>();
        for (int run = 0; run < runs; run++) {
            RunOutcome outcome = execute(run, threads);
            failedRuns += outcome.failed() ? 1 : 0;
            wrongRuns += outcome.wrong() ? 1 : 0;
            if (outcome.wrong() && examples.size() < MAX_EXAMPLES) {
                examples.add(outcome.description());
            }
        }
        return new StressResult(runs, threads, wrongRuns, failedRuns,
                store.readersOpened(), store.readersClosed(), examples);
    }

    private RunOutcome execute(int run, int threads) {
        try {
            SettlementReport report = jobs.get().run(threads);
            boolean wrong = !expected.matches(report);
            return new RunOutcome(false, wrong, wrong ? describe(run, report) : "");
        } catch (SettlementException e) {
            return new RunOutcome(true, true, "run " + run + ": the job failed: " + e.getMessage());
        }
    }

    private String describe(int run, SettlementReport report) {
        return "run " + run + ": grand " + report.totalPaid()
                + " (expected " + expected.grandTotal() + "), pool fares " + report.poolFares()
                + " (expected " + expected.poolFares() + "), pool settlement notes "
                + report.poolTripCount() + " (expected " + expected.poolTripCount() + ")";
    }

    private record RunOutcome(boolean failed, boolean wrong, String description) {
    }
}
