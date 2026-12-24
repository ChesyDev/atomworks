#!/usr/bin/env python3
"""Runs game tests on a headless server from the staging copy, see stage.py.

gametest.py <name prefixes, comma separated> [neoforge|fabric] [your package, for example content/gas]

Broken packages of other people do not stop you. Only one server runs at a time, and it answers everyone who waits for it.
"""
import fcntl
import json
import os
import re
import subprocess
import sys
import tempfile
import time
from pathlib import Path

os.environ.setdefault('ATOMWORKS_STAGE', '/tmp/atomworks-stage')
sys.path.insert(0, str(Path(__file__).parent))
import stage

LIMIT = int(os.environ.get('LIMIT', 280))
NOISE = re.compile(r'mixin|Picked up|OpenGL|conditions were not met|compat/|Parsing error|load tag|server.properties|NoSuchFile')
SIGNS = re.compile(r'error:|Exception|Caused by|ERROR|FATAL|at com\.chesy')


def prepare(folder, properties=None):
    folder.mkdir(parents=True, exist_ok=True)
    (folder / 'eula.txt').write_text('eula=true\n')
    if properties and not (folder / 'server.properties').exists():
        (folder / 'server.properties').write_text(properties)


def run_neoforge(tests, log):
    prepare(stage.STAGE / 'neoforge/runs/gametest')
    with open(log, 'w') as out:
        subprocess.run(['timeout', str(LIMIT), './gradlew', '--console=plain', '-Datomworks.tests=' + tests, ':neoforge:runGameTestServer'],
                       cwd=stage.STAGE, stdout=out, stderr=subprocess.STDOUT)
    text = Path(log).read_text(errors='replace')
    failed = dict(re.findall(r'LogTestReporter\]: atomworks\.(\S+) (failed.*)', text))
    return 'GAME TESTS COMPLETE' in text, failed, text


def run_fabric(tests, log):
    """Create and Porting Lib bring own tests that need files we do not have, so ours are picked by name through MCTest."""
    prepare(stage.STAGE / 'fabric/runs/server', 'online-mode=false\nlevel-type=minecraft\\:flat\nmax-tick-time=-1\nspawn-protection=0\n')
    with open(log, 'w') as out:
        server = subprocess.Popen(['timeout', str(LIMIT), './gradlew', '--console=plain', '-Datomworks.tests=' + tests, ':fabric:runServer', '-Pmctest'],
                                  cwd=stage.STAGE, stdout=out, stderr=subprocess.STDOUT)
        client = subprocess.run(['node', 'tools/dev/gametest_client.mjs', str(server.pid)], cwd=stage.STAGE, capture_output=True, text=True)
        server.wait()
    failed = dict(re.findall(r'^FAIL atomworks\.(\S+?):? (.*)$', client.stdout.replace('\nFAIL', ' \nFAIL'), re.M))
    done = '"success"' in client.stdout
    return done, failed, Path(log).read_text(errors='replace') + ('' if done else client.stdout + client.stderr)


def owns(request, name):
    return any(name.startswith(prefix) for prefix in request['tests'].split(','))


def batch(own, folder, loader):
    """Runs all waiting requests at once and writes one answer for each."""
    requests = {}
    for path in folder.glob('*.json'):
        request = json.loads(path.read_text())
        if Path('/proc/%d' % request['pid']).exists() and not path.with_suffix('.out').exists():
            requests[path] = request

    def answer(path, code, *lines):
        path.with_suffix('.out').write_text(json.dumps([code, '\n'.join(lines)]))
        requests.pop(path, None)

    ok, problems, message = stage.build(loader)
    if not ok:
        return answer(own, 1, message)
    for path, request in list(requests.items()):
        if request['unit'] in problems:
            answer(path, 1, 'Errors in ' + request['unit'], *problems[request['unit']][:60])
    if not requests:
        return
    handle, log = tempfile.mkstemp('.log', 'atomworks-gametest.', '/tmp')
    os.close(handle)
    tests = ','.join(sorted({prefix for request in requests.values() for prefix in request['tests'].split(',')}))
    done, failed, text = (run_fabric if loader == 'fabric' else run_neoforge)(tests, log)
    listed = re.search(r'Atomworks game tests: (.*)', text)
    names = listed.group(1).split(', ') if listed else []
    signs = [line[:260] for line in text.splitlines() if SIGNS.search(line) and not NOISE.search(line)]
    if not done:
        # The server crashed. Only the owner of the crash gets it, the others run again.
        blamed = [p for p, r in requests.items() if r['unit'] and any(r['unit'].replace('/', '.') + '.' in line for line in signs)]
        for path in {own, *blamed} & set(requests):
            answer(path, 1, message, 'The server did not finish, full log: ' + log, *signs[-40:])
        return
    for path, request in list(requests.items()):
        mine = [name for name in names if owns(request, name)]
        bad = ['%s %s' % item for item in failed.items() if owns(request, item[0])]
        lines = [message, 'full log: ' + log, '%d of %d tests passed on %s' % (len(mine) - len(bad), len(mine), loader), *bad]
        if bad:
            package = (request['unit'] or '').replace('/', '.')
            lines += [line for line in signs if 'LogTestReporter' not in line and (not package or package in line or 'at com.chesy' not in line)][-25:]
        answer(path, 1 if bad or not mine else 0, *lines)


def main():
    tests, loader, unit = (sys.argv[1:] + ['', '', ''])[:3]
    loader = loader or 'neoforge'
    folder = Path(str(stage.STAGE) + '-queue') / loader
    folder.mkdir(parents=True, exist_ok=True)
    own = folder / ('%d-%d.json' % (time.time_ns(), os.getpid()))
    own.write_text(json.dumps({'tests': tests, 'unit': unit, 'pid': os.getpid()}))
    try:
        with open(str(stage.STAGE).replace('-stage', '-gametest') + '.lock', 'w') as lock:
            fcntl.flock(lock, fcntl.LOCK_EX)
            if not own.with_suffix('.out').exists():
                batch(own, folder, loader)
        code, text = json.loads(own.with_suffix('.out').read_text())
        print(text)
        return code
    finally:
        own.unlink(missing_ok=True)
        own.with_suffix('.out').unlink(missing_ok=True)


if __name__ == '__main__':
    sys.exit(main())
