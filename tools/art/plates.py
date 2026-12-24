"""Storage blocks: calm metal plates with an engraved element symbol, crystals and alloys. Rules: .claude/skills/minecraft-textures."""
import math

import numpy as np

from .blocks import spread, torus, voronoi
from .core import Canvas, from_oklch, mix, oklch

SIZE = 16
# Lightness and hue change of each shade, index 4 is the midtone.
STEPS = ((-0.20, 9), (-0.14, 7), (-0.085, 4), (-0.04, 2), (0, 0), (0.04, -2), (0.08, -4), (0.115, -6))

CAPS = {
    'A': ' ## /#  #/#  #/####/#  #/#  #/#  #', 'B': '### /#  #/#  #/### /#  #/#  #/### ', 'C': ' ## /#  #/#   /#   /#   /#  #/ ## ',
    'D': '### /#  #/#  #/#  #/#  #/#  #/### ', 'E': '####/#   /#   /### /#   /#   /####', 'G': ' ## /#  #/#   /# ##/#  #/#  #/ ###',
    'H': '#  #/#  #/#  #/####/#  #/#  #/#  #', 'I': '###/ # / # / # / # / # /###', 'L': '#   /#   /#   /#   /#   /#   /####',
    'M': '#   #/## ##/# # #/# # #/#   #/#   #/#   #', 'N': '#  #/## #/## #/# ##/# ##/#  #/#  #', 'O': ' ## /#  #/#  #/#  #/#  #/#  #/ ## ',
    'P': '### /#  #/#  #/### /#   /#   /#   ', 'R': '### /#  #/#  #/### /# # /#  #/#  #', 'S': ' ###/#   /#   / ## /   #/   #/### ',
    'T': '#####/  #  /  #  /  #  /  #  /  #  /  #  ', 'U': '#  #/#  #/#  #/#  #/#  #/#  #/ ## ', 'V': '#   #/#   #/#   #/#   #/ # # / # # /  #  ',
    'W': '#   #/#   #/#   #/# # #/# # #/## ##/#   #', 'Y': '#   #/#   #/ # # /  #  /  #  /  #  /  #  ', 'K': '#  #/#  #/# # /##  /# # /#  #/#  #',
    'Z': '####/   #/  # / #  /#   /#   /####',
}
# Small letters stand on the same line, the first row is counted from the top of the capital.
SMALL = {
    'a': (2, ' ## /   #/ ###/#  #/ ###'), 'b': (0, '#   /#   /### /#  #/#  #/#  #/### '), 'c': (2, ' ##/#  /#  /#  / ##'), 'd': (0, '   #/   #/ ###/#  #/#  #/#  #/ ###'),
    'e': (2, ' ## /#  #/####/#   / ###'), 'f': (0, ' ##/#  /## /#  /#  /#  /#  '), 'g': (2, ' ###/#  #/#  #/ ###/   #/ ## '), 'h': (0, '#   /#   /### /#  #/#  #/#  #/#  #'),
    'i': (0, '#/ /#/#/#/#/#'), 'l': (0, '# /# /# /# /# /# / #'), 'm': (2, '#### /# # #/# # #/# # #/# # #'), 'n': (2, '### /#  #/#  #/#  #/#  #'),
    'o': (2, ' ## /#  #/#  #/#  #/ ## '), 'p': (2, '### /#  #/#  #/### /#   /#   '), 'r': (2, '# #/## /#  /#  /#  '), 's': (2, ' ##/#  / # /  #/## '),
    't': (0, ' # / # /###/ # / # / # /  #'), 'u': (2, '#  #/#  #/#  #/#  #/ ###'), 'y': (2, '#  #/#  #/#  #/ ###/   #/ ## '),
}
FLAME = {'lithium': '#c23a44', 'sodium': '#d8892c', 'potassium': '#8c62bc', 'rubidium': '#a83a62', 'cesium': '#3f74c8'}


def shades(color, strength=1.0):
    """Quiet ramp of eight shades around the color."""
    light, chroma, hue = oklch(color)
    light = min(light, 0.86)
    return [from_oklch(max(0.05, min(0.97, light + d * strength)), chroma * (1.12 if d < 0 else 0.94), hue + turn * (1 if 118 < hue < 290 else -1)) for d, turn in STEPS]


