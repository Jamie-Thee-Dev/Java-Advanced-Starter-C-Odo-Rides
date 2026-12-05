package com.amalitech.odorides.verification;

import com.amalitech.odorides.logs.TripLogStore;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Wraps a store and counts the log readers opened and closed, to expose descriptor leaks. */
public final class CountingTripLogStore implements TripLogStore {

    private final TripLogStore delegate;
    private final AtomicInteger opened = new AtomicInteger();
    private final AtomicInteger closed = new AtomicInteger();

    public CountingTripLogStore(TripLogStore delegate) {
        this.delegate = delegate;
    }

    @Override
    public List<Path> listLogs() throws IOException {
        return delegate.listLogs();
    }

    @Override
    public BufferedReader open(Path log) throws IOException {
        BufferedReader reader = delegate.open(log);
        opened.incrementAndGet();
        return new CountingReader(reader);
    }

    public int readersOpened() {
        return opened.get();
    }

    public int readersClosed() {
        return closed.get();
    }

    private final class CountingReader extends BufferedReader {

        private CountingReader(Reader source) {
            super(source);
        }

        @Override
        public void close() throws IOException {
            closed.incrementAndGet();
            super.close();
        }
    }
}
