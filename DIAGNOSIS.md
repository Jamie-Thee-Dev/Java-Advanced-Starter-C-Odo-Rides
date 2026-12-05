# Diagnosis: Odo Rides settlement job

Written and committed **before any code change**. Everything below was observed on the
starter as delivered; raw output is in `evidence/before/`.

## 1. What I observed

| Observation | Evidence | Kind |
|---|---|---|
| `stress` (200 runs, 16 threads) gives 22-50 wrong runs out of 200 and 5-45 runs with a crashed worker. Different on every invocation. | `stress-200x16-run1..5.txt` | Intermittent, load-only |
| `stress 500 8`: 71-177 wrong out of 500, 5-46 crashed. | `stress-500x8-run1..3.txt` | Intermittent, load-only |
| `stress 100 1` (one thread): 0 wrong, 0 crashed. | `stress-100x1-single-thread.txt` | The arithmetic is right; the failures need concurrency |
| `run` five times on identical data produces five different outputs. | `run-1..5.txt` | Intermittent |
| Crashed workers all died with `ConcurrentModificationException` (300 runs, 16 threads, probe). | probe output, see section 2 (D4) | Intermittent |
| Wrong runs with no crashed worker at all: 19 of the 80 failing runs listed across the stress files. One reported 28,972,754 instead of 31,961,066 with nothing to indicate a problem. | `stress-*.txt` | Silent, intermittent |
| Log readers opened 30,000, closed 0 on every stress run. | every `stress-*.txt` | Deterministic |
| With a 256-descriptor limit the leak turns into `Too many open files`: run 1 is fine, run 2 prints one line per skipped file, carries on, and reports 21.7M instead of 31.9M even on one thread, and run 3 cannot even list the directory (`FileSystemException: data: Too many open files`). In stress mode the harness's own uncaught-exception handler swallows that, so the process exits with code 1 and prints nothing. | `fd-leak-ulimit256.txt` | Deterministic given enough runs and little GC; worse the longer the JVM lives |
| A `DELIVERY` row is skipped with no message; exit is normal and the total looks plausible. | `unknown-type-delivery.txt` | Deterministic, silent |
| One malformed line kills the worker thread; the rest of that file is lost; the job still prints a total as if all was well. | `malformed-line.txt` | Deterministic |

## 2. Defects, root cause, why intermittent, business risk

**D1. Failures are turned into valid-looking numbers (silent data loss).**
`processFile` catches `IOException`, prints one line and returns. Records with a type other
than `STANDARD` or `POOL` fall through the `if / else if` and are dropped. A malformed line
throws inside a pool thread (`execute`, not `submit`), the thread dies and the rest of the
file is never read. `awaitTermination`'s result is ignored, so a timeout would also yield a
partial report. Nothing marks the output as incomplete.
*Deterministic.* It happens every time the input triggers it.
*Risk:* a driver is underpaid by whole trips and nobody is told.

**D2. `totals` is a `HashMap` updated with get-then-put from many threads.**
`put(key, getOrDefault(key, 0) + x)` is a read-modify-write. Two threads read the same old
value, and one update is lost. `HashMap` is also not safe for concurrent structural change.
*Intermittent:* it needs two threads on the same driver within the same few nanoseconds.
There are only 12 drivers and 16 threads, so it is frequent under load and absent on one thread.
*Risk:* random drivers are underpaid by an amount that changes on every run.

**D3. `poolFares = poolFares + value` is a non-atomic `long` update.**
Same lost-update mechanism on a shared field; the pool report is wrong by the lost fares.
*Intermittent*, and independent of D2, so the two totals disagree with each other.
*Risk:* the pool report no longer reconciles with what was paid out.

**D4. `warnings` is an `ArrayList` with a check-then-act dedupe.**
Three problems at once: `add` is not thread-safe (lost entries, possible
`ArrayIndexOutOfBounds`); "scan, then add if absent" lets two threads both pass the check;
and the scan iterates the list while another thread modifies it, which is the
`ConcurrentModificationException` that crashes workers. The scan is also O(n^2).
*Intermittent:* needs an overlap between an iteration and an add.
*Risk:* a crash in the middle of a file kills that worker's remaining records (D1), so a
note-list bug turns into missing earnings, and the pool-trip count is wrong.

**D5. Log readers are never closed.**
`processFile` opens a `BufferedReader` and never closes it, on success or on error: 30,000
opened, 0 closed. The JVM's cleaner reclaims descriptors only when GC happens to run, so it
looks fine in short tests and fails in a long-lived process or one with a big heap.
*Intermittent by GC timing; load- and uptime-dependent.* It is the "after a while it fails
to read new trip files" the finance team sees.
*Risk:* once descriptors run out, D1 hides it: files are skipped and the job still reports.

**D6. Adding a trip type means editing an `if / else if` chain that has no default.**
There is no place that says "this record type is not handled", so a new type is dropped by
construction (see D1). This is the founder's "silently wrong for a week" story waiting to
happen with deliveries. Pool-only side effects (`poolFares`, notes) live in the same branch,
so a future type could also forget its own reporting.

Minor, noted and fixed along the way: `FileReader` uses the platform default charset;
`tally()` clears shared fields so one instance cannot be reused or run twice safely; the
pool is never shut down if something throws; magic numbers (80, 70, 1 minute).

## 3. Most dangerous for this business: D1, and specifically unknown types

Money goes out on the strength of these totals, and the founder's stated worst case is a
wrong payout nobody notices. D2-D5 corrupt the numbers but leave visible symptoms (the run
differs from the last one, a worker crashes, finance spot-checks disagree). D1 is the only
defect that produces a clean-looking, **repeatable, systematic** underpayment with no signal at
all, and the delivery launch will route a whole new class of drivers straight into it. D5
is a close second because it manufactures D1 on a long-running host.

## 4. Fix plan (one defect per commit, stress rerun after each)

1. D5: close readers (try-with-resources).
2. D3: `LongAdder` for the pool fare total.
3. D2: `ConcurrentHashMap.merge` for driver totals.
4. D4: concurrent set for settlement notes (also removes the O(n^2) scan).
5. D1: fail the job on unreadable files and malformed records; wait for every task.
6. D1/D6: reject unknown trip types instead of dropping them.
7. Then restructure so D6 cannot recur (sealed types, exhaustive `switch`), add tests,
   and one improvement.

## 5. Corrections made after this was first committed

The first commit of this file was written before any code change and is kept in the history.
Rechecking it against the saved evidence afterwards, I corrected three things, none of which
changes a conclusion: the wrong/crashed ranges in the first table row (I had quoted 22-56 and
5-53 from a first look; the saved files show 22-50 and 5-45); an example of a silent wrong run
(I had quoted a note count that is not in the saved files; the example now is); and the
descriptor-exhaustion sequence, which I had described as the program dying on run 2 when it
is run 3, silently, because stress mode swallows the exception.
