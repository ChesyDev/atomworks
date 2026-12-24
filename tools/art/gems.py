"""Raw minerals and crystals. Raw minerals are lumps with painted light, crystals are built from flat facets."""
import math

import numpy as np

from . import palette
from .brush import CHUNKS, DIAGONAL, GRAINS, SIZE, field, spread_tones
from .sprites import EMPTY, Sprite, inside

# Every digit is one lump. The empty line between two lumps becomes the dark gap.
LUMPS = {
    'right': ('....1111......../..11111111....../.1111111111...../.11111111111..../.111111111111.../.11111111111..../..1111111.2222../..111111.222222./...1111.2222222./'
              '....11..2222222./.........22222..'),
    'left': ('........1111..../.....11111111.../....1111111111../...11111111111../...111111111111./....11111111111./..222.111111111./.222222.111111../.2222222.1111.../'
             '.222222..111..../..2222..........'),
    'three': ('...1111........./..1111111.222.../.11111111.2222../.1111111.222222./.11111111.22222./..111111..2222../...111.333..2.../....1.333333..../.....33333333.../'
              '.....33333333.../......333333....'),
    'front': ('.....11111....../...111111111..../..11111111111.../.111111111111.../.1111111111111../.1111111111111../..11111.222211../...111.222222.../...11.22222222../'
              '......22222222../.......222222...'),
}
NEXT = ((1, 0), (-1, 0), (0, 1), (0, -1))


def lumps(shape, seed, waves=CHUNKS, rough=0.55):
    """The light falls from the upper left on every lump, the brush breaks it up."""
    part = np.zeros((SIZE, SIZE), int)
    for y, row in enumerate(LUMPS[shape].split('/')):
        for x, ch in enumerate(row):
            part[y + 2, x] = 0 if ch == '.' else int(ch)
    noise, light = field(seed, waves, 0.3), np.zeros((SIZE, SIZE))
    for n in range(1, part.max() + 1):
        ys, xs = np.nonzero(part == n)
        a, b = (xs - xs.mean()) / (np.ptp(xs) / 2 + 0.5), (ys - ys.mean()) / (np.ptp(ys) / 2 + 0.5)
        light[ys, xs] = -(a * 0.75 + b * 1.15) - 0.5 * np.maximum(0, a * a + b * b - 0.35)
    solid = part > 0
    s = Sprite()
    s.ix[solid] = spread_tones((light + rough * noise)[solid], {3: 20, 4: 23, 5: 23, 6: 18, 7: 11, 8: 5})
    s.outline()
    for y in range(1, SIZE - 1):
        for x in range(1, SIZE - 1):
            if not solid[y, x] and len({part[y + dy, x + dx] for dx, dy in NEXT} - {0}) > 1:
                s.ix[y, x] = 0
    return s


def grains(s, seed, count):
    """Grains of the second mineral, single or as a pair."""
    rnd, used = np.random.default_rng(seed), []
    places = [(int(x), int(y)) for y, x in np.argwhere((s.ix >= 4) & (s.ix <= 7))]
    rnd.shuffle(places)
    for x, y in places:
        if len(used) == count:
            return s
        if all(abs(x - a) + abs(y - b) > 2 for a, b in used):
            used.append((x, y))
            s.mat[y, x] = 1
            if rnd.random() < 0.6 and s.ix[y, min(SIZE - 1, x + 1)] >= 3:
                s.mat[y, x + 1] = 1
    return s


def paint(s, id):
    body, shadow, *second = palette.MINERALS.get(id) or palette.CRYSTALS[id]
    return s.canvas(palette.gem_ramp(body, shadow), *(palette.gem_ramp(c, body if id in RAW else shadow) for c in second if c))


def raw(id, shape, seed, count, **options):
    return lambda: paint(grains(lumps(shape, seed, **options), seed + 5, count), id)


def trim(s):
    """Takes away single pixels that stick out to the side."""
    for _ in range(2):
        solid = np.pad(s.ix != EMPTY, 1)
        s.ix[solid[1:-1, 1:-1] & ~solid[:-2, 1:-1] & ~solid[2:, 1:-1]] = EMPTY
    return s


