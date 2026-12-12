# Alex’s Caves legacy source experiment: optimization report

[README](README.md) · [Benchmark contribution guide](CONTRIBUTING.md)

## Recorded results

“Original” means the compatible native baseline before the measured optimization.
It does not compare a running Minecraft 1.21.1 instance with Minecraft 26.1.2.
The numbers describe only the operation named in each row.

| Measured operation | Unit | Original median | Optimized median | Samples per variant |
|---|---|---:|---:|---:|
| Render setup lookup time | nanoseconds / lookup | 796.527 | 72.9633 | 30 |
| Render setup allocation | bytes / lookup | 464 | 0 | 30 |

![Original versus optimized measurements](benchmarks/results/original-vs-optimized.svg)

[Raw measured CSV](benchmarks/results/alexscaves-render-setup-cache-steady.csv) · [Normalized plotting data](benchmarks/results/comparison.csv) · [Machine-readable summary](benchmarks/results/summary.json)

## Scope: retained custom-source experiment

These measurements belong to the preserved legacy/custom native source work.
They are not measurements of the separately published AlexContinued community
artifact used for compatibility, and they do not establish that this unfinished
legacy source is a complete playable mod. The main README describes that status.

## What changed

The experiment compares equivalent uncached native render setup against the
production bounded render-setup cache. Repeated setup lookups reuse prepared
state instead of rebuilding temporary structures. The cache has an eviction bound;
it is not an unbounded collection keyed by every encountered object.

## Measurement protocol and limits

The steady-state comparison uses 200,000 warmup iterations per variant, thirty
retained samples, and 5,000 lookups per measured sample. The raw CSV records lookup
nanoseconds and allocated bytes. No new measurement was fabricated from startup
logs or from the community build. The chart is a retained historical experiment;
CPU timings vary substantially across samples, so every retained point is shown.
These numbers are not whole-game FPS or retained-heap measurements.

## Recreate the plot

Install the plotting requirements in a separate Python environment, then run:

```sh
python3 -m pip install -r benchmarks/requirements.txt
python3 benchmarks/plot.py
```

The plotting script reads only committed comparison.csv. It does not inspect local
logs, authentication, launcher configuration, user directories, or network data.
Bars represent medians, dots show individual retained samples, and whiskers show
the interquartile range when enough samples are present. A single aggregate is
shown as a scalar with no invented uncertainty. SVG and PNG outputs are retained.

## Privacy and interpretation

Committed data retains sample numbers, units, game/toolchain versions, source
revisions, and integrity hashes. Names, player IDs, IP/MAC addresses, hostnames,
absolute workspace paths, tokens, and credentials are omitted. Original creator
attribution and license notices remain intact in the source repository.

Allocation is newly allocated bytes on the measuring thread; it is not retained
heap, RSS, or GPU memory. CPU time is not player-visible network latency. A cache
can reduce allocation while retaining memory, and multithreading can add overhead.
Neither a successful build nor a shorter startup log is a performance benchmark.
Full-modpack TPS, FPS, memory, and multiplayer behavior need their own matched
workloads before those broader improvements can be claimed.
