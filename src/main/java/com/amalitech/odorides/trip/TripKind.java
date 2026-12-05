package com.amalitech.odorides.trip;

/** The trip type tag as it is written in the log files. */
public enum TripKind {
    STANDARD,
    POOL;

    public static TripKind fromTag(String tag) {
        for (TripKind kind : values()) {
            if (kind.name().equals(tag)) {
                return kind;
            }
        }
        throw new MalformedRecordException("unknown trip type '" + tag + "'");
    }
}
