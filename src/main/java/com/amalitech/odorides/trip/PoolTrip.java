package com.amalitech.odorides.trip;

/** A trip whose fare is split between several riders. */
public record PoolTrip(String driverId, String tripId, long farePesewas) implements Trip {

    @Override
    public TripKind kind() {
        return TripKind.POOL;
    }
}
