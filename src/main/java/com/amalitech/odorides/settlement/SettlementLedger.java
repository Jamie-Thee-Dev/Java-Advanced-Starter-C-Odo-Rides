package com.amalitech.odorides.settlement;

import com.amalitech.odorides.SettlementException;
import com.amalitech.odorides.trip.PoolTrip;
import com.amalitech.odorides.trip.StandardTrip;
import com.amalitech.odorides.trip.Trip;
import com.amalitech.odorides.trip.TripKind;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Running tallies for one settlement run, safe to update from many threads at once.
 * Each update is a single atomic operation, so threads never block each other for long.
 * Call {@link #snapshot} only after every writer has finished.
 */
public final class SettlementLedger {

    private final EarningsCalculator calculator;
    private final ConcurrentMap<String, Long> earningsByDriver = new ConcurrentHashMap<>();
    private final LongAdder poolFares = new LongAdder();
    private final Set<String> poolNotes = ConcurrentHashMap.newKeySet();
    private final Map<TripKind, LongAdder> settledByKind = new EnumMap<>(TripKind.class);

    public SettlementLedger(EarningsCalculator calculator) {
        this.calculator = calculator;
        for (TripKind kind : TripKind.values()) {
            settledByKind.put(kind, new LongAdder());
        }
    }

    public void record(Trip trip) {
        earningsByDriver.merge(trip.driverId(), calculator.driverEarnings(trip), Long::sum);
        settledByKind.get(trip.kind()).increment();
        switch (trip) {
            // Standard trips feed no side report; naming the case keeps this switch exhaustive.
            case StandardTrip standard -> { }
            case PoolTrip pool -> recordPool(pool);
        }
    }

    /**
     * Builds the report, but only if every record that was read has been settled.
     *
     * @throws SettlementException when the records read and the trips settled disagree
     */
    public SettlementReport snapshot(int logs, long recordsRead) {
        ControlTotals controls = new ControlTotals(logs, recordsRead, settledCounts());
        if (controls.settledTrips() != recordsRead) {
            throw new SettlementException("reconciliation failed: read " + recordsRead
                    + " records but settled " + controls.settledTrips() + " trips");
        }
        return new SettlementReport(earningsByDriver, poolFares.sum(), poolNotes.size(), controls);
    }

    private Map<TripKind, Long> settledCounts() {
        Map<TripKind, Long> counts = new EnumMap<>(TripKind.class);
        settledByKind.forEach((kind, adder) -> counts.put(kind, adder.sum()));
        return counts;
    }

    private void recordPool(PoolTrip pool) {
        poolFares.add(pool.farePesewas());
        poolNotes.add("Pool trip " + pool.tripId() + " for " + pool.driverId()
                + ": fare " + pool.farePesewas()
                + ", driver share " + EarningsCalculator.POOL_DRIVER_SHARE_PERCENT + "%");
    }
}
