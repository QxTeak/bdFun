"""汇总独立包 material-frames 的原始 Window.FrameMetrics 记录。"""
import argparse
import math
from pathlib import Path
import re
import statistics


def percentile(values, p):
    return sorted(values)[math.ceil(len(values) * p) - 1] / 1_000_000


def summarize(data):
    header = re.search(r'frames_ns total,deadline,draw,gpu dropped=(\d+)', data)
    rows = [tuple(map(int, line.split(','))) for line in data.splitlines()
            if re.fullmatch(r'-?\d+(,-?\d+){3}', line)]
    if not header or len(rows) < 10:
        raise ValueError('缺少有效帧数据')
    total = [row[0] for row in rows]
    overruns = [t - d for t, d, *_ in rows if d > 0]
    if not overruns:
        raise ValueError('设备没有提供截止时间')
    longest = current = 0
    for value in overruns:
        current = current + 1 if value > 0 else 0
        longest = max(longest, current)
    return dict(frames=len(total), missing=int(header[1]),
                totalP50=percentile(total, .5), totalP95=percentile(total, .95), totalP99=percentile(total, .99),
                overrunP95=percentile(overruns, .95),
                latePct=100 * sum(v > 0 for v in overruns) / len(overruns), streak=longest,
                drawP95=percentile([x[2] for x in rows], .95))


def main():
    parser = argparse.ArgumentParser(description='同一场景每轮一份文件，时间单位为毫秒')
    parser.add_argument('files', nargs='+', type=Path)
    args = parser.parse_args()
    samples = [summarize(f.read_text()) for f in args.files]
    print('run', *samples[0])
    for path, sample in zip(args.files, samples):
        print(path.name, *(round(v, 3) for v in sample.values()))
    print('median', *(round(statistics.median(s[k] for s in samples), 3) for k in samples[0]))


if __name__ == '__main__':
    main()
