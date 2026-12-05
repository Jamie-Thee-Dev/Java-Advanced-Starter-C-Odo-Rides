package com.amalitech.odorides.trip;

import com.amalitech.odorides.SettlementException;

/** Raised when a trip log line cannot be turned into a {@link Trip}. */
public class MalformedRecordException extends SettlementException {

    private static final long serialVersionUID = 1L;

    public MalformedRecordException(String message) {
        super(message);
    }

    public MalformedRecordException(String message, Throwable cause) {
        super(message, cause);
    }
}
