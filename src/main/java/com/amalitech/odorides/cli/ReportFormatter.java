package com.amalitech.odorides.cli;

import com.amalitech.odorides.settlement.ControlTotals;
import com.amalitech.odorides.settlement.SettlementReport;
import java.util.stream.Collectors;
import java.util.ArrayList;
import java.util.List;

/** Lays a settlement report out as the lines finance already reads. */
public final class ReportFormatter {

    public List<String> format(SettlementReport report) {
        List<String> lines = new ArrayList<>();
        lines.add("Earnings per driver (pesewas):");
        report.earningsByDriver()
                .forEach((driverId, pesewas) -> lines.add("  " + driverId + ": " + pesewas));
        lines.add("Pool fares collected: " + report.poolFares()
                + " (" + report.poolTripCount() + " pool trips)");
        lines.add("Total paid to drivers: " + report.totalPaid());
        return lines;
    }

    /** One line finance can check against the logs, for example with {@code cat *.log | wc -l}. */
    public String reconciliation(ControlTotals controls) {
        String byKind = controls.tripsByKind().entrySet().stream()
                .map(entry -> entry.getKey() + " " + entry.getValue())
                .collect(Collectors.joining(", "));
        return "reconciled: " + controls.settledTrips() + " trips settled from "
                + controls.records() + " records in " + controls.logs() + " logs (" + byKind + ")";
    }
}
