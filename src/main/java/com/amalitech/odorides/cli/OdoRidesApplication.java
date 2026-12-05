package com.amalitech.odorides.cli;

import com.amalitech.odorides.SettlementException;
import com.amalitech.odorides.logs.DirectoryTripLogStore;
import com.amalitech.odorides.logs.TripLogReader;
import com.amalitech.odorides.logs.TripLogStore;
import com.amalitech.odorides.settlement.EarningsCalculator;
import com.amalitech.odorides.settlement.SettlementJob;
import com.amalitech.odorides.settlement.SettlementReport;
import com.amalitech.odorides.trip.TripParser;
import com.amalitech.odorides.verification.CountingTripLogStore;
import com.amalitech.odorides.verification.ExpectedResult;
import com.amalitech.odorides.verification.SampleDataGenerator;
import com.amalitech.odorides.verification.StressHarness;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;

/**
 * Command line entry point and composition root: {@code run}, {@code stress [runs [threads]]}
 * and {@code generate}. The report goes to standard output; every failure goes to standard
 * error with a non-zero exit code, so a partial report can never be mistaken for a good one.
 */
public final class OdoRidesApplication {

    static final int EXIT_OK = 0;
    static final int EXIT_FAILURE = 1;

    private static final Path DATA_DIRECTORY = Path.of("data");
    private static final int RUN_THREADS = 8;
    private static final int DEFAULT_STRESS_RUNS = 200;
    private static final int DEFAULT_STRESS_THREADS = 16;
    private static final int RUNS_ARGUMENT = 1;
    private static final int THREADS_ARGUMENT = 2;

    private final PrintStream out;
    private final PrintStream err;
    private final Path dataDirectory;

    public OdoRidesApplication(PrintStream out, PrintStream err, Path dataDirectory) {
        this.out = out;
        this.err = err;
        this.dataDirectory = dataDirectory;
    }

    public static void main(String[] args) {
        OdoRidesApplication application =
                new OdoRidesApplication(System.out, System.err, DATA_DIRECTORY);
        System.exit(application.execute(args));
    }

    public int execute(String... args) {
        try {
            dispatch(args);
            return EXIT_OK;
        } catch (SettlementException | IOException | IllegalArgumentException e) {
            err.println("odo-rides: " + e.getMessage());
            return EXIT_FAILURE;
        }
    }

    private void dispatch(String[] args) throws IOException {
        String command = args.length > 0 ? args[0] : "run";
        switch (command) {
            case "run" -> run();
            case "stress" -> stress(args);
            case "generate" -> generate();
            default -> throw new IllegalArgumentException(
                    "unknown command '" + command + "' (use run, stress or generate)");
        }
    }

    private void run() {
        SettlementReport report = newJob(new DirectoryTripLogStore(dataDirectory)).run(RUN_THREADS);
        ReportFormatter formatter = new ReportFormatter();
        formatter.format(report).forEach(out::println);
        err.println(formatter.reconciliation(report.controlTotals()));
    }

    private void stress(String[] args) throws IOException {
        int runs = intArgument(args, RUNS_ARGUMENT, DEFAULT_STRESS_RUNS);
        int threads = intArgument(args, THREADS_ARGUMENT, DEFAULT_STRESS_THREADS);
        CountingTripLogStore store =
                new CountingTripLogStore(new DirectoryTripLogStore(dataDirectory));
        ExpectedResult expected =
                ExpectedResult.fromFile(dataDirectory.resolve(ExpectedResult.FILE_NAME));
        StressHarness harness = new StressHarness(() -> newJob(store), store, expected);
        harness.run(runs, threads).lines().forEach(out::println);
    }

    private void generate() throws IOException {
        ExpectedResult expected = new SampleDataGenerator(dataDirectory).generate();
        out.println("Generated " + SampleDataGenerator.FILES + " files. Expected: grand total "
                + expected.grandTotal() + ", pool fares " + expected.poolFares() + ", "
                + expected.poolTripCount() + " pool settlement notes.");
    }

    private int intArgument(String[] args, int position, int fallback) {
        return args.length > position ? Integer.parseInt(args[position]) : fallback;
    }

    private SettlementJob newJob(TripLogStore store) {
        return new SettlementJob(
                new TripLogReader(store, new TripParser()), new EarningsCalculator());
    }
}
