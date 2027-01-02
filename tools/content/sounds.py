"""Sound files, sounds.json and subtitles. The sounds themselves are made in tools/audio."""
import hashlib
import json

from audio import ogg
from audio.sounds import SOUNDS
from gen.generator import NS, ROOT, rl

FOLDER = 'assets/%s/sounds/' % NS
CACHE = ROOT / 'tools/.cache/audio.json'
FAR = {'alarm_siren': 64}
VARIANTS = {'geiger_click': (0.96, 1.0, 1.05)}


def source():
    """Changes when any code of the synthesis changes."""
    files = [ROOT / 'tools/audio' / name for name in ('dsp.py', 'sounds.py', 'ogg.py')]
    return hashlib.sha256(b''.join(f.read_bytes() for f in files)).hexdigest()


def payload(sound, known):
    file = ROOT / 'common/src/generated/resources' / (FOLDER + sound.id + '.ogg')
    old = file.read_bytes() if file.exists() else b''
    if old and known.get(sound.id) == ogg.stored(old):
        return old
    x = sound.render()
    return old if old and ogg.stored(old) == ogg.digest(ogg.samples(x)) else ogg.encode(x)


def build(g):
    code = source()
    cache = json.loads(CACHE.read_text()) if CACHE.exists() else {}
    known = cache.get('sounds', {}) if cache.get('source') == code else {}
    events = {}
    for sound in SOUNDS.values():
        data = payload(sound, known)
        known[sound.id] = ogg.stored(data)
        g.binary(FOLDER + sound.id + '.ogg', data)
        files = [{'name': rl(sound.id), 'pitch': pitch} for pitch in VARIANTS[sound.id]] if sound.id in VARIANTS else [rl(sound.id)]
        if sound.id in FAR:
            files = [{'name': rl(sound.id), 'attenuation_distance': FAR[sound.id]}]
        events[sound.id] = {'subtitle': 'subtitles.%s.%s' % (NS, sound.id), 'sounds': files}
        g.lang('subtitles.%s.%s' % (NS, sound.id), sound.subtitle)
    g.json('assets/%s/sounds.json' % NS, events)
    CACHE.write_text(json.dumps({'source': code, 'sounds': known}))