def letters(symbol):
    """Pixels of the symbol, centred in 16 by 16."""
    parts = []
    for ch in symbol:
        row, art = SMALL[ch] if ch.islower() else (0, CAPS[ch])
        parts.append((row, art.split('/')))
    width = sum(len(a[0]) for _, a in parts) + len(parts) - 1
    x = (SIZE - width + 1) // 2
    result = set()
    for row, art in parts:
        for dy, line in enumerate(art):
            for dx, ch in enumerate(line):
                if ch == '#':
                    result.add((x + dx, 4 + row + dy))
        x += len(art[0]) + 1
    return result


def engrave(ix, symbol, dark=0, light=6):
    """Cuts the symbol into the plate. The lower edge of every stroke catches the light."""
    mark = letters(symbol)
    for x, y in mark:
        ix[y, x] = dark
    for x, y in mark:
        if (x, y + 1) not in mark and (x, y + 2) not in mark and y + 1 < SIZE - 1:
            ix[y + 1, x] = light
    return ix


def plate():
    """Polished metal: a frame, a bright bevel inside it and two broad bands of light."""
    ix = np.full((SIZE, SIZE), 4)
    for y in range(SIZE):
        for x in range(SIZE):
            d = x + y
            ix[y, x] = 6 if d in (8, 9) else 5 if d in (7, 10, 11, 19, 20) else 3 if d > 23 else 4
    ix[1, 1:15], ix[1:15, 1] = 6, 6
    ix[14, 1:15], ix[1:15, 14] = 2, 2
    ix[1, 14], ix[14, 1], ix[1, 1] = 4, 4, 7
    ix[0, :], ix[:, 0] = 3, 3
    ix[15, :], ix[:, 15] = 2, 2
    ix[0, 15], ix[15, 0] = 2, 2
    return ix


def bolts():
    """High melting metal: one bolt in every corner."""
    ix = plate()
    for x in (2, 12):
        for y in (2, 12):
            ix[y:y + 2, x:x + 2] = ((7, 3), (3, 1))
    return ix


def inset():
    """Noble metal: a second, sunken field like on a minted bar."""
    ix = plate()
    ix[3, 3:13], ix[3:13, 3] = 2, 2
    ix[12, 3:13], ix[3:13, 12] = 7, 7
    ix[3, 12], ix[12, 3] = 4, 4
    return ix


def disc():
    """Rare earth: a round button melted into the plate."""
    ix = plate()
    for y in range(2, 14):
        for x in range(2, 14):
            r = math.hypot(x - 7.5, y - 7.5)
            if r > 6.3:
                ix[y, x] = 3
            elif r > 5.4:
                ix[y, x] = 7 if x + y < 13 else 2 if x + y > 17 else 4
    return ix


SHAPES = {'ingot': plate, 'rod': bolts, 'bar': inset, 'button': disc, 'puck': plate, 'jar': plate}


def colored(ix, ramp, frame=None, rings=1):
    """Paints an index plate, the outer rings can have another ramp."""
    c = Canvas(SIZE, SIZE)
    for y in range(SIZE):
        for x in range(SIZE):
            ring = min(x, y, 15 - x, 15 - y)
            c.set(x, y, (frame if frame and ring < rings else ramp)[ix[y, x]])
    return c


def metal_block(shape, color, symbol=None, id=None):
    """One face of a metal block, without a symbol for top and bottom."""
    ramp, ix = shades(color), SHAPES[shape]()
    if shape == 'puck':
        return glowing(color, symbol)
    if symbol:
        engrave(ix, symbol)
    if shape == 'jar':
        ix[2, 2:14], ix[2:14, 2] = 6, 6
        ix[13, 2:14], ix[2:14, 13] = 2, 2
        if symbol:
            engrave(ix, symbol)
        return colored(ix, ramp, shades(FLAME[id], 1.1), 2)
    return colored(ix, ramp)


def glowing(color, symbol):
    """Radioactive metal: darker plate, the symbol glows and lights up the pixels around it."""
    light, chroma, hue = oklch(color)
    ramp = shades(from_oklch(min(light, 0.52), chroma * 0.8, hue))
    glow = from_oklch(0.88, max(chroma * 1.7, 0.12), hue)
    ix = plate()
    c = colored(ix, ramp)
    if symbol:
        mark = letters(symbol)
        for y in range(2, 14):
            for x in range(1, 15):
                near = min((math.hypot(x - a, y - b) for a, b in mark), default=9)
                if near == 0:
                    c.set(x, y, glow)
                elif near < 1.5:
                    c.set(x, y, mix(ramp[4], glow, 0.24))
    else:
        for y in range(4, 12):
            for x in range(4, 12):
                r = math.hypot(x - 7.5, y - 7.5)
                if r < 2.2:
                    c.set(x, y, glow)
                elif r < 4:
                    c.set(x, y, mix(ramp[4], glow, 0.24))
    return c


