"""Storage blocks. The pattern tells the group of the metal, the color tells the metal. Rules: .claude/skills/minecraft-textures."""
import math

import numpy as np

from .blocks import spread, torus, voronoi
from .core import Canvas, from_oklch, mix_lab, oklch
from .palette import CRYSTALS as CRYSTAL_COLORS
from .palette import GLOW, METALS, metal_ramp

SIZE = 16


def block_ramp(id):
    """Eight tones from the frame in the shadow to the glint, 5 is the plain metal."""
    body, shadow = (METALS.get(id) or CRYSTAL_COLORS[id])[:2]
    light = oklch(body)[0]
    lift = min(0.75, 0.12 / max(0.001, 1 - light))
    return [mix_lab(shadow, body, t) for t in (0.14, 0.28, 0.44, 0.60, 0.74, 0.86)] + [body, mix_lab(body, '#ffffff', lift)]


def grid(fn):
    return np.array([[fn(x, y) for x in range(SIZE)] for y in range(SIZE)])


def framed(inner):
    """Dark outer line, a bright bevel inside it, then the field."""
    def tone(x, y):
        ring, lit, dark = min(x, y, 15 - x, 15 - y), min(x, y), max(x, y)
        if ring > 1:
            return inner(x, y)
        if x + y == 15:
            return 2 if ring == 0 else 4
        if x + y < 15:
            return 3 if ring == 0 else 7
        return 1 if ring == 0 else 2
    return grid(tone)


def shine(x, y):
    d = x + y
    return 7 if d == 10 else 6 if d in (8, 9, 11, 17) else 4 if d > 21 else 5


def polished():
    """Hard metals: frame and a band of light."""
    return framed(shine)


def bars():
    """Rare earths: three cast bars on top of each other."""
    def tone(x, y):
        row = y % 5
        if y == 15:
            return 1
        base = (7, 5, 5, 4, 2)[row]
        if x in (0, 15):
            return (6, 6, 5, 5, 2)[row] if x == 0 else (5, 4, 3, 3, 1)[row]
        if row == 1 and x < 7 or row == 2 and x < 4:
            return 6
        if row == 2 and x > 10 or row == 1 and x > 13:
            return 4
        return base
    return grid(tone)


def soft():
    """Soft metals: no frame, broad bands of light run across."""
    steps = (0, 0, 1, 1, 0, 0, -1, -1, 0, 0, 1, 1, 0, 0, -1, -1)
    def tone(x, y):
        if (x, y) in ((15, 0), (0, 15)):
            return 4
        if x == 0 or y == 0:
            return 7 if x + y < 11 else 6
        if x == 15 or y == 15:
            return 2 if x + y > 18 else 3
        d = x + y + steps[y]
        return 7 if 7 <= d <= 9 else 6 if d < 7 or d in (10, 11, 17, 18) else 5 if d < 23 else 4
    return grid(tone)


def riveted():
    """High melting metals: plate with a bolt in every corner."""
    ix = framed(lambda x, y: 6 if y in (2, 3) else 4 if y in (12, 13) else 5)
    for x in (3, 11):
        for y in (3, 11):
            ix[y:y + 2, x:x + 2] = ((7, 5), (4, 1))
            ix[y + 2, x:x + 2] = 3
    return ix


def minted():
    """Precious metals: a sunken field with a band of light."""
    def tone(x, y):
        ring = min(x, y, 15 - x, 15 - y)
        if ring == 2:
            return 5
        if ring == 3:
            return 4 if x + y == 15 else 2 if x + y < 15 else 7
        return shine(x + 1, y)
    return framed(tone)


def forged():
    """Heavy dull metals: broad dents of a hammer."""
    dents = ((3, 3, 2.6), (9, 2.5, 2.4), (6, 7.5, 2.8), (12, 7, 2.5), (2.5, 11.5, 2.4), (9, 12, 2.7), (13, 12.5, 1.8))
    def tone(x, y):
        for a, b, r in dents:
            d = math.hypot(x - a, y - b)
            if d <= r:
                return 4 if (x - a) + (y - b) < -r * 0.45 else 6 if (x - a) + (y - b) > r * 0.75 else 5
        return 5
    return framed(tone)


