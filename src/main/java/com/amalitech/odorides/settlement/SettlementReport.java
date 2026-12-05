package com.amalitech.odorides.settlement;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * The finished, immutable result of one settlement run. Drivers are always listed in
 * alphabetical order, which keeps the printed report identical from run to run.
 */
public record SettlementReport(
        Map<String, Long> earningsByDriver,
        long poolFares,
        int poolTripCount,
        ControlTotals controlTotals) {

    public SettlementReport {
        earningsByDriver = Collections.unmodifiableSortedMap(new TreeMap<>(earningsByDriver));
    }

    public long totalPaid() {
        return earningsByDriver.values().stream().mapToLong(Long::longValue).sum();
    }
}
