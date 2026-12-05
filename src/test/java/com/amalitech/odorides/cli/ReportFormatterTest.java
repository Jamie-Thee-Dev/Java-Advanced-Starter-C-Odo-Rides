package com.amalitech.odorides.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amalitech.odorides.settlement.ControlTotals;
import com.amalitech.odorides.settlement.SettlementReport;
import com.amalitech.odorides.trip.TripKind;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReportFormatterTest {

    private static final ControlTotals NO_CONTROLS = new ControlTotals(0, 0, Map.of());

    private final ReportFormatter formatter = new ReportFormatter();

    @Test
    void printsTheReportInTheFormatFinanceAlreadyReads() {
        SettlementReport report =
                new SettlementReport(
                        Map.of("DRIVER_02", 350L, "DRIVER_01", 1500L), 1500, 2, NO_CONTROLS);

        assertEquals(List.of(
                "Earnings per driver (pesewas):",
                "  DRIVER_01: 1500",
                "  DRIVER_02: 350",
                "Pool fares collected: 1500 (2 pool trips)",
                "Total paid to drivers: 1850"),
                formatter.format(report));
    }

    @Test
    void summarisesTheControlTotalsOnOneLineForFinance() {
        ControlTotals controls = new ControlTotals(150, 9000,
                Map.of(TripKind.STANDARD, 8338L, TripKind.POOL, 662L));

        assertEquals("reconciled: 9000 trips settled from 9000 records in 150 logs "
                + "(STANDARD 8338, POOL 662)", formatter.reconciliation(controls));
    }

    @Test
    void stillPrintsEveryHeadingWhenNobodyWasPaid() {
        assertEquals(List.of(
                "Earnings per driver (pesewas):",
                "Pool fares collected: 0 (0 pool trips)",
                "Total paid to drivers: 0"),
                formatter.format(new SettlementReport(Map.of(), 0, 0, NO_CONTROLS)));
    }
}
