# JSELH - Procedural Mario Level Generation
DOC REPORT LINK: https://docs.google.com/document/d/1GtftFes9dH-YQ6HjCxRwsQqeB4q8dA7HsHfD1Jmk3-Q/edit?usp=sharing
Report: [Report.pdf](Report.pdf)
Presentation: https://drexel0-my.sharepoint.com/:p:/g/personal/sm4872_drexel_edu/IQChFA4aGG52SZWpjPpgrzaYAfs5ikogLZcIHQiy9-AI-1I?e=iXhcsO

CS 611/387: Game AI, Project 4. Team: **Logan Voravong, Eliazar Suntono, Shone Mathew, Joseph, Hugo**.

JSELH adds a seeded constructive generator to the supplied Mario AI Framework 0.8.0. A pacing grammar alternates challenges with recovery areas. Conservative geometric rules protect approaches, landings and boundaries. The engine's Robin Baumgarten A* agent validates candidates, and recorded action traces provide repeatable evidence of completion.

## Setup

Install **JDK 17 or later**, with `java` and `javac` on PATH. Run the following from this repository's root. A POSIX shell is required for the convenience scripts (macOS, Linux, or WSL). No Maven, Gradle, Python packages or network downloads are needed for generation, evaluation or Java tests.

```sh
sh scripts/build.sh
sh scripts/test.sh --engine
# Optional data-integrity checks (Python 3 standard library):
python3 -m unittest discover -s tests -p 'test_*.py'
```

The tests regenerate and replay all 24 submitted levels, and exercise deterministic generation, constraints, invalid maps, traces and metrics. Successful test output ends with `PASS: 4275 checks`. Agent smoke results can vary with machine load; saved corpus replays do not use A* search.

## Generate and play

```sh
# Generate one candidate, require an A* win, verify its replay, and export map + trace.
./scripts/jselh generate --seed 42 --difficulty hard --out build/my-level.txt

# Replay the exact recorded actions, headlessly.
./scripts/jselh replay --level build/my-level.txt --trace build/my-level.txt.trace

# Play a submitted map yourself (graphical desktop required).
./scripts/jselh play --level levels/JSELH/hard-01.txt

# Watch the supplied A* agent in a game window.
./scripts/jselh play --level levels/JSELH/medium-01.txt --agent astar
```

Human controls: arrow keys to move, **S** to jump, **A** to run/fire (see the supplied human agent). Close the game window to exit. Images resolve automatically from the framework directory.

Difficulties: `easy`, `medium`, `hard`. Width defaults to 150 columns and accepts 80..500. Height is fixed at 16. Existing output maps are not overwritten. By default a failed playthrough exits nonzero and does not export a level. `--raw true` explicitly exports a structurally checked candidate without engine validation. The CLI prints that distinction. Run `./scripts/jselh help` for all commands. Rebuild after source edits; the launcher builds automatically only when classes are absent.

## Submitted levels and reproducibility

- [24 level files](levels/JSELH): eight per difficulty, each 150x16, with explicit `M` and `F` markers.
- [Corpus manifest](experiments/corpus/manifest.csv): exact seeds, generator version, SHA-256 and traces.
- [Acceptance log](experiments/corpus/attempts.csv): every selection attempt, including failures if encountered. All 24 reference attempts won.

```sh
./scripts/jselh verify
# Build another acceptance-filtered corpus in fresh directories, bounded at 100 attempts/profile.
./scripts/jselh corpus --levels build/new-levels --evidence build/new-evidence --count 8 --attempts 100
```

Candidate map bytes are deterministic from `(seed, difficulty, width, JSELH-1)`. The acceptance agent has a 40 ms wall-clock search budget per action; fresh playthrough outcomes and therefore fresh corpus selection may differ by machine. The supplied manifest fixes the accepted seeds. `verify` regenerates these maps, checks hashes and uniqueness, and requires every saved action trace to win with exactly the recorded frame count. Trace headers bind the actions to the map hash, 200-second timer and small-Mario state.

## Reproduce the experiments

```sh
# 20 unfiltered seeds (0..19) per profile, three A* trials per candidate: 180 games.
./scripts/jselh evaluate --out experiments/rerun-1 --candidates 20 --trials 3
python3 scripts/summarize.py experiments/rerun-1
```

Use a fresh output directory. The reference run is under [experiments/reference](experiments/reference), including all 60 candidate maps, 180 trial rows, environment, summaries and a standalone SVG chart. Summary generation requires only Python 3's standard library.

| Profile | Distinct maps | Wins/trials | Mean gap columns | Mean enemies | Mean pairwise tile difference |
|---|---:|---:|---:|---:|---:|
| Easy | 20 | 60/60 | 0.90 | 1.65 | 1.66% |
| Medium | 20 | 60/60 | 2.05 | 1.25 | 2.43% |
| Hard | 20 | 60/60 | 2.65 | 3.60 | 3.03% |

All 60 candidates passed structural checks. These are actual measurements, not expected targets. Three trials of one map are repeated measurements, not three independent maps. Tile difference includes shared sky and ground. Hazard density counts gap columns plus enemies per map column and excludes obstacle blocks. Difficulty labels describe parameters; the experiment does not establish human difficulty. Medium does not increase every metric monotonically over easy because pattern sampling changes content mix.

**Limits:** 100% agent success suggests the conservative generator may be too easy for this agent. Modular content can repeat, only goombas appear as enemies, and no human enjoyment or fairness study was conducted. A winning trace establishes a route under the engine's physics, not universal fairness. No human playtest or timed live presentation rehearsal is claimed.

## Architecture and team work packages

| Assigned developer | Module | Responsibility |
|---|---|---|
| Logan Voravong | `jselh/planning`, `levelGenerators/jselh` | Configuration, difficulty, pacing, sequencing, framework adapter |
| Eliazar Suntono | `jselh/terrain` | Ground, gaps, obstacles, stairs, protected traversal geometry |
| Shone Mathew | `jselh/content` | Enemies, coins, blocks, clearance, difficulty composition |
| Joseph | `jselh/validation` | Structural checks, engine playthroughs, recording, replay, acceptance |
| Hugo | `jselh/tooling`, `scripts` | CLI, experiments, metrics, manifests and summaries |

Each developer has an assigned coding subsystem. Team planning notes, report drafts, presentation files and document-authoring scripts are maintained separately from this code repository. This implementation was prepared with AI assistance; actual developer contributions and Git authorship should reflect team review and work.

## Third-party code, libraries and assets

The engine, bundled generators, playing agents, existing levels and assets were supplied with the assignment and are third-party material; the original README is retained as [FRAMEWORK_README.md](FRAMEWORK_README.md). JSELH source is in `src/jselh` and `src/levelGenerators/jselh`. We did not train a model or copy templates from the example levels.

- **Mario AI Framework 0.8.0**, Ahmed Khalifa and contributors: https://github.com/amidos2006/Mario-AI-Framework. Based on work by Sergey Karakovskiy, Noor Shaker, Julian Togelius and Markus Persson. See FRAMEWORK_README.md for full credits and research-use notice.
- **Robin Baumgarten A* agent**, bundled under `src/agents/robinBaumgarten`: used as provided for validation, not claimed as our algorithm.
- **Mario graphics**, supplied by the framework and owned by Nintendo. Preserve its noncommercial research context.
- **Java standard library**: all generator, validation and experiment runtime code.
- **Python standard library**: summary CSV/JSON/Markdown/SVG generation.

No independent license for the supplied framework was included in this folder. This project does not relicense that material. No external datasets, ML packages or paid services are required to run the generator.
