# Fixed-seed experiment results

All candidates are included, independently of corpus acceptance. Three trials per candidate are repeated measurements, not independent maps.

| Profile | Maps | Wins/trials | Mean gaps | Mean enemies | Tile distance |
|---|---:|---:|---:|---:|---:|
| easy | 20 | 60/60 | 0.90 | 1.65 | 1.66% |
| medium | 20 | 60/60 | 1.35 | 1.25 | 2.43% |
| hard | 20 | 60/60 | 1.30 | 3.60 | 3.03% |

Tile distance is the mean pairwise fraction of unequal tile cells across same-size maps, including shared empty sky and ground. It measures layout change, not perceived quality.

Hazard density = (gap columns + enemy tiles) / level width. It excludes obstacle blocks and is a limited structural proxy.

Difficulty names describe generation parameters. Human difficulty was not measured. The A* agent uses a 40 ms wall-clock budget per action, so exact trials and runtimes may vary across machines.

No human playtest or timed live rehearsal has been completed by this automated workflow.
