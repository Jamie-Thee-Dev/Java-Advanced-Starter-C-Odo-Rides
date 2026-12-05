package com.amalitech.odorides.trip;

/**
 * One settled journey. The hierarchy is sealed so that every {@code switch} over a trip must
 * handle every kind: adding a permitted type breaks the build wherever it is not yet handled.
 */
public sealed interface Trip permits StandardTrip, PoolTrip {

    String driverId();

    String tripId();

    long farePesewas();

    TripKind kind();
}
