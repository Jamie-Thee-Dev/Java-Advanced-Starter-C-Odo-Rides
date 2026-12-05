package com.amalitech.odorides.settlement;

import com.amalitech.odorides.SettlementException;
import com.amalitech.odorides.logs.TripLogReader;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.LongAdder;

/**
 * Settles one day: reads every trip log in parallel into a fresh ledger and returns the report.
 * It either returns a complete, reconciled report or throws; it never returns a partial one.
 */
public final class SettlementJob {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(1);

    private final TripLogReader logReader;
    private final EarningsCalculator calculator;
    private final Duration timeout;

    public SettlementJob(TripLogReader logReader, EarningsCalculator calculator) {
        this(logReader, calculator, DEFAULT_TIMEOUT);
    }

    SettlementJob(TripLogReader logReader, EarningsCalculator calculator, Duration timeout) {
        this.logReader = logReader;
        this.calculator = calculator;
        this.timeout = timeout;
    }

    public SettlementReport run(int threads) {
        SettlementLedger ledger = new SettlementLedger(calculator);
        LongAdder recordsRead = new LongAdder();
        List<Path> logs = logReader.listLogs();
        // A fixed pool also caps how many log files are open at once.
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            List<CompletableFuture<Void>> reads = logs.stream()
                    .map(log -> CompletableFuture.runAsync(
                            () -> recordsRead.add(logReader.read(log, ledger::record)), pool))
                    .toList();
            awaitAll(pool, reads);
        }
        return ledger.snapshot(logs.size(), recordsRead.sum());
    }

    private void awaitAll(ExecutorService pool, List<CompletableFuture<Void>> reads) {
        try {
            CompletableFuture.allOf(reads.toArray(CompletableFuture[]::new))
                    .get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (ExecutionException e) {
            throw new SettlementException(
                    "settlement failed: " + e.getCause().getMessage(), e.getCause());
        } catch (TimeoutException e) {
            pool.shutdownNow();
            throw new SettlementException("settlement did not finish within " + timeout, e);
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
            throw new SettlementException("settlement was interrupted", e);
        }
    }
}
