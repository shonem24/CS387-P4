#!/usr/bin/env python3
"""Summarize all fixed-seed trials. Standard library only; outputs CSV, JSON, Markdown, SVG."""
import argparse
import csv
import itertools
import json
import statistics
from pathlib import Path


def summarize(folder):
    folder = Path(folder)
    with (folder / 'trials.csv').open() as stream:
        rows = list(csv.DictReader(stream))
    if not rows:
        raise ValueError('No trial data')
    summaries = []
    for difficulty in ('easy', 'medium', 'hard'):
        trials = [r for r in rows if r['difficulty'] == difficulty]
        candidates = {int(r['seed']): r for r in trials}
        if not candidates:
            raise ValueError('Missing difficulty: ' + difficulty)
        keys = [(r['seed'], r['trial']) for r in trials]
        if len(keys) != len(set(keys)):
            raise ValueError('Duplicate trial')
        counts = {seed: sum(int(r['seed']) == seed for r in trials) for seed in candidates}
        if len(set(counts.values())) != 1:
            raise ValueError('Incomplete repeated trials')
        maps = [(folder / 'maps' / f'{difficulty}-{seed}.txt').read_text() for seed in candidates]
        distances = [sum(x != y for x, y in zip(a.replace('\n',''), b.replace('\n',''))) / len(a.replace('\n',''))
                     for a, b in itertools.combinations(maps, 2)]
        wins = sum(r['status'] == 'WIN' for r in trials)
        summaries.append(dict(
            difficulty=difficulty, candidates=len(candidates), trials=len(trials), wins=wins,
            win_rate=wins / len(trials), structural_rate=sum(r['structural'] == 'true' for r in candidates.values()) / len(candidates),
            mean_completion=statistics.mean(float(r['completion']) for r in trials),
            mean_gaps=statistics.mean(int(r['gaps']) for r in candidates.values()),
            mean_gap_tiles=statistics.mean(int(r['gap_tiles']) for r in candidates.values()),
            mean_enemies=statistics.mean(int(r['enemies']) for r in candidates.values()),
            mean_coins=statistics.mean(int(r['coins']) for r in candidates.values()),
            mean_hazard_density=statistics.mean(float(r['hazard_density']) for r in candidates.values()),
            mean_pairwise_tile_distance=statistics.mean(distances) if distances else 0,
            unique_maps=len({r['sha256'] for r in candidates.values()}),
            mean_millis=statistics.mean(int(r['millis']) for r in trials)))
    with (folder / 'summary.csv').open('w', newline='') as stream:
        writer = csv.DictWriter(stream, fieldnames=list(summaries[0]))
        writer.writeheader(); writer.writerows(summaries)
    (folder / 'summary.json').write_text(json.dumps(summaries, indent=2) + '\n')
    text = ['# Fixed-seed experiment results', '',
            'All candidates are included, independently of corpus acceptance. Three trials per candidate are repeated measurements, not independent maps.', '',
            '| Profile | Maps | Wins/trials | Mean gaps | Mean enemies | Tile distance |',
            '|---|---:|---:|---:|---:|---:|']
    for s in summaries:
        text.append(f"| {s['difficulty']} | {s['candidates']} | {s['wins']}/{s['trials']} | {s['mean_gaps']:.2f} | {s['mean_enemies']:.2f} | {s['mean_pairwise_tile_distance']:.2%} |")
    text += ['', 'Tile distance is the mean pairwise fraction of unequal tile cells across same-size maps, including shared empty sky and ground. It measures layout change, not perceived quality.', '',
             'Hazard density = (gap columns + enemy tiles) / level width. It excludes obstacle blocks and is a limited structural proxy.', '',
             'Difficulty names describe generation parameters. Human difficulty was not measured. The A* agent uses a 40 ms wall-clock budget per action, so exact trials and runtimes may vary across machines.', '',
             'No human playtest or timed live rehearsal has been completed by this automated workflow.']
    (folder / 'RESULTS.md').write_text('\n'.join(text) + '\n')
    # Scientific data chart, standalone SVG, no plotting dependency required.
    svg = ['<svg xmlns="http://www.w3.org/2000/svg" width="960" height="480" viewBox="0 0 960 480">',
           '<rect width="960" height="480" fill="white"/>',
           '<style>text{font-family:Arial,sans-serif;fill:#14283b}</style>',
           '<text x="50" y="42" font-size="26">Fixed-seed candidate evaluation</text>',
           '<text x="50" y="75" font-size="16">60 maps, 3 A* trials each. Structural metrics use each map once.</text>']
    for i, s in enumerate(summaries):
        y = 140 + 100*i
        svg += [f'<text x="50" y="{y}" font-size="20">{s["difficulty"].title()}</text>',
                f'<rect x="170" y="{y-24}" width="{340*s["win_rate"]:.2f}" height="30" fill="#168477"/>',
                f'<text x="530" y="{y}" font-size="18">{s["wins"]}/{s["trials"]} wins</text>',
                f'<text x="700" y="{y}" font-size="18">{s["mean_gap_tiles"]:.2f} gap tiles/map</text>']
    svg += ['<text x="50" y="450" font-size="15">Agent success demonstrates a route. It does not measure human fairness or enjoyment.</text>', '</svg>']
    (folder / 'results.svg').write_text('\n'.join(svg))
    return summaries

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('folder', nargs='?', default='experiments/reference')
    args = parser.parse_args()
    for item in summarize(args.folder):
        print(f"{item['difficulty']}: {item['wins']}/{item['trials']} wins, {item['unique_maps']} unique maps")