GROUPS = {
    'soft': ('lithium', 'sodium', 'potassium', 'rubidium', 'cesium', 'magnesium', 'calcium', 'strontium', 'barium', 'gallium', 'indium', 'tin', 'bismuth', 'antimony'),
    'riveted': ('beryllium', 'zirconium', 'niobium', 'molybdenum', 'hafnium', 'tantalum', 'tungsten', 'rhenium', 'vanadium'),
    'minted': ('ruthenium', 'rhodium', 'palladium', 'silver', 'osmium', 'iridium', 'platinum'),
    'forged': ('manganese', 'cadmium', 'thallium', 'lead'),
    'bars': ('scandium', 'yttrium', 'lanthanum', 'cerium', 'praseodymium', 'neodymium', 'samarium', 'europium', 'gadolinium', 'terbium', 'dysprosium', 'holmium', 'erbium',
             'thulium', 'ytterbium', 'lutetium'),
}
PATTERNS = {'soft': soft, 'riveted': riveted, 'minted': minted, 'forged': forged, 'bars': bars, 'polished': polished}
GROUP_OF = {id: group for group, members in GROUPS.items() for id in members}


def colored(ix, ramp):
    c = Canvas(SIZE, SIZE)
    for y in range(SIZE):
        for x in range(SIZE):
            c.set(x, y, ramp[ix[y, x]])
    return c


def metal_block(id):
    if METALS[id][2] == 'glow':
        return glowing(id)
    return colored(PATTERNS[GROUP_OF.get(id, 'polished')](), block_ramp(id))


def glowing(id):
    """Radioactive metals: the glow breaks through the middle of a dark frame."""
    ramp, glow = block_ramp(id), GLOW[id]
    ix = framed(lambda x, y: 4)
    c = colored(ix, ramp)
    for y in range(2, 14):
        for x in range(2, 14):
            r = max(abs(x - 7.5), abs(y - 7.5)) * 0.55 + math.hypot(x - 7.5, y - 7.5) * 0.5
            c.set(x, y, mix_lab(glow, '#ffffff', 0.35) if r < 1.7 else glow if r < 2.8 else mix_lab(glow, ramp[5], 0.5) if r < 3.9 else ramp[5] if r < 5.2 else ramp[3])
    return c


def chunks(id, seed, count, sx=1.0, sy=1.0):
    """Broken crystals side by side. Every piece is flat, with a lit edge and a dark edge."""
    cell, _, _ = voronoi(spread(seed, count), sx=sx, sy=sy)
    touching = {n: set() for n in range(count)}
    for axis in (0, 1):
        for a, b in zip(cell.flat, np.roll(cell, -1, axis).flat):
            if a != b:
                touching[a].add(b)
                touching[b].add(a)
    level = {}
    for n in sorted(touching, key=lambda k: -len(touching[k])):
        used = [level[m] for m in touching[n] if m in level]
        level[n] = min((4, 5, 3), key=lambda v: (used.count(v), (v * 7 + n + seed) % 3))
    def tone(x, y):
        me = cell[y, x]
        lit = cell[y - 1, x] != me or cell[y, x - 1] != me
        dark = cell[(y + 1) % SIZE, x] != me or cell[y, (x + 1) % SIZE] != me
        inner = cell[y - 2, x] != me or cell[y, x - 2] != me
        return max(0, min(7, level[me] + (0 if lit and dark else 2 if lit else -2 if dark else 1 if inner else 0)))
    return colored(grid(tone), block_ramp(id))


def layers(id, breaks):
    """Thin sheets on top of each other, each one is broken at another place."""
    def tone(x, y):
        row, v = y // 3, y % 3
        if y == 15:
            return 1
        if (x - breaks[row]) % SIZE == 0:
            return 1
        after = (x - breaks[row]) % SIZE
        return (7 if after < 4 else 6 if after < 9 else 5, 5 if after < 6 else 4, 2)[v]
    return colored(grid(tone), block_ramp(id))


