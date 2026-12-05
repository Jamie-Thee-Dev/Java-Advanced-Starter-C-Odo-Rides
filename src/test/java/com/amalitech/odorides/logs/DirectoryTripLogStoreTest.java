package com.amalitech.odorides.logs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DirectoryTripLogStoreTest {

    private static final int LOG_COUNT = 20;

    @TempDir
    Path directory;

    @Test
    void listsOnlyLogFilesInNameOrder() throws IOException {
        List<Path> expectedOrder = new ArrayList<>();
        for (int number = LOG_COUNT; number >= 1; number--) {
            Path log = directory.resolve(String.format("trips_%03d.log", number));
            Files.writeString(log, "");
            expectedOrder.add(0, log);
        }
        Files.writeString(directory.resolve("EXPECTED.txt"), "");

        assertEquals(expectedOrder, new DirectoryTripLogStore(directory).listLogs());
    }

    @Test
    void listsNothingForAnEmptyDirectory() throws IOException {
        assertEquals(List.of(), new DirectoryTripLogStore(directory).listLogs());
    }

    @Test
    void failsToListAMissingDirectory() {
        DirectoryTripLogStore store = new DirectoryTripLogStore(directory.resolve("missing"));

        assertThrows(NoSuchFileException.class, store::listLogs);
    }

    @Test
    void opensALogAsUtf8() throws IOException {
        Path log = directory.resolve("trips_001.log");
        Files.writeString(log, "Kojo\u00e9", StandardCharsets.UTF_8);

        try (BufferedReader reader = new DirectoryTripLogStore(directory).open(log)) {
            assertEquals("Kojo\u00e9", reader.readLine());
        }
    }

    @Test
    void refusesToOpenAMissingLog() {
        DirectoryTripLogStore store = new DirectoryTripLogStore(directory);

        assertThrows(NoSuchFileException.class, () -> store.open(directory.resolve("gone.log")));
    }

    @Test
    void failsOnBytesThatAreNotValidUtf8InsteadOfGuessing() throws IOException {
        Path log = directory.resolve("trips_001.log");
        Files.write(log, new byte[] {(byte) 0xC3, (byte) 0x28});

        try (BufferedReader reader = new DirectoryTripLogStore(directory).open(log)) {
            assertThrows(IOException.class, reader::readLine);
        }
    }
}
