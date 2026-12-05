package com.amalitech.odorides.logs;

import com.amalitech.odorides.SettlementException;
import com.amalitech.odorides.trip.MalformedRecordException;
import com.amalitech.odorides.trip.Trip;
import com.amalitech.odorides.trip.TripParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * Reads trip logs and hands each record to a consumer, returning how many it delivered.
 * Every failure stops the read and says which file, and for a bad record which line, caused
 * it: a partial total is worse than none.
 */
public final class TripLogReader {

    private final TripLogStore store;
    private final TripParser parser;

    public TripLogReader(TripLogStore store, TripParser parser) {
        this.store = store;
        this.parser = parser;
    }

    public List<Path> listLogs() {
        try {
            return store.listLogs();
        } catch (IOException e) {
            throw new SettlementException("could not list the trip logs", e);
        }
    }

    public long read(Path log, Consumer<Trip> sink) {
        try (BufferedReader reader = store.open(log)) {
            long lineNumber = 0;
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                lineNumber++;
                sink.accept(parse(line, log + ":" + lineNumber));
            }
            return lineNumber;
        } catch (IOException e) {
            throw new SettlementException("could not read " + log, e);
        }
    }

    private Trip parse(String line, String location) {
        try {
            return parser.parse(line);
        } catch (MalformedRecordException e) {
            throw new MalformedRecordException("malformed record at " + location + ": "
                    + e.getMessage() + " [" + line + "]", e);
        }
    }
}
