# Lines of Action AI

A standalone, sanitized showcase of the Java search engine I built for Lines of Action. The original engine placed first in an end-of-term elimination tournament involving more than ten student engines.

This repository focuses on the engineering core rather than the course server protocol:

- iterative deepening under a strict 4.9-second decision budget;
- alpha-beta pruning with captures-first move ordering;
- four-part board evaluation: connected components, material, centralization and adjacency;
- deterministic Zobrist hashing;
- transposition entries with `EXACT`, `LOWER` and `UPPER` bounds;
- reproducible counters for nodes, cutoffs, cache hits, stores and completed depth.

## Run the tests

Java 21 or newer is recommended.

```bash
bash scripts/test.sh
```

## Run the benchmark

The default benchmark uses the standard opening position and the original 4.9-second budget:

```bash
bash scripts/benchmark.sh
```

Pass a shorter budget in milliseconds for a quick local check:

```bash
bash scripts/benchmark.sh 1000
```

Results vary with hardware and JVM warm-up. Opening positions typically complete depth 5 or 6 because the branching factor is high; later positions with fewer legal moves can approach depth 20. The benchmark reports the actual result from the current machine instead of storing a universal performance claim.

## Why bound types matter

An alpha-beta search does not always compute an exact score. A cutoff may only prove that a position is at least or at most a given value. Reusing every cached score as exact can therefore change future decisions incorrectly. `TranspositionTable` stores the bound type, and `CPUPlayer` uses it to narrow the current alpha-beta window safely.

## Background

The engine was originally developed by Abdessamad Cherifi during a software-engineering course at École de technologie supérieure. This public version removes course-specific networking and packaging, uses deterministic hashing, adds measurement instrumentation and corrects transposition-table semantics.