def facets(id, seed, rough, *pieces):
    """Pieces from back to front, each one is a list of (corners, tone, material) and closes its own outline."""
    def draw():
        noise, whole = field(seed, DIAGONAL, 0.3), Sprite()
        for piece in pieces:
            part = Sprite()
            for corners, tone, *material in piece:
                for y in range(SIZE):
                    for x in range(SIZE):
                        if inside(corners, x + 0.5, y + 0.5):
                            part.set(x, y, int(max(3, min(8, round(tone + rough * noise[y, x])))), material[0] if material else 0)
            whole.over(trim(part).outline())
        return paint(whole, id)
    return draw


def spike(cx, top, bottom, width, lean=0.0, tip=2.6, foot=1.6, sides=(7.2, 6, 4.2), point=(8, 7, 5), peak=-0.05):
    """Six sided crystal with a point and a broken foot. Lean moves the top to the side."""
    low, neck = bottom - foot / 2, top + tip
    def corner(part, y):
        return cx + part * width / 2 + lean * (low - y) / (low - top), y
    edges = (-1, -0.35, 0.45, 1)
    result = [([corner(a, neck), corner(b, neck), corner(b, low), corner(a, low)], tone) for a, b, tone in zip(edges, edges[1:], sides)]
    result += [([corner(peak, top), corner(b, neck + 0.4), corner(a, neck + 0.4)], tone) for a, b, tone in zip(edges, edges[1:], point)]
    left, middle, right = (cx - width / 2, low - 0.3), (cx - width * 0.1, low - 0.3), (cx + width / 2, low - 0.3)
    return result + [([left, middle, (middle[0], bottom)], sides[0] - 1), ([middle, right, (cx + width * 0.15, bottom), (middle[0], bottom)], sides[2] - 0.3)]


def cube(x, y, size, height):
    """Seen from a corner, x and y are the upper corner in front."""
    left, right, back = (x - size, y - size / 2), (x + size, y - size / 2), (x, y - size)
    down = lambda p: (p[0], p[1] + height)
    return [([(x, y), right, back, left], 7), ([(x, y), left, down(left), down((x, y))], 5.6), ([(x, y), right, down(right), down((x, y))], 4)]


def octahedron(cx, cy, width, height, tones=(7.6, 6.4, 5.2, 3.8), material=0):
    front, left, right, top, bottom = (cx - width * 0.12, cy + height * 0.12), (cx - width, cy), (cx + width, cy), (cx, cy - height), (cx, cy + height)
    sides = ([top, front, left], [top, right, front], [left, front, bottom], [front, right, bottom])
    return [(corners, tone, material) for corners, tone in zip(sides, tones)]


def stack(cx, cy, width, depth, sheets, tones):
    """Thin sheets on top of each other, the edge shows the layers. Tones: face, light sheet, dark sheet."""
    face = ((-1, 0), (-0.45, -1), (0.6, -0.85), (1, 0.1), (0.45, 1), (-0.6, 0.85))
    result = []
    for n in range(sheets, -1, -1):
        shift = (0.12 if n % 2 else -0.12) if n else 0
        result.append(([(cx + a * width + shift, cy + b * depth + n) for a, b in face], tones[0] if n == 0 else tones[1] if n % 2 else tones[2]))
    return result


def blade(foot, tip, width, tones=(7.4, 4.6)):
    """Flat needle, light on one side and dark on the other."""
    dx, dy = tip[0] - foot[0], tip[1] - foot[1]
    nx, ny = -dy / math.hypot(dx, dy) * width / 2, dx / math.hypot(dx, dy) * width / 2
    neck = foot[0] + dx * 0.8, foot[1] + dy * 0.8
    return [([(foot[0] + k * nx, foot[1] + k * ny), (neck[0] + k * nx, neck[1] + k * ny), tip, foot], tone) for k, tone in ((1, tones[1]), (-1, tones[0]))]


