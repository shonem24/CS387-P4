"""Independent checks of delivered data and summarization failure handling. Standard library only."""
import csv
import hashlib
import importlib.util
import json
import shutil
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location('summary', ROOT/'scripts/summarize.py')
summary = importlib.util.module_from_spec(spec)
spec.loader.exec_module(summary)

class ExperimentChecks(unittest.TestCase):
    def test_complete_fixed_design_and_hashes(self):
        with (ROOT/'experiments/reference/trials.csv').open() as stream:
            rows = list(csv.DictReader(stream))
        self.assertEqual(len(rows), 180)
        actual = {(r['difficulty'],int(r['seed']),int(r['trial'])) for r in rows}
        self.assertEqual(actual, {(d,s,t) for d in ('easy','medium','hard') for s in range(20) for t in range(1,4)})
        for row in rows:
            data=(ROOT/f'experiments/reference/maps/{row["difficulty"]}-{row["seed"]}.txt').read_bytes()
            self.assertEqual(hashlib.sha256(data).hexdigest(),row['sha256'])
        stats=json.loads((ROOT/'experiments/reference/summary.json').read_text())
        for group in stats:
            trials=[r for r in rows if r['difficulty']==group['difficulty']]
            self.assertEqual(sum(r['status']=='WIN' for r in trials),group['wins'])
            self.assertEqual(len({r['sha256'] for r in trials}),group['unique_maps'])

    def test_corpus_manifest_balanced_and_separate(self):
        with (ROOT/'experiments/corpus/manifest.csv').open() as stream:
            rows=list(csv.DictReader(stream))
        self.assertEqual(len(rows),24)
        for difficulty in ('easy','medium','hard'):
            self.assertEqual(sum(r['difficulty']==difficulty for r in rows),8)
        self.assertEqual(len({r['sha256'] for r in rows}),24)
        self.assertTrue(all(int(r['seed'])>=10000 for r in rows))

    def test_duplicate_trial_rejected(self):
        with tempfile.TemporaryDirectory() as temp:
            folder=Path(temp)
            source=(ROOT/'experiments/reference/trials.csv').read_text()
            (folder/'trials.csv').write_text(source+source.splitlines()[1]+'\n')
            with self.assertRaisesRegex(ValueError,'Duplicate trial'):
                summary.summarize(folder)

    def test_missing_trial_rejected(self):
        with tempfile.TemporaryDirectory() as temp:
            folder=Path(temp)
            source=(ROOT/'experiments/reference/trials.csv').read_text().splitlines()
            (folder/'trials.csv').write_text('\n'.join([source[0]]+source[2:])+'\n')
            with self.assertRaisesRegex(ValueError,'Incomplete repeated trials'):
                summary.summarize(folder)

if __name__=='__main__':
    unittest.main()
