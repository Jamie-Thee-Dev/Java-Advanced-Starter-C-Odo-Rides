package com.amalitech.odorides.settlement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.amalitech.odorides.trip.TripKind;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ControlTotalsTest {

    @Test
    void settledTripsIsTheSumOverEveryKind() {
        ControlTotals controls =
                new ControlTotals(2, 10, Map.of(TripKind.STANDARD, 7L, TripKind.POOL, 3L));

        assertEquals(10, controls.settledTrips());
    }

    @Test
    void acceptsAnEmptyCountMap() {
        assertEquals(0, new ControlTotals(0, 0, Map.of()).settledTrips());
    }

    @Test
    void keepsItsOwnCopyOfTheCounts() {
        Map<TripKind, Long> counts = new EnumMap<>(TripKind.class);
        counts.put(TripKind.POOL, 3L);
        ControlTotals controls = new ControlTotals(1, 3, counts);

        counts.put(TripKind.POOL, 99L);

        assertEquals(3, controls.settledTrips());
    }

    @Test
    void countsCannotBeChangedAfterwards() {
        ControlTotals controls = new ControlTotals(1, 3, Map.of(TripKind.POOL, 3L));

        assertThrows(UnsupportedOperationException.class,
                () -> controls.tripsByKind().put(TripKind.POOL, 0L));
    }
}