CRYSTALS = {
    'boron': facets('boron', 11, 0.45, [
        ([(2.6, 7), (6.6, 2.6), (9, 6.2)], 7), ([(6.6, 2.6), (11.6, 3.4), (9, 6.2)], 6), ([(11.6, 3.4), (13.6, 8.4), (9, 6.2)], 4.8),
        ([(2.6, 7), (9, 6.2), (7, 10.8), (3.4, 11.4)], 5.4), ([(9, 6.2), (13.6, 8.4), (11.2, 12.6), (7, 10.8)], 4.2), ([(3.4, 11.4), (7, 10.8), (11.2, 12.6), (6.4, 13.8)], 3.4)]),
    'graphite': facets('graphite', 7, 0.5, stack(8, 6.2, 5.4, 2.9, 6, (6.6, 5, 3.4))),
    'silicon': facets('silicon', 8, 0.6, [
        ([(3, 6), (8, 2), (12.6, 4), (8.6, 7.4)], 7.4), ([(3, 6), (8.6, 7.4), (8, 13.8), (3.2, 11.4)], 5.8), ([(8.6, 7.4), (12.6, 4), (13.8, 9.6), (8, 13.8)], 4)]),
    'phosphorus': raw('phosphorus', 'left', 6, 0, waves=GRAINS, rough=0.6),
    'sulfur': facets('sulfur', 3, 0.45, spike(11.4, 6.2, 13, 4, 0.9, 3.4), spike(4.2, 7.4, 12.8, 3.6, -0.9, 3), spike(7.8, 2, 14.2, 5.4, 0.1, 5)),
    'germanium': facets('germanium', 9, 0.6, [
        ([(2.4, 8), (6, 3), (11, 2.4), (9, 7)], 7.2), ([(11, 2.4), (14, 6.4), (9, 7)], 6), ([(2.4, 8), (9, 7), (7.6, 13), (3.6, 12.6)], 5.4),
        ([(9, 7), (14, 6.4), (12.6, 11.6), (7.6, 13)], 3.8)]),
    'arsenic': raw('arsenic', 'three', 8, 0),
    'selenium': facets('selenium', 4, 0.35, spike(11.2, 4.8, 13, 3, 1, 1.6), spike(4.6, 6.2, 12.8, 3, -1, 1.6), spike(7.9, 1.8, 14.2, 3.8, 0.2, 2)),
    'tellurium': facets('tellurium', 6, 0.4, spike(11.4, 4.4, 12.8, 3.4, 1.4, 2), spike(4.2, 8, 13.4, 3, -0.4, 1.6), spike(7.4, 2, 14.2, 4, 1.4, 2.2)),
    'iodine': facets('iodine', 9, 0.5, stack(10.4, 9.6, 3, 1.9, 2, (6.6, 4.4, 3.6)), stack(4.8, 10.6, 2.8, 1.8, 2, (6.8, 4.6, 3.6)), stack(7.6, 5, 4, 2.4, 2, (7.2, 4.8, 3.6))),
    'astatine': facets('astatine', 5, 0.6, octahedron(8, 8, 4.9, 5.9, (7.4, 6.2, 5, 3.6))),
}
RAW = ('bauxite', 'cassiterite', 'galena', 'ilmenite', 'chromite', 'pentlandite', 'wolframite', 'molybdenite', 'monazite', 'pitchblende', 'coltan', 'iridosmine')
MINERALS = {
    'bauxite': raw('bauxite', 'three', 9, 6),
    'cassiterite': raw('cassiterite', 'left', 5, 4),
    'galena': raw('galena', 'right', 5, 3),
    'ilmenite': raw('ilmenite', 'left', 3, 4),
    'chromite': raw('chromite', 'three', 2, 4),
    'pentlandite': raw('pentlandite', 'left', 4, 5),
    'wolframite': raw('wolframite', 'front', 6, 3),
    'molybdenite': raw('molybdenite', 'right', 4, 3),
    'monazite': raw('monazite', 'right', 9, 5),
    'pitchblende': raw('pitchblende', 'front', 8, 6),
    'coltan': raw('coltan', 'front', 2, 5),
    'iridosmine': raw('iridosmine', 'three', 6, 5),
    'zircon': facets('zircon', 5, 0.4, [
        ([(10, 1.6), (7, 5), (9.2, 5.6)], 7.8), ([(10, 1.6), (9.2, 5.6), (13, 5)], 6), ([(7, 5), (9.2, 5.6), (9.2, 10.6), (7, 10)], 6.6),
        ([(9.2, 5.6), (13, 5), (13, 10), (9.2, 10.6)], 4.6), ([(7, 10), (9.2, 10.6), (10, 14)], 5), ([(9.2, 10.6), (13, 10), (10, 14)], 3.4)], [
        ([(4.6, 6.8), (2.6, 9), (4.2, 9.4)], 7.6), ([(4.6, 6.8), (4.2, 9.4), (6.6, 9)], 6), ([(2.6, 9), (4.2, 9.4), (4.2, 12), (2.6, 11.6)], 6.4),
        ([(4.2, 9.4), (6.6, 9), (6.6, 11.6), (4.2, 12)], 4.4), ([(2.6, 11.6), (4.2, 12), (4.6, 14)], 5), ([(4.2, 12), (6.6, 11.6), (4.6, 14)], 3.6)]),
    'lepidolite': facets('lepidolite', 3, 0.4, stack(8, 6, 5.2, 2.7, 6, (7.1, 5.8, 4))),
    'barite': facets('barite', 4, 0.4, spike(10.6, 2.2, 13.6, 4.8, 2, 2.2, peak=0.5), spike(5.4, 4.6, 14, 4.6, -2, 2.2, sides=(7.4, 6.2, 4.4), peak=-0.6)),
    'halite': facets('halite', 2, 0.4, cube(9.4, 6.6, 4.6, 5.2), cube(5, 11, 2.7, 2.7)),
    'sylvite': facets('sylvite', 7, 0.4, cube(6.6, 6.1, 3.7, 4.2), cube(10.6, 9.5, 3.4, 3.6)),
    'fluorite': facets('fluorite', 3, 0.25, octahedron(9.6, 6.2, 4.9, 5), octahedron(4.6, 11.2, 3, 2.9, (7.4, 6.4, 5.2, 4), 1)),
    'borax': facets('borax', 5, 0.35, spike(11, 4.6, 12.8, 3.8, 1, 1.8, 1.2), spike(4.6, 6, 12.8, 3.6, -0.9, 1.8, 1.2), spike(7.8, 2.2, 14, 4.6, 0.2, 2.2, 1.4, (7.4, 6.4, 4.6))),
    'apatite': facets('apatite', 2, 0.45, spike(11.4, 5.4, 13.2, 3.8, 1.2), spike(4.4, 6.8, 12.8, 3.6, -1.2), spike(7.8, 1.8, 14.2, 5, 0.3, 3)),
    'stibnite': facets('stibnite', 2, 0.3, blade((7.8, 13.6), (2.6, 4.4), 2.2), blade((8.2, 13.6), (13.6, 5.2), 2.2), blade((8, 14), (5.4, 2.4), 2.3),
                       blade((8.2, 14), (10.8, 3), 2.3), blade((8, 14.4), (8.2, 1.4), 2.5)),
    'cinnabar': facets('cinnabar', 6, 0.45, [
        ([(9.6, 2.2), (12.4, 2.2), (13.4, 4.4), (11, 5.6)], 7.6), ([(9.6, 2.2), (11, 5.6), (5.6, 13), (3.4, 10.4)], 6), ([(11, 5.6), (13.4, 4.4), (8.4, 13.2), (5.6, 13)], 4)], [
        ([(3.6, 7.4), (5.6, 6.6), (6.6, 8.4), (4.6, 9.4)], 7.4), ([(3.6, 7.4), (4.6, 9.4), (3.8, 12.6), (2.2, 10.8)], 5.8), ([(4.6, 9.4), (6.6, 8.4), (5.4, 12.4), (3.8, 12.6)], 4)]),
}