def gem(id):
    """Cut crystal: steps that go down to a flat field."""
    def tone(x, y):
        ring = min(x, y, 15 - x, 15 - y)
        if ring >= 5:
            return 7 if x + y in (12, 13) else 6 if x + y == 14 else 5
        if x + y == 15:
            return 4
        return ((3, 7, 5, 6, 3) if x + y < 15 else (1, 3, 2, 4, 6))[ring]
    return colored(grid(tone), block_ramp(id))


def grains(id):
    """Pressed powder that is darker in the middle."""
    rough = np.random.default_rng(7).random((SIZE, SIZE))
    def tone(x, y):
        ring = min(x, y, 15 - x, 15 - y)
        if ring == 0:
            return 6 if x + y < 15 else 2
        r = math.hypot(x - 7.5, y - 7.5)
        base = 5 if r > 6.6 else 4 if r > 4 else 3
        return base + (1 if rough[y, x] > 0.86 else -1 if rough[y, x] < 0.12 else 0)
    return colored(grid(tone), block_ramp(id))


CRYSTALS = {
    'boron': lambda: chunks('boron', 8, 6),
    'graphite': lambda: layers('graphite', (4, 11, 1, 8, 14)),
    'silicon': lambda: gem('silicon'),
    'phosphorus': lambda: grains('phosphorus'),
    'sulfur': lambda: chunks('sulfur', 5, 7),
    'germanium': lambda: gem('germanium'),
    'arsenic': lambda: chunks('arsenic', 21, 6, sx=0.9, sy=1.1),
    'selenium': lambda: chunks('selenium', 20, 7, sx=1.5, sy=0.6),
    'tellurium': lambda: chunks('tellurium', 14, 8, sx=1.6, sy=0.6),
    'iodine': lambda: chunks('iodine', 22, 8, sx=0.7, sy=1.3),
}


def steel():
    """Two riveted plates."""
    def tone(x, y):
        v = y % 8
        if v == 0 or x == 0:
            return 4 if v == 7 or x == 15 else 7
        if v == 7 or x == 15:
            return 1
        if x in (2, 13) and v in (2, 3, 5):
            return 7 if v in (2, 5) else 2
        return 6 if x + v in (9, 10) else 4 if v == 6 else 5
    return colored(grid(tone), block_ramp('steel'))


def stainless():
    """Four brushed panels."""
    def tone(x, y):
        u, v = x % 8, y % 8
        if u == 0 or v == 0:
            return 4 if u == 7 or v == 7 else 7
        if u == 7 or v == 7:
            return 2
        return 6 if u + v in (5, 6) else 4 if u + v > 11 else 5
    return colored(grid(tone), block_ramp('stainless_steel'))


def superalloy():
    """Heat plate with a raised cross."""
    def tone(x, y):
        a, b = x - y, x + y - 15
        if abs(a) <= 1 or abs(b) <= 1:
            return 7 if a == 1 or b == -1 else 6
        return 2 if a in (-2, -3) or b in (2, 3) else 4
    return colored(framed(tone), block_ramp('superalloy'))


def carbide():
    """Dark plate with golden bolts."""
    c, gold = colored(framed(lambda x, y: 3 if (x + y) % 4 == 0 or (x - y) % 4 == 0 else 5), block_ramp('tungsten_carbide')), metal_ramp('#f3c552', '#7c4a1c')
    for x in (2, 11):
        for y in (2, 11):
            for dy, row in enumerate(((2, 2, 1), (2, 8, 1), (1, 5, 0))):
                for dx, i in enumerate(row):
                    c.set(x + dx, y + dy, gold[i])
    return c


ALLOYS = {'steel': steel, 'stainless_steel': stainless, 'superalloy': superalloy, 'tungsten_carbide': carbide}
