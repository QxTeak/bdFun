#!/usr/bin/env python3
"""准备构建所需的固定 AdaptiveTeakUI 提交。"""
import argparse
from pathlib import Path
import subprocess
import tempfile


ROOT = Path(__file__).resolve().parents[1]
REVISION = (ROOT / 'gradle/adaptive-teakui/revision').read_text().strip()
TARGET = ROOT / '.local' / f'AdaptiveTeakUI-{REVISION}'
PATCHES = [
    ROOT / 'tools/adaptive-teakui-hyper.patch',
    ROOT / 'tools/adaptive-teakui-compiler-test.patch',
]
UPSTREAM = 'https://github.com/AritxOnly/AdaptiveTeakUI.git'


def apply_host_patches(checkout):
    # 固定快照复用时逐个检查，已有补丁与本次新增的补丁可以共存。
    command = ['git', '-C', checkout, 'apply']
    for patch in PATCHES:
        applied = subprocess.run([*command, '--reverse', '--check', patch], capture_output=True)
        if applied.returncode != 0:
            subprocess.run([*command, patch], check=True)


def sync_sdk_location():
    # Android Studio 将 SDK 路径写在宿主 local.properties，组合构建使用自己的 settingsDir。
    properties = ROOT / 'local.properties'
    if properties.is_file():
        for line in properties.read_text(encoding='utf-8').splitlines():
            if line.startswith('sdk.dir='):
                (ROOT / 'gradle/adaptive-teakui/local.properties').write_text(line + '\n', encoding='utf-8')
                break


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, help='含固定提交的本地 Git 仓库（离线构建）')
    args = parser.parse_args()
    sync_sdk_location()
    if TARGET.exists():
        head = subprocess.check_output(['git', '-C', TARGET, 'rev-parse', 'HEAD'], text=True).strip()
        if head != REVISION:
            raise SystemExit(f'已有目录 {TARGET} 的 HEAD 不匹配 {REVISION}')
        apply_host_patches(TARGET)
        return
    TARGET.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=TARGET.parent) as directory:
        checkout = Path(directory) / 'source'
        subprocess.run(['git', 'init', '--quiet', checkout], check=True)
        remote = args.source.resolve() if args.source else UPSTREAM
        subprocess.run(['git', '-C', checkout, 'fetch', '--quiet', '--depth=1', remote, REVISION], check=True)
        subprocess.run(['git', '-C', checkout, 'checkout', '--quiet', '--detach', REVISION], check=True)
        apply_host_patches(checkout)
        checkout.rename(TARGET)
    print(f'AdaptiveTeakUI {REVISION}: {TARGET}')


if __name__ == '__main__':
    main()
