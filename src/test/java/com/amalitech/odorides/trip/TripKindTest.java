package com.amalitech.odorides.trip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class TripKindTest {

    @Test
    void resolvesEveryKindFromItsOwnTag() {
        for (TripKind kind : TripKind.values()) {
            assertEquals(kind, TripKind.fromTag(kind.name()));
        }
    }

    @Test
    void rejectsATagThatIsNotAKind() {
        assertThrows(MalformedRecordException.class, () -> TripKind.fromTag("DELIVERY"));
    }

    @Test
    void hasExactlyOneTripTypePerKind() {
        assertEquals(TripKind.values().length, Trip.class.getPermittedSubclasses().length,
                "every TripKind needs one permitted Trip type, and the other way round");
    }

    @Test
    void parsesEveryKindIntoATripThatReportsThatKind() {
        TripParser parser = new TripParser();

        for (TripKind kind : TripKind.values()) {
            Trip trip = parser.parse("DRIVER_01,T1," + kind.name() + ",1000");

            assertEquals(kind, trip.kind());
        }
    }

    @Test
    void parsesEveryKindIntoATrip() {
        TripParser parser = new TripParser();

        for (TripKind kind : TripKind.values()) {
            Trip trip = parser.parse("DRIVER_01,T1," + kind.name() + ",1000");

            assertEquals(1000, trip.farePesewas(), "kind " + kind + " lost its fare");
        }
    }
}
