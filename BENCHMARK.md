# Opening benchmark

Command:

```bash
bash scripts/benchmark.sh
```

Sample run on July 16, 2026:

```text
position=standard-opening
time_limit_ms=4900
best_move=B8-D6
completed_depth=5
nodes=1463657
alpha_beta_cutoffs=143421
transposition_hits=30613
transposition_stores=163534
elapsed_ms=4311
```

This is one local measurement, not a universal speed claim. JVM warm-up, processor speed and system load affect the counters completed within the time budget. The benchmark command is the source of truth for the current machine.
