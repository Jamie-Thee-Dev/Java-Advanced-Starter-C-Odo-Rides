package com.amalitech.odorides;

/** Raised when the settlement cannot produce a complete, trustworthy result. */
public class SettlementException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SettlementException(String message) {
        super(message);
    }

    public SettlementException(String message, Throwable cause) {
        super(message, cause);
    }
}
