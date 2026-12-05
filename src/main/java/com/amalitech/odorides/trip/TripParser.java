package com.amalitech.odorides.trip;

/** Turns one log line, {@code driver,trip,TYPE,farePesewas}, into a {@link Trip}. */
public final class TripParser {

    private static final String FIELD_SEPARATOR = ",";
    private static final int FIELD_COUNT = 4;
    private static final int DRIVER_FIELD = 0;
    private static final int TRIP_FIELD = 1;
    private static final int KIND_FIELD = 2;
    private static final int FARE_FIELD = 3;

    public Trip parse(String line) {
        String[] fields = line.split(FIELD_SEPARATOR, -1);
        if (fields.length != FIELD_COUNT) {
            throw new MalformedRecordException(
                    "expected " + FIELD_COUNT + " fields but found " + fields.length);
        }
        String driverId = fields[DRIVER_FIELD];
        String tripId = fields[TRIP_FIELD];
        long farePesewas = parseFare(fields[FARE_FIELD]);
        return switch (TripKind.fromTag(fields[KIND_FIELD])) {
            case STANDARD -> new StandardTrip(driverId, tripId, farePesewas);
            case POOL -> new PoolTrip(driverId, tripId, farePesewas);
        };
    }

    private long parseFare(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new MalformedRecordException("fare '" + text + "' is not a whole number", e);
        }
    }
}
