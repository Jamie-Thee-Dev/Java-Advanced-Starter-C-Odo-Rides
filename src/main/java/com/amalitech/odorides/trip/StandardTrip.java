package com.amalitech.odorides.trip;

/** A single-rider trip. */
public record StandardTrip(String driverId, String tripId, long farePesewas) implements Trip {

    @Override
    public TripKind kind() {
        return TripKind.STANDARD;
    }
}
