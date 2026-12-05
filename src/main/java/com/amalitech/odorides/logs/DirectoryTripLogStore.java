package com.amalitech.odorides.logs;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Trip logs kept as {@code *.log} files in one directory, read as UTF-8. */
public final class DirectoryTripLogStore implements TripLogStore {

    private static final String LOG_PATTERN = "*.log";

    private final Path directory;

    public DirectoryTripLogStore(Path directory) {
        this.directory = directory;
    }

    @Override
    public List<Path> listLogs() throws IOException {
        List<Path> logs = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory, LOG_PATTERN)) {
            stream.forEach(logs::add);
        }
        logs.sort(Comparator.naturalOrder());
        return logs;
    }

    @Override
    public BufferedReader open(Path log) throws IOException {
        return Files.newBufferedReader(log, StandardCharsets.UTF_8);
    }
}
