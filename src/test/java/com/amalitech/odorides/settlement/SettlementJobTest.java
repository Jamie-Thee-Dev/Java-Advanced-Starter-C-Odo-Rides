package com.amalitech.odorides.settlement;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.amalitech.odorides.SettlementException;
import com.amalitech.odorides.logs.DirectoryTripLogStore;
import com.amalitech.odorides.logs.TripLogReader;
import com.amalitech.odorides.logs.TripLogStore;
import com.amalitech.odorides.support.Readers;
import com.amalitech.odorides.trip.TripKind;
import com.amalitech.odorides.trip.TripParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettlementJobTest {

    private static final Path FIRST_LOG = Path.of("trips_001.log");
    private static final Path SECOND_LOG = Path.of("trips_002.log");
    private static final int THREADS = 4;

    @TempDir
    Path directory;

    private final TripLogStore store = mock(TripLogStore.class);

    @Test
    void settlesEveryLogIntoOneReport() throws IOException {
        givenTwoValidLogs();

        SettlementReport report = jobOver(store).run(THREADS);

        assertAll(
                () -> assertEquals(1500L, report.earningsByDriver().get("D1").longValue()),
                () -> assertEquals(350L, report.earningsByDriver().get("D2").longValue()),
                () -> assertEquals(1500, report.poolFares()),
                () -> assertEquals(2, report.poolTripCount()),
                () -> assertEquals(1850, report.totalPaid()));
    }

    @Test
    void reconcilesRecordsReadAgainstTripsSettledByKind() throws IOException {
        givenTwoValidLogs();

        ControlTotals controls = jobOver(store).run(THREADS).controlTotals();

        assertAll(
                () -> assertEquals(2, controls.logs()),
                () -> assertEquals(3, controls.records()),
                () -> assertEquals(3, controls.settledTrips()),
                () -> assertEquals(Map.of(TripKind.STANDARD, 1L, TripKind.POOL, 2L),
                        controls.tripsByKind()));
    }

    @Test
    void opensEveryLogItWasGiven() throws IOException {
        givenTwoValidLogs();

        jobOver(store).run(THREADS);

        verify(store).open(FIRST_LOG);
        verify(store).open(SECOND_LOG);
    }

    @Test
    void reportsNothingWhenThereAreNoLogs() throws IOException {
        when(store.listLogs()).thenReturn(List.of());

        SettlementReport report = jobOver(store).run(THREADS);

        assertEquals(0, report.totalPaid());
    }

    @Test
    void failsInsteadOfReportingWhenOneLogCannotBeOpened() throws IOException {
        when(store.listLogs()).thenReturn(List.of(FIRST_LOG, SECOND_LOG));
        when(store.open(FIRST_LOG)).thenReturn(Readers.ofLines("D1,T1,STANDARD,1000"));
        when(store.open(SECOND_LOG)).thenThrow(new IOException("Too many open files"));

        SettlementException failure = assertThrows(SettlementException.class,
                () -> jobOver(store).run(THREADS));

        assertTrue(failure.getMessage().contains(SECOND_LOG.toString()));
    }

    @Test
    void failsInsteadOfDroppingAnUnknownTripType() throws IOException {
        when(store.listLogs()).thenReturn(List.of(FIRST_LOG));
        when(store.open(FIRST_LOG)).thenReturn(Readers.ofLines("D1,T1,DELIVERY,5000"));

        SettlementException failure = assertThrows(SettlementException.class,
                () -> jobOver(store).run(THREADS));

        assertTrue(failure.getMessage().contains("DELIVERY"));
    }

    @Test
    void failsInsteadOfSkippingAMalformedLine() throws IOException {
        when(store.listLogs()).thenReturn(List.of(FIRST_LOG));
        when(store.open(FIRST_LOG)).thenReturn(Readers.ofLines("D1,T1,STANDARD,1000", "D1,T2"));

        SettlementException failure = assertThrows(SettlementException.class,
                () -> jobOver(store).run(THREADS));

        assertTrue(failure.getMessage().contains(FIRST_LOG + ":2"));
    }

    @Test
    void failsWhenTheLogsCannotBeListed() throws IOException {
        when(store.listLogs()).thenThrow(new IOException("no such directory"));

        assertThrows(SettlementException.class, () -> jobOver(store).run(THREADS));
    }

    @Test
    void rejectsAThreadCountOfZero() throws IOException {
        givenTwoValidLogs();

        assertThrows(IllegalArgumentException.class, () -> jobOver(store).run(0));
    }

    @Test
    void givesTheSameReportOnOneThreadAsOnManyThreads() throws IOException {
        writeLog("trips_001.log", "D1,T1,STANDARD,1001", "D2,T2,POOL,2002");
        writeLog("trips_002.log", "D1,T3,POOL,3003", "D3,T4,STANDARD,4004");
        writeLog("trips_003.log", "D2,T5,STANDARD,5005");
        SettlementJob job = jobOver(new DirectoryTripLogStore(directory));

        assertEquals(job.run(1), job.run(THREADS));
    }

    @Test
    void doesNotCarryTotalsOverFromAPreviousRun() throws IOException {
        writeLog("trips_001.log", "D1,T1,POOL,1000");
        SettlementJob job = jobOver(new DirectoryTripLogStore(directory));

        SettlementReport first = job.run(THREADS);
        SettlementReport second = job.run(THREADS);

        assertEquals(first, second);
    }

    @Test
    void failsWithATimeoutWhenALogNeverFinishesReading() {
        SettlementJob job = new SettlementJob(
                new TripLogReader(new BlockingStore(), new TripParser()),
                new EarningsCalculator(), Duration.ofMillis(100));

        SettlementException failure = assertThrows(SettlementException.class,
                () -> job.run(THREADS));

        assertTrue(failure.getMessage().contains("did not finish"));
    }

    @Test
    void keepsTheInterruptFlagWhenTheCallingThreadIsInterrupted() {
        SettlementJob job = jobOver(new BlockingStore());
        Thread.currentThread().interrupt();

        SettlementException failure = assertThrows(SettlementException.class,
                () -> job.run(THREADS));

        assertAll(
                () -> assertTrue(Thread.interrupted(), "interrupt flag must survive"),
                () -> assertInstanceOf(InterruptedException.class, failure.getCause()));
    }

    private void givenTwoValidLogs() throws IOException {
        when(store.listLogs()).thenReturn(List.of(FIRST_LOG, SECOND_LOG));
        when(store.open(FIRST_LOG))
                .thenReturn(Readers.ofLines("D1,T1,STANDARD,1000", "D2,T2,POOL,500"));
        when(store.open(SECOND_LOG)).thenReturn(Readers.ofLines("D1,T3,POOL,1000"));
    }

    private void writeLog(String name, String... lines) throws IOException {
        Files.write(directory.resolve(name), List.of(lines));
    }

    private SettlementJob jobOver(TripLogStore logs) {
        return new SettlementJob(new TripLogReader(logs, new TripParser()),
                new EarningsCalculator());
    }

    /** One log whose reader never becomes available, until its thread is interrupted. */
    private static final class BlockingStore implements TripLogStore {

        @Override
        public List<Path> listLogs() {
            return List.of(FIRST_LOG);
        }

        @Override
        public BufferedReader open(Path log) throws IOException {
            try {
                new CountDownLatch(1).await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("interrupted while waiting for " + log, e);
            }
            return Readers.ofLines();
        }
    }
}
