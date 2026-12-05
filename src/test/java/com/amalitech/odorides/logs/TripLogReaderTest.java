package com.amalitech.odorides.logs;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.amalitech.odorides.SettlementException;
import com.amalitech.odorides.support.Readers;
import com.amalitech.odorides.trip.MalformedRecordException;
import com.amalitech.odorides.trip.PoolTrip;
import com.amalitech.odorides.trip.StandardTrip;
import com.amalitech.odorides.trip.Trip;
import com.amalitech.odorides.trip.TripParser;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TripLogReaderTest {

    private static final Path LOG = Path.of("data", "trips_001.log");

    private final TripLogStore store = mock(TripLogStore.class);
    private final TripLogReader reader = new TripLogReader(store, new TripParser());
    private final List<Trip> received = new ArrayList<>();

    @Test
    void passesEveryRecordToTheSinkInFileOrder() throws IOException {
        when(store.open(LOG)).thenReturn(Readers.ofLines("D1,T1,STANDARD,1000", "D2,T2,POOL,500"));

        reader.read(LOG, received::add);

        assertEquals(List.of(new StandardTrip("D1", "T1", 1000), new PoolTrip("D2", "T2", 500)),
                received);
    }

    @Test
    void returnsHowManyRecordsItDelivered() throws IOException {
        when(store.open(LOG)).thenReturn(Readers.ofLines("D1,T1,STANDARD,1000", "D2,T2,POOL,500"));

        assertEquals(2, reader.read(LOG, received::add));
    }

    @Test
    void readsAnEmptyLogWithoutError() throws IOException {
        when(store.open(LOG)).thenReturn(Readers.ofLines());

        long delivered = reader.read(LOG, received::add);

        assertAll(
                () -> assertEquals(0, delivered),
                () -> assertEquals(List.of(), received));
    }

    @Test
    void closesTheLogAfterReadingIt() throws IOException {
        Readers.Tracking log = Readers.trackingLines("D1,T1,STANDARD,1000");
        when(store.open(LOG)).thenReturn(log);

        reader.read(LOG, received::add);

        assertTrue(log.isClosed());
    }

    @Test
    void closesTheLogEvenWhenARecordIsMalformed() throws IOException {
        Readers.Tracking log = Readers.trackingLines("D1,T1,STANDARD");
        when(store.open(LOG)).thenReturn(log);

        assertThrows(MalformedRecordException.class, () -> reader.read(LOG, received::add));

        assertTrue(log.isClosed());
    }

    @Test
    void closesTheLogEvenWhenReadingFailsHalfway() throws IOException {
        Readers.Tracking log = Readers.trackingFailure("disk error");
        when(store.open(LOG)).thenReturn(log);

        assertThrows(SettlementException.class, () -> reader.read(LOG, received::add));

        assertTrue(log.isClosed());
    }

    @Test
    void namesTheFileAndLineOfAMalformedRecord() throws IOException {
        when(store.open(LOG)).thenReturn(Readers.ofLines("D1,T1,STANDARD,1000", "D1,T2,STANDARD"));

        MalformedRecordException failure = assertThrows(MalformedRecordException.class,
                () -> reader.read(LOG, received::add));

        assertAll(
                () -> assertTrue(failure.getMessage().contains(LOG + ":2")),
                () -> assertTrue(failure.getMessage().contains("D1,T2,STANDARD")));
    }

    @Test
    void stopsAtTheFirstMalformedRecordWithoutGuessing() throws IOException {
        when(store.open(LOG))
                .thenReturn(Readers.ofLines("D1,T1,DELIVERY,900", "D1,T2,STANDARD,1000"));

        assertThrows(MalformedRecordException.class, () -> reader.read(LOG, received::add));

        assertEquals(List.of(), received);
    }

    @Test
    void failsWithTheFileNameWhenTheLogCannotBeOpened() throws IOException {
        when(store.open(LOG)).thenThrow(new IOException("Too many open files"));

        SettlementException failure = assertThrows(SettlementException.class,
                () -> reader.read(LOG, received::add));

        assertAll(
                () -> assertTrue(failure.getMessage().contains(LOG.toString())),
                () -> assertInstanceOf(IOException.class, failure.getCause()));
    }

    @Test
    void listsTheLogsTheStoreHolds() throws IOException {
        when(store.listLogs()).thenReturn(List.of(LOG));

        assertEquals(List.of(LOG), reader.listLogs());
        verify(store).listLogs();
    }

    @Test
    void failsWhenTheLogsCannotBeListed() throws IOException {
        when(store.listLogs()).thenThrow(new IOException("no such directory"));

        SettlementException failure = assertThrows(SettlementException.class, reader::listLogs);

        assertInstanceOf(IOException.class, failure.getCause());
    }
}
