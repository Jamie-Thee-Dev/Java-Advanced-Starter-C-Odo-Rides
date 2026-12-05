package com.amalitech.odorides.trip;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TripParserTest {

    private final TripParser parser = new TripParser();

    @Test
    void parsesStandardTripWithAllFields() {
        Trip trip = parser.parse("DRIVER_08,T095-02,STANDARD,2248");

        assertEquals(new StandardTrip("DRIVER_08", "T095-02", 2248), trip);
    }

    @Test
    void parsesPoolTripWithAllFields() {
        Trip trip = parser.parse("DRIVER_01,T095-01,POOL,4719");

        assertEquals(new PoolTrip("DRIVER_01", "T095-01", 4719), trip);
    }

    @Test
    void rejectsUnknownTripTypeAndNamesIt() {
        MalformedRecordException failure = assertThrows(MalformedRecordException.class,
                () -> parser.parse("DRIVER_01,T1,DELIVERY,5000"));

        assertTrue(failure.getMessage().contains("DELIVERY"));
    }

    @Test
    void rejectsLowerCaseTripTypeBecauseTagsAreExact() {
        assertThrows(MalformedRecordException.class,
                () -> parser.parse("DRIVER_01,T1,standard,5000"));
    }

    @Test
    void rejectsLineWithTooFewFields() {
        MalformedRecordException failure = assertThrows(MalformedRecordException.class,
                () -> parser.parse("DRIVER_01,T2,STANDARD"));

        assertEquals("expected 4 fields but found 3", failure.getMessage());
    }

    @Test
    void rejectsLineWithAnExtraField() {
        MalformedRecordException failure = assertThrows(MalformedRecordException.class,
                () -> parser.parse("DRIVER_01,T2,STANDARD,1000,extra"));

        assertEquals("expected 4 fields but found 5", failure.getMessage());
    }

    @Test
    void rejectsLineWithTrailingSeparatorAndNoFare() {
        assertThrows(MalformedRecordException.class, () -> parser.parse("DRIVER_01,T2,STANDARD,"));
    }

    @Test
    void rejectsNonNumericFareAndKeepsTheCause() {
        MalformedRecordException failure = assertThrows(MalformedRecordException.class,
                () -> parser.parse("DRIVER_01,T2,STANDARD,12x"));

        assertAll(
                () -> assertTrue(failure.getMessage().contains("12x")),
                () -> assertTrue(failure.getCause() instanceof NumberFormatException));
    }

    @Test
    void rejectsBlankLine() {
        assertThrows(MalformedRecordException.class, () -> parser.parse(""));
    }
}
