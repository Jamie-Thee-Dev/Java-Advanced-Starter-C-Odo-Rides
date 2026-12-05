"""Independent oracle: recomputes the `run` report from data/*.log without any Java code.
Run from the repository root:  python3 src/test/resources/oracle/expected_run_output.py"""
import glob
totals, pool_fares, notes = {}, 0, set()
for path in sorted(glob.glob("data/*.log")):
    for line in open(path, encoding="utf-8"):
        driver, trip, kind, fare = line.rstrip("\n").split(",")
        fare = int(fare)
        share = {"STANDARD": 80, "POOL": 70}[kind]
        totals[driver] = totals.get(driver, 0) + fare * share // 100
        if kind == "POOL":
            pool_fares += fare
            notes.add(f"Pool trip {trip} for {driver}: fare {fare}, driver share 70%")
print("Earnings per driver (pesewas):")
for driver in sorted(totals):
    print(f"  {driver}: {totals[driver]}")
print(f"Pool fares collected: {pool_fares} ({len(notes)} pool trips)")
print(f"Total paid to drivers: {sum(totals.values())}")