def facets(color, seed, count, sx=1.0, sy=1.0, strength=1.0, turn=1.0):
    """Broken crystal: many small faces, each one is light at the top left and falls off to the bottom right."""
    ramp = shades(color, strength)
    points = spread(seed, count)
    cell, near, _ = voronoi(points, sx=sx, sy=sy)
    touching = {n: set() for n in range(count)}
    for axis in (0, 1):
        for a, b in zip(cell.flat, np.roll(cell, -1, axis).flat):
            if a != b:
                touching[a].add(b)
                touching[b].add(a)
    level = {}
    for n in sorted(touching, key=lambda k: -len(touching[k])):
        used = [level[m] for m in touching[n] if m in level]
        level[n] = min((3, 4, 5), key=lambda v: (used.count(v), (v * 7 + n + seed) % 3))
    c = Canvas(SIZE, SIZE)
    size = SIZE / math.sqrt(count)
    for y in range(SIZE):
        for x in range(SIZE):
            px, py = points[cell[y, x]]
            fall = (torus(x + 0.5 - px) * sx * turn + torus(y + 0.5 - py) * sy) / size
            c.set(x, y, ramp[max(0, min(7, int(round(level[cell[y, x]] - fall * 3.6))))])
    return c


CRYSTALS = {
    'boron': lambda: facets('#54463c', 5, 11),
    'graphite': lambda: facets('#41434f', 11, 9, sx=0.45, sy=1.6, strength=0.9),
    'silicon': lambda: facets('#66708f', 4, 9, strength=1.15),
    'phosphorus': lambda: facets('#ab3a2e', 21, 12),
    'sulfur': lambda: facets('#dcbf3a', 8, 11, strength=1.15),
    'germanium': lambda: facets('#96948f', 14, 8, strength=1.1),
    'arsenic': lambda: facets('#7f8777', 31, 12, sx=0.8, sy=1.2),
    'selenium': lambda: facets('#83484e', 17, 10, sx=1.5, sy=0.55),
    'tellurium': lambda: facets('#b3a698', 23, 10, sx=1.5, sy=0.55, strength=1.1),
    'iodine': lambda: facets('#603b82', 27, 11, sx=0.7, sy=1.3, strength=1.15),
}


def steel(color):
    """Two riveted plates."""
    ix = plate()
    ix[7, :], ix[8, :] = 2, 6
    ix[7, 15], ix[8, 15] = 1, 4
    for x in (2, 13):
        for y in (2, 5, 10, 13):
            ix[y, x] = 6
            ix[y + 1, x] = 2
    ix[7, 2] = ix[7, 13] = 2
    ix[14, 2] = ix[14, 13] = 2
    return colored(ix, shades(color))


def stainless(color):
    """Four brushed panels."""
    ix = np.full((SIZE, SIZE), 4)
    for y in range(SIZE):
        for x in range(SIZE):
            u, v = x % 8, y % 8
            ix[y, x] = 6 if v == 0 or u == 0 else 3 if v == 7 or u == 7 else 5 if (u + v) in (5, 6) else 4
    return colored(ix, shades(color, 0.8))


def superalloy(color):
    """Heat plate with a raised cross."""
    ix = plate()
    for y in range(2, 14):
        for x in range(2, 14):
            a, b = abs(x - y), abs(x + y - 15)
            if a <= 1 or b <= 1:
                ix[y, x] = 6 if (a == 1 and y < x) or (b == 1 and x + y < 15) else 5
            elif a == 2 and y > x or b == 2 and x + y > 15:
                ix[y, x] = 2
    return colored(ix, shades(color))


def carbide(color, symbol='WC'):
    """Dark plate with golden bolts."""
    ix = bolts()
    if symbol:
        engrave(ix, symbol)
    c, gold = colored(ix, shades(color)), shades('#c9983e', 1.3)
    for x in (2, 12):
        for y in (2, 12):
            for dy, row in enumerate(((7, 4), (4, 1))):
                for dx, i in enumerate(row):
                    c.set(x + dx, y + dy, gold[i])
    return c


ALLOYS = {'steel': steel, 'stainless_steel': stainless, 'superalloy': superalloy, 'tungsten_carbide': carbide}
