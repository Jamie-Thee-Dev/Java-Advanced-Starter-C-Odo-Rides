package com.amalitech.odorides.cli;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.amalitech.odorides.support.Oracle;
import com.amalitech.odorides.verification.ExpectedResult;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OdoRidesApplicationTest {

    private static final Path SAMPLE_DATA = Path.of("data");
    private static final int SAMPLE_FILES = 150;

    @TempDir
    Path directory;

    private final ByteArrayOutputStream stdout = new ByteArrayOutputStream();
    private final ByteArrayOutputStream stderr = new ByteArrayOutputStream();

    @Test
    void runReportsExactlyWhatTheIndependentOracleComputed() {
        int exitCode = application(SAMPLE_DATA).execute("run");

        assertAll(
                () -> assertEquals(OdoRidesApplication.EXIT_OK, exitCode),
                () -> assertEquals(Oracle.expectedRunReport(), lines(stdout)),
                () -> assertEquals(
                        List.of("reconciled: 9000 trips settled from 9000 records in 150 logs "
                                + "(STANDARD 8338, POOL 662)"),
                        lines(stderr)));
    }

    @Test
    void keepsTheReconciliationLineOutOfTheReportOnStandardOutput() {
        application(SAMPLE_DATA).execute("run");

        assertTrue(lines(stdout).stream().noneMatch(line -> line.startsWith("reconciled")));
    }

    @Test
    void runsTheJobWhenNoCommandIsGiven() {
        application(SAMPLE_DATA).execute();

        assertEquals(Oracle.expectedRunReport(), lines(stdout));
    }

    @Test
    void failsWithoutAnyReportWhenTheDataDirectoryIsMissing() {
        int exitCode = application(directory.resolve("missing")).execute("run");

        assertAll(
                () -> assertEquals(OdoRidesApplication.EXIT_FAILURE, exitCode),
                () -> assertEquals("", text(stdout)),
                () -> assertTrue(text(stderr).startsWith("odo-rides: ")));
    }

    @Test
    void failsWithoutAnyReportWhenALogHoldsAnUnknownTripType() throws IOException {
        Files.writeString(directory.resolve("trips_001.log"),
                "DRIVER_01,T1,STANDARD,1000\nDRIVER_01,T2,DELIVERY,5000\n");

        int exitCode = application(directory).execute("run");

        assertAll(
                () -> assertEquals(OdoRidesApplication.EXIT_FAILURE, exitCode),
                () -> assertEquals("", text(stdout)),
                () -> assertTrue(text(stderr).contains("DELIVERY")));
    }

    @Test
    void stressReportsEveryRunCorrectAndEveryReaderClosed() {
        int exitCode = application(SAMPLE_DATA).execute("stress", "5", "4");

        assertAll(
                () -> assertEquals(OdoRidesApplication.EXIT_OK, exitCode),
                () -> assertEquals(List.of(
                        "--- 5 runs on 4 threads: 0 wrong, 0 with a crashed worker, 5 correct",
                        "--- log readers opened: " + 5 * SAMPLE_FILES
                                + ", closed: " + 5 * SAMPLE_FILES),
                        lines(stdout)));
    }

    @Test
    void stressDefaultsToTwoHundredRunsOnSixteenThreads() throws IOException {
        Files.writeString(directory.resolve("trips_001.log"), "DRIVER_01,T1,STANDARD,1000\n");
        Files.writeString(directory.resolve(ExpectedResult.FILE_NAME), "800,0,0\n");

        application(directory).execute("stress");

        assertEquals("--- 200 runs on 16 threads: 0 wrong, 0 with a crashed worker, 200 correct",
                lines(stdout).get(0));
    }

    @Test
    void stressFailsWhenTheExpectedFileIsMissing() {
        int exitCode = application(directory).execute("stress");

        assertAll(
                () -> assertEquals(OdoRidesApplication.EXIT_FAILURE, exitCode),
                () -> assertTrue(text(stderr).startsWith("odo-rides: ")));
    }

    @Test
    void stressRejectsARunCountThatIsNotANumber() {
        int exitCode = application(SAMPLE_DATA).execute("stress", "many");

        assertAll(
                () -> assertEquals(OdoRidesApplication.EXIT_FAILURE, exitCode),
                () -> assertEquals("", text(stdout)));
    }

    @Test
    void generateWritesTheSampleFilesAndAnnouncesTheExpectedAnswer() throws IOException {
        int exitCode = application(directory).execute("generate");

        assertAll(
                () -> assertEquals(OdoRidesApplication.EXIT_OK, exitCode),
                () -> assertEquals(
                        "Generated 150 files. Expected: grand total 31961066, pool fares 2916834, "
                                + "662 pool settlement notes.",
                        lines(stdout).get(0)),
                () -> assertEquals(SAMPLE_FILES + 1, countFiles(directory)));
    }

    @Test
    void generateReproducesTheCommittedSampleDataByteForByte() throws IOException {
        application(directory).execute("generate");

        try (Stream<Path> committed = Files.list(SAMPLE_DATA)) {
            for (Path file : committed.toList()) {
                Path regenerated = directory.resolve(file.getFileName());
                assertEquals(Files.readString(file), Files.readString(regenerated),
                        "sample file differs: " + file.getFileName());
            }
        }
    }

    @Test
    void rejectsAnUnknownCommandInsteadOfRunningTheJob() {
        int exitCode = application(SAMPLE_DATA).execute("strss");

        assertAll(
                () -> assertEquals(OdoRidesApplication.EXIT_FAILURE, exitCode),
                () -> assertEquals("", text(stdout)),
                () -> assertTrue(text(stderr).contains("unknown command 'strss'")));
    }

    private OdoRidesApplication application(Path dataDirectory) {
        return new OdoRidesApplication(new PrintStream(stdout, true, StandardCharsets.UTF_8),
                new PrintStream(stderr, true, StandardCharsets.UTF_8), dataDirectory);
    }

    private long countFiles(Path folder) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.count();
        }
    }

    private String text(ByteArrayOutputStream stream) {
        return stream.toString(StandardCharsets.UTF_8);
    }

    private List<String> lines(ByteArrayOutputStream stream) {
        return text(stream).lines().toList();
    }
}
