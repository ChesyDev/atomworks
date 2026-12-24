"""Storage blocks. The pattern tells the group of the metal, the color tells the metal. Rules: .claude/skills/minecraft-textures."""
import math

import numpy as np

from .brush import CHUNKS, SIZE, field
from .core import Canvas, mix_lab
from .palette import CRYSTALS as CRYSTAL_COLORS
from .palette import GLOW, METALS, solid_ramp
from .pixels import BLOCKS


def tile_ramp(id):
    """Ten close tones. 0 to 2 are the frame, 5 is the average of the block, 9 a glint."""
    body, shadow = (METALS.get(id) or CRYSTAL_COLORS[id])[:2]
    ramp = solid_ramp(body, shadow)
    places = (2.9, 3.4, 3.9, 4.45, 4.9, 5.35, 5.75, 6.1, 6.7, 7.4)
    result = []
    for place in places:
        low = min(7, int(place))
        result.append(mix_lab(ramp[low], ramp[low + 1], place - low))
    return result


GROUPS = {
    'soft': ('lithium', 'sodium', 'potassium', 'rubidium', 'cesium', 'magnesium', 'calcium', 'strontium', 'barium', 'gallium', 'indium', 'tin', 'bismuth', 'antimony'),
    'riveted': ('beryllium', 'zirconium', 'niobium', 'molybdenum', 'hafnium', 'tantalum', 'tungsten', 'rhenium', 'vanadium'),
    'minted': ('ruthenium', 'rhodium', 'palladium', 'silver', 'osmium', 'iridium', 'platinum'),
    'forged': ('manganese', 'cadmium', 'thallium', 'lead'),
    'bars': ('scandium', 'yttrium', 'lanthanum', 'cerium', 'praseodymium', 'neodymium', 'samarium', 'europium', 'gadolinium', 'terbium', 'dysprosium', 'holmium', 'erbium',
             'thulium', 'ytterbium', 'lutetium'),
}
GROUP_OF = {id: group for group, members in GROUPS.items() for id in members}


def tile(name, id):
    """A drawing of pixels.py in the colors of a metal. Letters are the light of a radioactive one."""
    c, ramp = Canvas(SIZE, SIZE), tile_ramp(id)
    if id in GLOW:
        glow = GLOW[id]
        light = [mix_lab(ramp[4], glow, 0.4), mix_lab(ramp[6], glow, 0.8), mix_lab(glow, '#ffffff', 0.15), mix_lab(glow, '#ffffff', 0.6)]
        ramp = [mix_lab(color, METALS[id][1], 0.3) for color in ramp]
    for y, row in enumerate(BLOCKS[name]):
        for x, ch in enumerate(row):
            c.set(x, y, ramp[int(ch)] if ch.isdigit() else light[ord(ch) - ord('A')])
    return c


def metal_block(id):
    return tile('glow' if METALS[id][2] == 'glow' else GROUP_OF.get(id, 'polished'), id)


def crystal(id, seed, cells, stretch=(1, 1), lean=0.0):
    """Broken crystals side by side, every one is lit from the upper left and has a grain. Stretch makes columns or sheets. The picture repeats after 16 pixels."""
    rnd, points = np.random.default_rng(seed), []
    offsets = [(a * SIZE, b * SIZE) for a in (-1, 0, 1) for b in (-1, 0, 1)]

    def distance(x, y, px, py):
        dx, dy = x - px, y - py
        return np.hypot((dx + lean * dy) / stretch[0], dy / stretch[1])
    while len(points) < cells:
        tries = rnd.uniform(0, SIZE, (24, 2))
        space = [min([float(distance(x, y, px + a, py + b)) for px, py in points for a, b in offsets] or [0]) for x, y in tries]
        points.append(tuple(tries[int(np.argmax(space))]))
    y, x = np.mgrid[0:SIZE, 0:SIZE] + 0.5
    spots = [(n, px + a, py + b) for n, (px, py) in enumerate(points) for a, b in offsets]
    far = np.stack([distance(x, y, px, py) for _, px, py in spots])
    best = far.argmin(0)
    gap = np.partition(far, 1, axis=0)[1] - far.min(0)
    grain, half = field(seed, CHUNKS, 0.3), SIZE / math.sqrt(cells) / 2
    base, value = rnd.uniform(-0.5, 0.5, cells), np.zeros((SIZE, SIZE))
    for i in range(SIZE):
        for j in range(SIZE):
            n, px, py = spots[best[i, j]]
            slope = ((j + 0.5 - px) / stretch[0] + 1.3 * (i + 0.5 - py) / stretch[1]) / half
            value[i, j] = 4.9 + base[n] - 1.9 * slope + 0.55 * grain[i, j] - (1.4 if gap[i, j] < 0.55 and slope > 0 else 0)
    ramp = tile_ramp(id)
    c = Canvas(SIZE, SIZE)
    for i in range(SIZE):
        for j in range(SIZE):
            c.set(j, i, ramp[int(np.clip(round(value[i, j]), 0, 9))])
    return c


CRYSTALS = {
    'boron': lambda: crystal('boron', 4, 9),
    'graphite': lambda: crystal('graphite', 3, 9, (2.2, 0.8)),
    'silicon': lambda: crystal('silicon', 14, 8),
    'phosphorus': lambda: crystal('phosphorus', 9, 13),
    'sulfur': lambda: crystal('sulfur', 9, 9, (0.9, 1.2)),
    'germanium': lambda: crystal('germanium', 21, 8, (1, 1), 0.5),
    'arsenic': lambda: crystal('arsenic', 5, 11),
    'selenium': lambda: crystal('selenium', 7, 8, (0.7, 2.2)),
    'tellurium': lambda: crystal('tellurium', 3, 8, (0.8, 2.4), 0.3),
    'iodine': lambda: crystal('iodine', 4, 9, (1.7, 0.8), -0.4),
}


def carbide():
    """Dark hammered plate with small golden bolts."""
    c = tile('tungsten_carbide', 'tungsten_carbide')
    for x in (3, 11):
        for y in (3, 11):
            for dx, dy, color in ((0, 0, '#e0b562'), (1, 0, '#b98a40'), (0, 1, '#a67a38'), (1, 1, '#6f4c20'), (0, 2, '#20282a'), (1, 2, '#20282a')):
                c.set(x + dx, y + dy, color)
    return c


ALLOYS = {id: (lambda id=id: tile(id, id)) for id in ('steel', 'stainless_steel', 'superalloy')} | {'tungsten_carbide': carbide}
