package com.amalitech.odorides.support;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;

/** Readers for tests that need to know whether they were closed. */
public final class Readers {

    private Readers() {
    }

    public static BufferedReader ofLines(String... lines) {
        return new BufferedReader(new StringReader(joined(lines)));
    }

    public static Tracking trackingLines(String... lines) {
        return new Tracking(new StringReader(joined(lines)));
    }

    public static Tracking trackingFailure(String message) {
        return new Tracking(new Reader() {
            @Override
            public int read(char[] buffer, int offset, int length) throws IOException {
                throw new IOException(message);
            }

            @Override
            public void close() {
                // nothing to release
            }
        });
    }

    private static String joined(String... lines) {
        return lines.length == 0 ? "" : String.join("\n", lines) + "\n";
    }

    /** A reader that remembers it was closed. */
    public static final class Tracking extends BufferedReader {

        private boolean closed;

        private Tracking(Reader source) {
            super(source);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }

        public boolean isClosed() {
            return closed;
        }
    }
}
