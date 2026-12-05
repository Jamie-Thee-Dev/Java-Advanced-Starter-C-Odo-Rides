package com.amalitech.odorides.verification;

import com.amalitech.odorides.trip.PoolTrip;
import com.amalitech.odorides.trip.StandardTrip;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Writes the reproducible sample data and works out its expected answer. Use one instance per
 * generation: it keeps running totals. The earnings percentages are written out again here on
 * purpose, so the expected answer stays independent of the rules it is meant to check.
 */
public final class SampleDataGenerator {

    public static final int FILES = 150;

    private static final int RECORDS_PER_FILE = 60;
    private static final long SEED = 42;
    private static final int DRIVERS = 12;
    private static final int POOL_ONE_IN = 14;
    private static final int MINIMUM_FARE = 1500;
    private static final int FARE_SPREAD = 6000;
    private static final int FIRST_HOUR = 6;
    private static final int HOURS_PER_DAY_SHIFT = 15;
    private static final int STANDARD_PERCENT = 80;
    private static final int POOL_PERCENT = 70;
    private static final int PERCENT_DIVISOR = 100;

    private final Path directory;
    private final Random random = new Random(SEED);
    private final Set<String> expectedPoolNotes = new HashSet<>();
    private long expectedGrandTotal;
    private long expectedPoolFares;

    public SampleDataGenerator(Path directory) {
        this.directory = directory;
    }

    public ExpectedResult generate() throws IOException {
        Files.createDirectories(directory);
        deleteExistingLogs();
        for (int fileIndex = 0; fileIndex < FILES; fileIndex++) {
            writeLog(fileIndex);
        }
        ExpectedResult expected =
                new ExpectedResult(expectedGrandTotal, expectedPoolFares, expectedPoolNotes.size());
        Files.writeString(directory.resolve(ExpectedResult.FILE_NAME), expected.toLine() + "\n");
        return expected;
    }

    private void deleteExistingLogs() throws IOException {
        try (DirectoryStream<Path> logs = Files.newDirectoryStream(directory, "*.log")) {
            for (Path log : logs) {
                Files.delete(log);
            }
        }
    }

    private void writeLog(int fileIndex) throws IOException {
        StringBuilder content = new StringBuilder();
        for (int recordIndex = 0; recordIndex < RECORDS_PER_FILE; recordIndex++) {
            content.append(recordLine(fileIndex, recordIndex)).append('\n');
        }
        int hour = fileIndex % HOURS_PER_DAY_SHIFT + FIRST_HOUR;
        String name = String.format(Locale.ROOT, "trips_%03d_h%02d.log", fileIndex + 1, hour);
        Files.writeString(directory.resolve(name), content.toString());
    }

    private String recordLine(int fileIndex, int recordIndex) {
        String driverId = String.format(Locale.ROOT, "DRIVER_%02d", random.nextInt(DRIVERS) + 1);
        String tripId = String.format(Locale.ROOT, "T%03d-%02d", fileIndex + 1, recordIndex + 1);
        long fare = MINIMUM_FARE + random.nextInt(FARE_SPREAD);
        if (random.nextInt(POOL_ONE_IN) == 0) {
            return poolLine(new PoolTrip(driverId, tripId, fare));
        }
        return standardLine(new StandardTrip(driverId, tripId, fare));
    }

    private String standardLine(StandardTrip trip) {
        expectedGrandTotal += trip.farePesewas() * STANDARD_PERCENT / PERCENT_DIVISOR;
        return trip.driverId() + "," + trip.tripId() + ",STANDARD," + trip.farePesewas();
    }

    private String poolLine(PoolTrip trip) {
        expectedGrandTotal += trip.farePesewas() * POOL_PERCENT / PERCENT_DIVISOR;
        expectedPoolFares += trip.farePesewas();
        expectedPoolNotes.add("Pool trip " + trip.tripId() + " for " + trip.driverId()
                + ": fare " + trip.farePesewas() + ", driver share " + POOL_PERCENT + "%");
        return trip.driverId() + "," + trip.tripId() + ",POOL," + trip.farePesewas();
    }
}
