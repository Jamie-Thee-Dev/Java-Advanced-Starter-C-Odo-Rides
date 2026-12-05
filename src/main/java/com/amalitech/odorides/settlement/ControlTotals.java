package com.amalitech.odorides.settlement;

import com.amalitech.odorides.trip.TripKind;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * The counts finance can check without trusting any money arithmetic: how many logs and records
 * were read, and how many trips of each kind were settled. Every kind is listed, even at zero.
 */
public record ControlTotals(int logs, long records, Map<TripKind, Long> tripsByKind) {

    public ControlTotals {
        Map<TripKind, Long> copy = new EnumMap<>(TripKind.class);
        copy.putAll(tripsByKind);
        tripsByKind = Collections.unmodifiableMap(copy);
    }

    public long settledTrips() {
        return tripsByKind.values().stream().mapToLong(Long::longValue).sum();
    }
}
