package com.amalitech.odorides.settlement;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.amalitech.odorides.SettlementException;
import com.amalitech.odorides.trip.PoolTrip;
import com.amalitech.odorides.trip.StandardTrip;
import com.amalitech.odorides.trip.TripKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.IntConsumer;
import org.junit.jupiter.api.Test;

class SettlementLedgerTest {

    private static final int WRITER_THREADS = 16;
    private static final int TRIPS_PER_WRITER = 5_000;

    private final SettlementLedger ledger = new SettlementLedger(new EarningsCalculator());

    @Test
    void emptyLedgerReportsNothing() {
        SettlementReport report = ledger.snapshot(0, 0);

        assertAll(
                () -> assertEquals(0, report.earningsByDriver().size()),
                () -> assertEquals(0, report.poolFares()),
                () -> assertEquals(0, report.poolTripCount()),
                () -> assertEquals(0, report.totalPaid()));
    }

    @Test
    void addsEarningsOfSeveralTripsForTheSameDriver() {
        ledger.record(new StandardTrip("D1", "T1", 1000));
        ledger.record(new PoolTrip("D1", "T2", 1000));

        assertEquals(1500L, ledger.snapshot(1, 2).earningsByDriver().get("D1").longValue());
    }

    @Test
    void keepsDriversSeparate() {
        ledger.record(new StandardTrip("D1", "T1", 1000));
        ledger.record(new StandardTrip("D2", "T2", 2000));

        SettlementReport report = ledger.snapshot(1, 2);

        assertAll(
                () -> assertEquals(800L, report.earningsByDriver().get("D1").longValue()),
                () -> assertEquals(1600L, report.earningsByDriver().get("D2").longValue()));
    }

    @Test
    void standardTripDoesNotTouchThePoolReport() {
        ledger.record(new StandardTrip("D1", "T1", 1000));

        SettlementReport report = ledger.snapshot(1, 1);

        assertAll(
                () -> assertEquals(0, report.poolFares()),
                () -> assertEquals(0, report.poolTripCount()));
    }

    @Test
    void poolTripAddsItsFullFareAndOneNote() {
        ledger.record(new PoolTrip("D1", "T1", 1000));
        ledger.record(new PoolTrip("D2", "T2", 500));

        SettlementReport report = ledger.snapshot(1, 2);

        assertAll(
                () -> assertEquals(1500, report.poolFares()),
                () -> assertEquals(2, report.poolTripCount()));
    }

    @Test
    void sameSettlementNoteIsCountedOnce() {
        ledger.record(new PoolTrip("D1", "T1", 1000));
        ledger.record(new PoolTrip("D1", "T1", 1000));

        assertEquals(1, ledger.snapshot(1, 2).poolTripCount());
    }

    @Test
    void countsSettledTripsByKindAndListsKindsWithNoTrips() {
        ledger.record(new StandardTrip("D1", "T1", 1000));
        ledger.record(new StandardTrip("D1", "T2", 1000));
        ledger.record(new PoolTrip("D2", "T3", 1000));

        ControlTotals controls = ledger.snapshot(1, 3).controlTotals();

        assertEquals(Map.of(TripKind.STANDARD, 2L, TripKind.POOL, 1L), controls.tripsByKind());
    }

    @Test
    void keepsEveryKindInTheCountsEvenWhenNoneWereSettled() {
        ControlTotals controls = ledger.snapshot(0, 0).controlTotals();

        assertEquals(TripKind.values().length, controls.tripsByKind().size());
    }

    @Test
    void carriesTheLogAndRecordCountsIntoTheReport() {
        ledger.record(new StandardTrip("D1", "T1", 1000));

        ControlTotals controls = ledger.snapshot(7, 1).controlTotals();

        assertAll(
                () -> assertEquals(7, controls.logs()),
                () -> assertEquals(1, controls.records()));
    }

    @Test
    void refusesToReportWhenFewerTripsWereSettledThanRecordsRead() {
        ledger.record(new StandardTrip("D1", "T1", 1000));
        ledger.record(new StandardTrip("D1", "T2", 1000));

        SettlementException failure = assertThrows(SettlementException.class,
                () -> ledger.snapshot(1, 3));

        assertEquals("reconciliation failed: read 3 records but settled 2 trips",
                failure.getMessage());
    }

    @Test
    void refusesToReportWhenMoreTripsWereSettledThanRecordsRead() {
        ledger.record(new StandardTrip("D1", "T1", 1000));

        assertThrows(SettlementException.class, () -> ledger.snapshot(1, 0));
    }

    @Test
    void loseNoUpdatesWhenManyThreadsRecordTheSameDriver() {
        runConcurrently(index -> {
            for (int i = 0; i < TRIPS_PER_WRITER; i++) {
                ledger.record(new PoolTrip("D1", "T" + index + "-" + i, 1000));
            }
        });

        SettlementReport report = ledger.snapshot(1, (long) WRITER_THREADS * TRIPS_PER_WRITER);
        long trips = (long) WRITER_THREADS * TRIPS_PER_WRITER;

        assertAll(
                () -> assertEquals(trips * 700, report.totalPaid()),
                () -> assertEquals(trips * 1000, report.poolFares()),
                () -> assertEquals(trips, report.poolTripCount()));
    }

    private void runConcurrently(IntConsumer writer) {
        try (ExecutorService pool = Executors.newFixedThreadPool(WRITER_THREADS)) {
            List<CompletableFuture<Void>> writers = new ArrayList<>();
            for (int index = 0; index < WRITER_THREADS; index++) {
                int writerIndex = index;
                writers.add(CompletableFuture.runAsync(() -> writer.accept(writerIndex), pool));
            }
            writers.forEach(CompletableFuture::join);
        }
    }
}
