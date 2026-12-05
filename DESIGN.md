# Design notes

## 1. Each defect, the tool used, and what the stress run showed

One fix per commit, stress rerun after each (`evidence/steps/`). Wrong / crashed runs out of 200
on 16 threads, three runs per row:

| Step | Defect | Fix | Wrong runs | Crashed runs |
|---|---|---|---|---|
| start | all | none | 22-50 | 5-45 |
| 1 | D5 readers never closed | try-with-resources | 34-65 | 5-11 |
| 2 | D3 `poolFares` lost updates | `LongAdder` | 25-70 | 9-66 |
| 3 | D2 `totals` lost updates | `ConcurrentHashMap.merge` | 23-54 | 5-6 |
| 4 | D4 notes list, check-then-act | `ConcurrentHashMap.newKeySet()` | 0 | 0 |
| 5 | D1 swallowed IO and bad lines | throw, wait on every task | 0 | 0 |
| 6 | D1/D6 unknown type dropped | reject it | 0 | 0 |

Steps 1 to 3 do not visibly lower the wrong count, and I do not want to claim they do. The
`ArrayList` crash (D4) kills workers mid-file and dominates the number until step 4 removes it, so
stress alone cannot show D2 and D3 in isolation. Each of those fixes is proved another way:
step 1 by readers opened = closed (30,000 = 30,000) and by the 256-descriptor scenario, steps 2 and 3
by `SettlementLedgerTest.loseNoUpdatesWhenManyThreadsRecordTheSameDriver`, which fails 3 runs out of
3 (losing up to 78% of the money) when the original `HashMap` code is put back.

Why these tools: each defect was a compound action on shared state (read-modify-write, or
check-then-act), so the fix is a single atomic operation, not a lock around the whole job.
`merge` locks one hash bin; `LongAdder` stripes its cells under contention; `Set.add` is the atomic
"insert if absent". Nothing is serialised: 16 threads still read 150 files in parallel.

## 2. Decisions and what I chose against

- **Shared concurrent ledger, not per-file ledgers merged at the end.** Thread-confined ledgers
  would also be correct and need no atomics. I kept one shared ledger because the atomic operations
  are cheap here and one object is easier to reason about. The cost is that correctness depends on
  every update staying atomic, which is why that class has the concurrency test.
- **Fixed thread pool, not virtual threads.** The work is I/O, which suits virtual threads, but a
  fixed pool caps how many log files are open at once and keeps the existing `threads` setting
  meaningful.
- **Fail the whole job, never report partial numbers.** A skipped file or dropped trip looks like a
  valid payout. Any failure now means no report on stdout, a reason on stderr naming the file and
  line, and exit code 1.
- **Per-trip rounding kept.** Each trip's share is rounded down, as the original did. The independent
  Python oracle (`src/test/resources/oracle`) confirms the totals are identical.
- **Behaviour changes, all on invalid input only:** a line must have exactly 4 fields (a fifth
  column probably means the format changed); logs are read as UTF-8, not the platform charset;
  an unknown command is rejected instead of silently running the job; the 1-minute limit is kept
  but now fails loudly instead of returning a partial report. Valid data produces byte-identical
  output.

## 3. Adding the delivery trip type without it going silently wrong

`Trip` is a sealed interface, and every place that depends on the kind of trip is a `switch` with
no `default`. I tried adding `DELIVERY` on a scratch copy (`evidence/new-trip-type-experiment.txt`),
and the build stops in this order: the parser (`TripParser`), then the earnings rule
(`EarningsCalculator`), then what deliveries add to the reports (`SettlementLedger`). Nothing compiles until
each of the three has been decided. A delivery line that reaches an old build is rejected by
`TripKind.fromTag`, never skipped. `TripKindTest` also fails if the list of kinds and the list of
`Trip` types drift apart.

What this does not cover: it makes the code say "decide here", it cannot decide the rate. The
delivery earnings rule is still the business's call.

## 4. The improvement: reconciliation control totals

Finance spot-checks money by hand because nothing independent tells them a run was complete. Each
run now counts the records read and the trips settled, by kind (zero kinds included), and refuses
to produce a report if the two disagree. It prints one line on stderr:
`reconciled: 9000 trips settled from 9000 records in 150 logs (STANDARD 8338, POOL 662)`.

The value is in the check being independent of the money arithmetic: finance can verify it with
`cat data/*.log | wc -l` in a second, and a kind that suddenly shows 0 on a day it should not is
visible at a glance. It goes to stderr so the stdout report stays identical. Its limit is that it
proves nothing was dropped, not that a rate is right; the oracle covers that.

## 5. What was and was not verified here

- Stress after the fixes: 0 wrong and 0 crashed in 2,600 runs (5 x 200 on 16 threads, 3 x 500 on 8,
  1 x 100 on 1), every reader closed, `run` identical to the oracle 5 times out of 5, and the
  256-descriptor scenario that broke the original is clean (`evidence/after`).
- **The Maven build was not run in the environment where this was written** (no Maven, no network).
  `pom.xml` is checked as well-formed XML only. The 118 tests were compiled and run against
  small stand-ins for the JUnit and Mockito APIs I used, with all 118 passing, and with 15 injected bugs all caught
  by them. Run `mvn verify` once before the review. The JaCoCo gate is set at 90% line and branch
  because I could not measure coverage; raise it to what the real report shows.
