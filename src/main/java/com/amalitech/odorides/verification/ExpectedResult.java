package com.amalitech.odorides.verification;

import com.amalitech.odorides.settlement.SettlementReport;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** The known-correct answer for the sample data, stored next to it in {@code EXPECTED.txt}. */
public record ExpectedResult(long grandTotal, long poolFares, int poolTripCount) {

    public static final String FILE_NAME = "EXPECTED.txt";

    private static final String SEPARATOR = ",";
    private static final int VALUE_COUNT = 3;

    public static ExpectedResult parse(String text) {
        String[] values = text.trim().split(SEPARATOR);
        if (values.length != VALUE_COUNT) {
            throw new IllegalArgumentException(
                    "expected " + VALUE_COUNT + " values but found " + values.length + ": " + text);
        }
        return new ExpectedResult(
                Long.parseLong(values[0]), Long.parseLong(values[1]), Integer.parseInt(values[2]));
    }

    public static ExpectedResult fromFile(Path file) throws IOException {
        return parse(Files.readString(file));
    }

    public String toLine() {
        return grandTotal + SEPARATOR + poolFares + SEPARATOR + poolTripCount;
    }

    public boolean matches(SettlementReport report) {
        return report.totalPaid() == grandTotal
                && report.poolFares() == poolFares
                && report.poolTripCount() == poolTripCount;
    }
}
