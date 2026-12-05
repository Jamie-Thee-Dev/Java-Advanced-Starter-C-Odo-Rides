package com.amalitech.odorides.verification;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.amalitech.odorides.logs.TripLogStore;
import com.amalitech.odorides.support.Readers;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class CountingTripLogStoreTest {

    private static final Path LOG = Path.of("trips_001.log");

    private final TripLogStore delegate = mock(TripLogStore.class);
    private final CountingTripLogStore store = new CountingTripLogStore(delegate);

    @Test
    void startsWithNothingOpenedOrClosed() {
        assertAll(
                () -> assertEquals(0, store.readersOpened()),
                () -> assertEquals(0, store.readersClosed()));
    }

    @Test
    void countsAReaderAsOpenedUntilItIsClosed() throws IOException {
        when(delegate.open(LOG)).thenReturn(Readers.ofLines("D1,T1,STANDARD,1000"));

        store.open(LOG);

        assertAll(
                () -> assertEquals(1, store.readersOpened()),
                () -> assertEquals(0, store.readersClosed()));
    }

    @Test
    void countsAReaderAsClosedOnceItIs() throws IOException {
        when(delegate.open(LOG)).thenReturn(Readers.ofLines("D1,T1,STANDARD,1000"));

        store.open(LOG).close();

        assertAll(
                () -> assertEquals(1, store.readersOpened()),
                () -> assertEquals(1, store.readersClosed()));
    }

    @Test
    void passesTheLinesOfTheUnderlyingLogThrough() throws IOException {
        when(delegate.open(LOG)).thenReturn(Readers.ofLines("D1,T1,STANDARD,1000"));

        assertEquals("D1,T1,STANDARD,1000", store.open(LOG).readLine());
    }

    @Test
    void doesNotCountAnOpenThatFailed() throws IOException {
        when(delegate.open(LOG)).thenThrow(new IOException("Too many open files"));

        assertThrows(IOException.class, () -> store.open(LOG));

        assertEquals(0, store.readersOpened());
    }

    @Test
    void listsTheLogsOfTheUnderlyingStore() throws IOException {
        when(delegate.listLogs()).thenReturn(List.of(LOG));

        assertEquals(List.of(LOG), store.listLogs());
    }
}
