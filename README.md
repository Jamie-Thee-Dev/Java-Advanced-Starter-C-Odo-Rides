# Odo Rides: Daily Driver Settlement

Reads the day's trip logs and works out what each driver earned: 80% of a standard fare,
70% of a pool fare, rounded down to whole pesewas per trip.

## Build, test, run

You need JDK 21. Sample data is in `data/`.

```bash
mvn verify                      # compiles, runs the JUnit/Mockito tests, JaCoCo report + check
                                # (report: target/site/jacoco/index.html)

# without Maven
javac -d target/classes $(find src/main/java -name '*.java')
MAIN=com.amalitech.odorides.cli.OdoRidesApplication

java -cp target/classes $MAIN run               # print the earnings report
java -cp target/classes $MAIN stress            # 200 runs on 16 threads, each checked
java -cp target/classes $MAIN stress 500 8      # runs, then threads
java -cp target/classes $MAIN generate          # rewrite data/ and EXPECTED.txt

scripts/capture-evidence.sh                     # re-record the stress evidence in evidence/after
```

`run` prints the report on standard output, exactly as before. It also prints one
`reconciled: ...` line on standard error that finance can check against `cat data/*.log | wc -l`.
If anything is wrong (an unreadable log, a malformed line, an unknown trip type) nothing is
printed on standard output, the reason goes to standard error, and the exit code is 1.

## Layout

| Package | Responsibility |
|---|---|
| `trip` | `Trip` (sealed), `StandardTrip`, `PoolTrip`, `TripKind`, `TripParser` |
| `settlement` | `EarningsCalculator` (the rules), `SettlementLedger` (thread-safe tallies), `SettlementJob`, `SettlementReport`, `ControlTotals` |
| `logs` | `TripLogStore` (where logs live), `DirectoryTripLogStore`, `TripLogReader` |
| `verification` | stress harness, descriptor counter, sample-data generator |
| `cli` | `OdoRidesApplication` (composition root), `ReportFormatter` |

## Documents

- `DIAGNOSIS.md`: what was broken and why (committed before the first code change)
- `DESIGN.md`: the fixes, the design decisions, how a new trip type is added safely, the improvement
- `evidence/before`, `evidence/steps`, `evidence/after`: stress output of the starter, after each fix, and of the final code
