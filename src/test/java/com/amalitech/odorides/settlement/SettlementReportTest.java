package com.amalitech.odorides.settlement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SettlementReportTest {

    private static final ControlTotals NO_CONTROLS = new ControlTotals(0, 0, Map.of());

    @Test
    void listsDriversInAlphabeticalOrder() {
        Map<String, Long> unordered = new HashMap<>();
        unordered.put("DRIVER_10", 1L);
        unordered.put("DRIVER_02", 2L);
        unordered.put("DRIVER_01", 3L);

        SettlementReport report = new SettlementReport(unordered, 0, 0, NO_CONTROLS);

        assertEquals(List.of("DRIVER_01", "DRIVER_02", "DRIVER_10"),
                List.copyOf(report.earningsByDriver().keySet()));
    }

    @Test
    void totalPaidIsTheSumOfEveryDriver() {
        SettlementReport report =
                new SettlementReport(Map.of("A", 10L, "B", 32L), 0, 0, NO_CONTROLS);

        assertEquals(42, report.totalPaid());
    }

    @Test
    void laterChangesToTheSourceMapDoNotChangeTheReport() {
        Map<String, Long> source = new HashMap<>(Map.of("A", 10L));
        SettlementReport report = new SettlementReport(source, 0, 0, NO_CONTROLS);

        source.put("A", 999L);

        assertEquals(10L, report.earningsByDriver().get("A").longValue());
    }

    @Test
    void earningsCannotBeModifiedThroughTheReport() {
        SettlementReport report = new SettlementReport(Map.of("A", 10L), 0, 0, NO_CONTROLS);

        assertThrows(UnsupportedOperationException.class,
                () -> report.earningsByDriver().put("B", 1L));
    }
}
