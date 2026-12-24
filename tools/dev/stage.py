#!/usr/bin/env python3
"""Keeps a second copy of the project that always compiles, so tests can run while other people edit.

stage.py [unit]   Copies the working tree, then replaces every package that does not compile by its last good version.
                  With a unit such as content/gas its errors are printed and stop the run instead.

gametest.py uses build() directly.
"""
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

SOURCE = Path(__file__).resolve().parents[2]
STAGE = Path(os.environ.get('ATOMWORKS_STAGE', '/tmp/atomworks-stage'))
GOOD = STAGE.parent / (STAGE.name + '-good')
JAVA = 'common/src/main/java/com/chesy/atomworks/'
UNIT = re.compile(r'com/chesy/atomworks/((?:content|mixin|compat)/[^/]+|ponder|[^/]+)(?:/|\.java)')
LOADER = os.environ.get('ATOMWORKS_LOADER')
TASKS = [':%s:compileJava' % LOADER] if LOADER else [':common:compileJava', ':neoforge:compileJava', ':fabric:compileJava']


SKIP = {'.git', 'build', '.gradle', 'runs', '__pycache__', '.cache'}


def sync(source, target):
    """Mirrors a folder, only touches files that differ."""
    target.mkdir(parents=True, exist_ok=True)
    seen = set()
    with os.scandir(source) as entries:
        for entry in entries:
            if entry.name in SKIP:
                continue
            seen.add(entry.name)
            other = target / entry.name
            if entry.is_dir():
                sync(Path(entry.path), other)
                continue
            stat = entry.stat()
            if not other.exists() or other.stat().st_size != stat.st_size or int(other.stat().st_mtime) != int(stat.st_mtime):
                shutil.copy2(entry.path, other)
    for entry in list(target.iterdir()):
        if entry.name not in seen and entry.name not in SKIP:
            shutil.rmtree(entry) if entry.is_dir() else entry.unlink()


def units():
    result = {}
    for path in (STAGE / JAVA).rglob('*.java'):
        relative = str(path.relative_to(STAGE / JAVA))
        match = re.match(r'((?:content|mixin|compat)/[^/]+|ponder)/', relative)
        if match:
            result.setdefault(match.group(1), None)
    return sorted(result)


def compile_stage():
    run = subprocess.run(['./gradlew', '--daemon', '--console=plain', '-q', '--continue', *TASKS], cwd=STAGE, capture_output=True, text=True)
    text = run.stdout + run.stderr
    errors = re.findall(r'^(?:\s*)(/\S+\.java):(\d+): error: (.*)$', text, re.M)
    return run.returncode == 0, errors, text


def restore(unit):
    target, good = STAGE / JAVA / unit, GOOD / JAVA / unit
    if good.exists():
        sync(good, target)
        return True
    head = subprocess.run(['git', 'archive', 'HEAD', JAVA + unit], cwd=SOURCE, capture_output=True)
    shutil.rmtree(target, ignore_errors=True)
    if head.returncode == 0 and head.stdout:
        subprocess.run(['tar', 'x', '-C', str(STAGE)], input=head.stdout, check=True)
    return True


def build(loader=None):
    """Returns (ok, {broken package: error lines}, message). Broken packages were replaced by their last good version."""
    global LOADER, TASKS
    if loader:
        LOADER, TASKS = loader, [':%s:compileJava' % loader]
    sync(SOURCE, STAGE)
    problems = {}
    for _ in range(8):
        ok, errors, text = compile_stage()
        if ok:
            # Only a build of both loaders proves that a package is good.
            for unit in units() if not LOADER else ():
                if unit not in problems:
                    sync(STAGE / JAVA / unit, GOOD / JAVA / unit)
            return True, problems, 'Stage compiles' + (', older version used for: ' + ', '.join(problems) if problems else '')
        broken = {}
        for path, line, message in errors:
            match = UNIT.search(path)
            broken.setdefault(match.group(1) if match else path, set()).add('%s:%s %s' % (path.split('/atomworks/')[-1], line, message))
        if not broken:
            return False, problems, '\n'.join(l for l in text.splitlines() if 'duplicate input' not in l)[-3000:]
        candidates = [u for u in broken if u.startswith(('content/', 'mixin/', 'compat/', 'ponder')) and u not in problems]
        if not candidates:
            return False, problems, '\n'.join('Errors in ' + unit + '\n' + '\n'.join(sorted(lines)[:20]) for unit, lines in broken.items())
        for unit in candidates:
            restore(unit)
            problems[unit] = sorted(broken[unit])
    return False, problems, 'The staging copy still does not compile'


def main():
    wanted = sys.argv[1] if len(sys.argv) > 1 else None
    ok, problems, message = build()
    if wanted in problems:
        print('Errors in ' + wanted)
        print('\n'.join(problems[wanted][:60]))
        return 1
    print(message)
    return 0 if ok else 1


if __name__ == '__main__':
    sys.exit(main())
