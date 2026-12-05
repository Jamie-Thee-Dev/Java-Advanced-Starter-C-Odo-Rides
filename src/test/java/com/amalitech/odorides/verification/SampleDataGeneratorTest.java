package com.amalitech.odorides.verification;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.amalitech.odorides.logs.DirectoryTripLogStore;
import com.amalitech.odorides.logs.TripLogReader;
import com.amalitech.odorides.settlement.EarningsCalculator;
import com.amalitech.odorides.settlement.SettlementJob;
import com.amalitech.odorides.trip.TripParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SampleDataGeneratorTest {

    private static final int RECORDS_PER_FILE = 60;

    @TempDir
    Path directory;

    @Test
    void writesOneHundredAndFiftyLogsPlusTheExpectedFile() throws IOException {
        new SampleDataGenerator(directory).generate();

        assertAll(
                () -> assertEquals(150, countLogs()),
                () -> assertTrue(Files.exists(directory.resolve(ExpectedResult.FILE_NAME))));
    }

    @Test
    void writesSixtyRecordsInEveryLog() throws IOException {
        new SampleDataGenerator(directory).generate();

        try (Stream<Path> logs = Files.list(directory)) {
            for (Path log : logs.filter(path -> path.toString().endsWith(".log")).toList()) {
                assertEquals(RECORDS_PER_FILE, Files.readAllLines(log).size(), log.toString());
            }
        }
    }

    @Test
    void namesEachLogAfterItsNumberAndHour() throws IOException {
        new SampleDataGenerator(directory).generate();

        assertAll(
                () -> assertTrue(Files.exists(directory.resolve("trips_001_h06.log"))),
                () -> assertTrue(Files.exists(directory.resolve("trips_015_h20.log"))),
                () -> assertTrue(Files.exists(directory.resolve("trips_016_h06.log"))));
    }

    @Test
    void producesTheSameFilesEveryTime() throws IOException {
        Path other = Files.createDirectory(directory.resolve("other"));
        Path first = Files.createDirectory(directory.resolve("first"));

        new SampleDataGenerator(first).generate();
        new SampleDataGenerator(other).generate();

        assertEquals(Files.readString(first.resolve("trips_075_h20.log")),
                Files.readString(other.resolve("trips_075_h20.log")));
    }

    @Test
    void removesStaleLogsButLeavesOtherFilesAlone() throws IOException {
        Files.writeString(directory.resolve("stale.log"), "old");
        Files.writeString(directory.resolve("notes.txt"), "keep");

        new SampleDataGenerator(directory).generate();

        assertAll(
                () -> assertFalse(Files.exists(directory.resolve("stale.log"))),
                () -> assertTrue(Files.exists(directory.resolve("notes.txt"))));
    }

    @Test
    void writesTheExpectedAnswerThatItReturns() throws IOException {
        ExpectedResult returned = new SampleDataGenerator(directory).generate();

        assertEquals(returned,
                ExpectedResult.fromFile(directory.resolve(ExpectedResult.FILE_NAME)));
    }

    @Test
    void expectedAnswerMatchesWhatTheSettlementJobComputes() throws IOException {
        ExpectedResult expected = new SampleDataGenerator(directory).generate();
        SettlementJob job = new SettlementJob(
                new TripLogReader(new DirectoryTripLogStore(directory), new TripParser()),
                new EarningsCalculator());

        assertTrue(expected.matches(job.run(8)));
    }

    private long countLogs() throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(path -> path.toString().endsWith(".log")).count();
        }
    }
}
