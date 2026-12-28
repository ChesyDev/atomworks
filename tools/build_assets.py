#!/usr/bin/env python3
"""Generates every texture, model, recipe, tag and lang file.

python3 tools/build_assets.py: build all modules in tools/content
python3 tools/build_assets.py ores gas: build only these modules, lang and tags are still merged from all
"""
import fcntl
import importlib
import json
import pkgutil
import sys
import time
import traceback
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import content
from gen.generator import ROOT, Gen, write_atomic

CACHE = ROOT / 'tools/.cache'


def run(name):
    started = time.time()
    gen = Gen(name)
    importlib.import_module('content.' + name).build(gen)
    fragment = CACHE / (name + '.json')
    old = json.loads(fragment.read_text())['files'] if fragment.exists() else []
    changed = sum(write_atomic(ROOT / path, payload) for path, payload in gen.files.items())
    for stale in set(old) - set(gen.files):
        (ROOT / stale).unlink(missing_ok=True)
    write_atomic(fragment, json.dumps({'files': sorted(gen.files), 'lang': gen.langs, 'tags': gen.tags}).encode())
    print('%-18s %4d files, %3d changed, %.1fs' % (name, len(gen.files), changed, time.time() - started))


def merge(names):
    lang, tags, owners = {}, {}, {}
    for name in names:
        fragment = CACHE / (name + '.json')
        if not fragment.exists():
            continue
        data = json.loads(fragment.read_text())
        for path in data['files']:
            if path in owners:
                print('WARNING %s is written by %s and %s' % (path, owners[path], name))
            owners[path] = name
        for key, value in data['lang'].items():
            if lang.get(key, value) != value:
                print('WARNING lang %s differs in %s' % (key, name))
            lang[key] = value
        for loader, entries in data['tags'].items():
            for path, values in entries.items():
                bucket = tags.setdefault((loader, path), [])
                bucket += [v for v in values if v not in bucket]
    # JEI for 1.20.1 keeps the slash of a tag in the key, the others write a dot.
    for key in [key for key in lang if key.startswith('tag.') and key.count('.') > 3]:
        start, path = key.rsplit('.', key.count('.') - 2)[0], key.split('.', 3)[3]
        lang[start + '.' + path.replace('.', '/')] = lang[key]
    write_atomic(ROOT / 'common/src/generated/resources/assets/atomworks/lang/en_us.json',
                 (json.dumps(dict(sorted(lang.items())), indent=2, ensure_ascii=False) + '\n').encode())
    for (loader, path), values in tags.items():
        write_atomic(ROOT / loader / 'src/generated/resources' / (path + '.json'),
                     (json.dumps({'replace': False, 'values': values}, indent=2) + '\n').encode())
    print('merged %d lang keys and %d tags' % (len(lang), len(tags)))


def main():
    CACHE.mkdir(exist_ok=True)
    names = sorted(m.name for m in pkgutil.iter_modules(content.__path__))
    wanted = sys.argv[1:] or names
    failed = []
    for name in wanted:
        try:
            run(name)
        except Exception:
            failed.append(name)
            traceback.print_exc()
    with open(CACHE / 'merge.lock', 'w') as lock:
        fcntl.flock(lock, fcntl.LOCK_EX)
        merge(names)
    if failed:
        print('FAILED: ' + ', '.join(failed))
        sys.exit(1)


if __name__ == '__main__':
    main()
