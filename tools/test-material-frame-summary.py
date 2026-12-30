import runpy
import unittest
from pathlib import Path

summarize = runpy.run_path(str(Path(__file__).with_name('material-frame-summary.py')))['summarize']


class FrameSummaryTest(unittest.TestCase):
    def test_deadline_and_streak(self):
        durations = [1, 3, 4, 2, 5, 6, 7, 1, 2, 2]
        data = 'frames_ns total,deadline,draw,gpu dropped=2\n' + '\n'.join(
            f'{t * 1000000},2000000,500000,-1' for t in durations)
        row = summarize(data)
        self.assertEqual((50, 3, 7, 5, 2), tuple(row[key] for key in
                         ('latePct', 'streak', 'totalP95', 'overrunP95', 'missing')))

    def test_crash_is_not_zero_jank(self):
        with self.assertRaises(ValueError):
            summarize('instrumentation failed')


if __name__ == '__main__':
    unittest.main()
