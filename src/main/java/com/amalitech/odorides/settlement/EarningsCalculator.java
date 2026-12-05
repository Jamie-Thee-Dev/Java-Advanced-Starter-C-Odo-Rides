package com.amalitech.odorides.settlement;

import com.amalitech.odorides.trip.PoolTrip;
import com.amalitech.odorides.trip.StandardTrip;
import com.amalitech.odorides.trip.Trip;

/** The earnings rules: what share of each fare the driver keeps. */
public final class EarningsCalculator {

    public static final int STANDARD_DRIVER_SHARE_PERCENT = 80;
    public static final int POOL_DRIVER_SHARE_PERCENT = 70;
    private static final int PERCENT_DIVISOR = 100;

    /** Whole pesewas per trip, rounded down, exactly as the original job computed it. */
    public long driverEarnings(Trip trip) {
        return switch (trip) {
            case StandardTrip standard -> share(standard, STANDARD_DRIVER_SHARE_PERCENT);
            case PoolTrip pool -> share(pool, POOL_DRIVER_SHARE_PERCENT);
        };
    }

    private long share(Trip trip, int percent) {
        return trip.farePesewas() * percent / PERCENT_DIVISOR;
    }
}
