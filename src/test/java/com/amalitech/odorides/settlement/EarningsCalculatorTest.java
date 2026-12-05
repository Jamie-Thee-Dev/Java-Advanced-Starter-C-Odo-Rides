package com.amalitech.odorides.settlement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amalitech.odorides.trip.PoolTrip;
import com.amalitech.odorides.trip.StandardTrip;
import org.junit.jupiter.api.Test;

class EarningsCalculatorTest {

    private final EarningsCalculator calculator = new EarningsCalculator();

    @Test
    void standardTripPaysDriverEightyPercent() {
        assertEquals(800, calculator.driverEarnings(new StandardTrip("D", "T1", 1000)));
    }

    @Test
    void poolTripPaysDriverSeventyPercent() {
        assertEquals(700, calculator.driverEarnings(new PoolTrip("D", "T1", 1000)));
    }

    @Test
    void standardShareRoundsDownToWholePesewas() {
        assertEquals(800, calculator.driverEarnings(new StandardTrip("D", "T1", 1001)));
    }

    @Test
    void poolShareRoundsDownToWholePesewas() {
        assertEquals(700, calculator.driverEarnings(new PoolTrip("D", "T1", 1001)));
    }

    @Test
    void roundsEachTripSeparatelyNotTheSum() {
        long first = calculator.driverEarnings(new StandardTrip("D", "T1", 1001));
        long second = calculator.driverEarnings(new StandardTrip("D", "T2", 1001));

        assertEquals(1600, first + second, "two 1001 fares must pay 800 each, not 1601");
    }

    @Test
    void zeroFarePaysNothing() {
        assertEquals(0, calculator.driverEarnings(new StandardTrip("D", "T1", 0)));
    }
}
