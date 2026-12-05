package com.amalitech.odorides.support;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** The expected {@code run} report, computed by a separate Python script, not by this code. */
public final class Oracle {

    private static final String RESOURCE = "/oracle/expected_run_output.txt";

    private Oracle() {
    }

    public static List<String> expectedRunReport() {
        try (InputStream stream = Oracle.class.getResourceAsStream(RESOURCE)) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + RESOURCE, e);
        }
    }
}
