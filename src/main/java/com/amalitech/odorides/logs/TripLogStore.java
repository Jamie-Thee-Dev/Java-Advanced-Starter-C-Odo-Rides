package com.amalitech.odorides.logs;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Where the day's trip log files live and how to open them. */
public interface TripLogStore {

    List<Path> listLogs() throws IOException;

    BufferedReader open(Path log) throws IOException;
}
