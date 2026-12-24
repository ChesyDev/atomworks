"""Block textures drawn by code: storage blocks, ore overlays, decor, connected glass and casings, lamps."""
import math
import random

import numpy as np

from .core import Canvas, from_oklch, mix, oklch, ramp
from .materials import BLACK, GLYPHS, YELLOW, brass, dark_steel, lead, steel, titanium

DIRS = ((1, 0), (0, 1), (-1, 0), (0, -1))


def paint(ix, shades):
    """Turns an index array into a canvas, negative values stay clear."""
    h, w = ix.shape
    c = Canvas(w, h)
    for y in range(h):
        for x in range(w):
            if ix[y, x] >= 0:
                c.set(x, y, shades[min(int(ix[y, x]), len(shades) - 1)])
    return c


def grid(rows):
    """Ascii digits to an index array, a dot is clear."""
    width = max(map(len, rows))
    return np.array([[-1 if ch in '. ' else int(ch, 36) for ch in row.ljust(width, '.')] for row in rows])


def smooth(seed, cells, size=16, sy=None):
    """Seamless value noise from 0 to 1."""
    rnd = random.Random(seed)
    cy = sy or cells
    g = np.array([[rnd.random() for _ in range(cells)] for _ in range(cy)])
    u = (np.arange(size) + 0.5) * cells / size
    v = (np.arange(size) + 0.5) * cy / size
    x0, y0 = np.floor(u).astype(int), np.floor(v).astype(int)
    fx, fy = u - x0, v - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a = g[np.ix_(y0 % cy, x0 % cells)]
    b = g[np.ix_(y0 % cy, (x0 + 1) % cells)]
    c = g[np.ix_((y0 + 1) % cy, x0 % cells)]
    d = g[np.ix_((y0 + 1) % cy, (x0 + 1) % cells)]
    return (a * (1 - fx) + b * fx) * (1 - fy[:, None]) + (c * (1 - fx) + d * fx) * fy[:, None]


def torus(dx, size=16):
    return (dx + size / 2) % size - size / 2


def voronoi(points, size=16, sx=1.0, sy=1.0):
    """Nearest point index and the distances to the two nearest points on a seamless tile."""
    yy, xx = np.mgrid[0:size, 0:size] + 0.5
    d = np.stack([np.hypot(torus(xx - px, size) * sx, torus(yy - py, size) * sy) for px, py in points])
    order = np.argsort(d, axis=0)
    return order[0], np.take_along_axis(d, order[:1], 0)[0], np.take_along_axis(d, order[1:2], 0)[0]


def spread(seed, count, size=16, tries=60):
    """Seamless blue noise points."""
    rnd = random.Random(seed)
    points = [(rnd.uniform(0, size), rnd.uniform(0, size))]
    while len(points) < count:
        best = max(((rnd.uniform(0, size), rnd.uniform(0, size)) for _ in range(tries)),
                   key=lambda p: min(math.hypot(torus(p[0] - q[0], size), torus(p[1] - q[1], size)) for q in points))
        points.append(best)
    return points


def to_index(v, lo=0, hi=6):
    return np.clip(np.floor(v + 0.5), lo, hi).astype(int)


def metal(color, contrast=1.0):
    """Ramp for solid metal blocks, the two darkest shades are less saturated than in a plain ramp."""
    shades = ramp(color, contrast=contrast)
    for i, keep in ((0, 0.55), (1, 0.8)):
        l, c, h = oklch(shades[i])
        shades[i] = from_oklch(l, c * keep, h)
    return shades


def vivid(color, boost=1.6, least=0.09):
    """Stronger version of an element color for things that glow."""
    l, c, h = oklch(color)
    return from_oklch(max(l, 0.62), max(c * boost, least), h)


def padded(c):
    """Fills unused space with the nearest used pixel, else mipmaps mix clear pixels into the parts of a texture sheet."""
    used = np.argwhere(c.px[..., 3] > 0)
    source = c.px.copy()
    for y, x in np.argwhere(c.px[..., 3] == 0):
        near = used[np.argmin(((used - (y, x)) ** 2).sum(axis=1))]
        c.px[y, x] = source[near[0], near[1]]
    return c


INGOT_SIDE = [
    '0011110000111100',
    '0566655005666550',
    '0544443005444430',
    '1543334115433341',
    '1543234115432341',
    '5443334354433343',
    '5444443254444432',
    '3222222132222221',
    '0111111111111110',
    '0566666665555540',
    '0544444444444430',
    '1543333333333431',
    '1543222222223431',
    '5443555555553443',
    '5444444444444332',
    '3222222222222221',
]
INGOT_TOP = [
    '0000000000000000',
    '0566655005666550',
    '0654443006544430',
    '0544443005444430',
    '0544443005444430',
    '0543343005433430',
    '0543243005432430',
    '0543243005432430',
    '0543253005432530',
    '0543253005432530',
    '0544553005445530',
    '0544443005444430',
    '0544443005444430',
    '0444433004444330',
    '0433322004333220',
    '0000000000000000',
]


def ingots(shades):
    return paint(grid(INGOT_SIDE), shades), paint(grid(INGOT_TOP), shades)


def arc_plate(shades, seed=0):
    """Melted plate with frozen ripples inside a ring of weld beads, heat tint next to the seam."""
    bead = ((5, 6, 4, 2), (4, 5, 3, 2))
    tint = {2: ('#4a5ec0', 0.26), 3: ('#a860a0', 0.20), 4: ('#e8a850', 0.22)}
    n = smooth(seed + 5, 4)
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            ring = min(x, y, 15 - x, 15 - y)
            corner = min(x, 15 - x) + min(y, 15 - y)
            if ring == 0:
                along = x if y in (0, 15) else y
                c.set(x, y, shades[bead[0 if y == 15 or x == 15 else 1][along % 4]])
                continue
            if ring == 1 or corner <= 4:
                c.set(x, y, shades[2 if x + y > 16 else 1])
                continue
            r = math.hypot(x - 5.2, y - 5.2) + n[y, x] * 1.4
            wave = math.cos(r * 1.55)
            i = 4.0 + wave * 0.95 + (13 - x - y) / 16
            color = shades[max(2, min(6, round(i)))]
            depth = min(ring + (n[y, x] > 0.62), max(2, corner - 3))
            if depth in tint:
                color = mix(color, *tint[depth])
            c.set(x, y, color)
    return c


def big_rods(shades, strap):
    """Two thick sintered rods with a strap on each side face, four rod ends on top."""
    lut = [1, 3, 5, 6, 5, 4, 3, 2]
    n = smooth(3, 8, sy=4)
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            i = lut[x % 8] + (1 if n[y, x] > 0.76 else -1 if n[y, x] < 0.24 else 0)
            c.set(x, y, shades[max(1, min(6, i))])
    for y0 in (3, 11):
        for x in range(16):
            i = lut[x % 8]
            c.set(x, y0, strap[min(7, i + 1)])
            c.set(x, y0 + 1, strap[max(1, i - 1)])
            c.set(x, y0 + 2, shades[max(0, i - 3)])
    end = [
        '00122100',
        '01555420',
        '15444431',
        '25433442',
        '25434432',
        '14444331',
        '02433320',
        '00122100',
    ]
    return c, paint(np.tile(grid(end), (2, 2)), shades)


SMALL = {
    'u': ['000', '000', '101', '101', '011'], 'h': ['100', '100', '110', '101', '101'], 'd': ['001', '001', '011', '101', '011'],
    'g': ['000', '011', '101', '011', '001', '110'], 's': ['000', '011', '100', '001', '110'], 'r': ['00', '00', '11', '10', '10'],
    't': ['010', '111', '010', '010', '011'], 'i': ['1', '0', '1', '1', '1'], 'n': ['000', '000', '110', '101', '101'],
}


def glyph(ix, text, dark, light, y=5):
    """Stamps text into the plate, light catches under the lowest strokes."""
    rows = [SMALL[ch] if ch in SMALL else GLYPHS[ch] for ch in text]
    gap = 2 if len(rows) == 2 else 1
    width = sum(len(g[0]) for g in rows) + gap * (len(rows) - 1)
    x = (16 - width) // 2
    for g in rows:
        for yy, row in enumerate(g):
            for xx, bit in enumerate(row):
                if bit == '1':
                    ix[y + yy, x + xx] = dark
                    if yy == len(g) - 1:
                        ix[y + yy + 1, x + xx] = light
        x += len(g[0]) + gap


def minted(shades, symbol):
    """Bullion panel with an engraved border and the stamped element symbol."""
    ix = np.full((16, 16), 4)
    for y in range(16):
        for x in range(16):
            ring = min(x, y, 15 - x, 15 - y)
            if ring == 0:
                ix[y, x] = 1 if y == 15 or x == 15 else 5
            elif ring == 1:
                ix[y, x] = 3 if y == 14 or x == 14 else 6
            elif ring == 2:
                ix[y, x] = 5 if y == 13 or x == 13 else 2
            elif x + y in (7, 8, 21, 23):
                ix[y, x] = 5
    ix[0, 0], ix[15, 15], ix[15, 0], ix[0, 15] = 6, 0, 2, 2
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        ix[y, x] = 2
    glyph(ix, symbol, 1, 6)
    return paint(ix, shades)


TREFOIL = [
    '............',
    '..44....44..',
    '.3554..4553.',
    '.4565..5654.',
    '45664..46654',
    '3344.66.4433',
    '.....66.....',
    '............',
    '.....44.....',
    '....4664....',
    '...456654...',
    '....3553....',
]


def drum(color, shield):
    """Shield plate with bolts and a trefoil shaped window that lets the glow out."""
    shades = ramp(vivid(color))
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            ring = min(x, y, 15 - x, 15 - y)
            low = x == 15 or y == 15 or ring == 1 and (x == 14 or y == 14)
            i = (1 if low else 6) if ring == 0 else (3 if low else 5) if ring == 1 else 4
            c.set(x, y, shield[i])
    c.set(15, 0, shield[3])
    c.set(0, 15, shield[3])
    for x, y in ((2, 2), (12, 2), (2, 12), (12, 12)):
        c.set(x, y, shield[7])
        c.set(x + 1, y, shield[5])
        c.set(x, y + 1, shield[5])
        c.set(x + 1, y + 1, shield[1])
    lit = {(x + 2, y + 2): int(ch) for y, row in enumerate(TREFOIL) for x, ch in enumerate(row) if ch != '.'}
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            if r > 6.7:
                continue
            if r > 5.75:
                c.set(x, y, shield[1 if dx + dy < 0 else 6])
            elif (x, y) not in lit:
                near = sum((x + a, y + b) in lit for a, b in DIRS)
                c.set(x, y, mix(shield[1], shades[3], min(0.62, 0.22 + near * 0.2)))
    for (x, y), i in lit.items():
        c.set(x, y, shades[i])
    return c


ALKALI = {
    'lithium': ('#e8385c', [
        'aaaaaaaaaaaa', 'a0550aa0440a', 'O56642O4553O', 'o45531o34421', 'oo2110oo110o', 'oooooobooooo', 'ooboooooooOo', 'ooooooooboqq',
        'oooqoooooqqq', 'qqqqqqqqqqqq']),
    'sodium': ('#ffb830', [
        'aaaaaaaaaaaa', 'OOOOOOOOOOOO', 'oooooooboooo', 'oooo000ooooo', 'oo006650oboo', 'o0566554200o', '066554431550', '454444324431',
        '444332213321', '333221102210']),
    'potassium': ('#b684f0', [
        'aaaaaaaaaaaa', 'OOOOOOOOOOOO', 'oooboooooooo', 'ooooooo110oo', 'oo110o15531o', 'o15531466420', '146642355310', '035531244211',
        '144210155320', '034200034210']),
    'rubidium': ('#ff5a78', [
        'aaaaaaaaaaaa', 'OOOOOOOOOOOO', 'oggggggggggo', 'gwwgaaaagwag', 'gw5566555g4g', 'ga4455444g3g', 'ga3334333g2g', 'oggggggggggo',
        'ooqoooboqqqq', 'qqqqqqqqqqqq']),
    'cesium': ('#5ab4ff', [
        'aaaaaaaaaaaa', 'aagggggggaaa', 'agwaaaaaagaa', 'agwaaa5aagaa', 'agw5a565agaa', 'agw56665agaa', 'ga555655546g', 'g55544555445',
        'g44443444333', '333333332222']),
}


def tank(id, shades):
    """Sealed tank with a window. The metal lies in oil, lithium floats on it and cesium melts in its ampoule."""
    flame, inside = ALKALI[id]
    s = steel.ramp
    oil = ['#4c3f22', '#7a6630', '#a48c42', '#d2bc6c']
    colors = {'a': '#2b2f3c', 'O': oil[3], 'o': oil[2], 'q': oil[1], 'b': '#f2e6a8', 'g': '#9ccbd6', 'w': '#ffffff'}
    flames = ramp(flame)
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            i = [7, 5, 3, 0][y] if y < 3 else [6, 4, 2][y - 13] if y > 12 else [6, 4][x] if x < 2 else [4, 2][x - 14] if x > 13 else 0
            c.set(x, y, s[i])
    c.hline(2, 13, 12, s[7])
    for y, row in enumerate(inside):
        for x, ch in enumerate(row):
            c.set(x + 2, y + 3, colors[ch] if ch in colors else shades[int(ch)])
    for x in range(2, 14):
        c.blend(x, 3, s[0], 0.75)
    for y in range(4, 13):
        c.blend(2, y, s[0], 0.45)
        c.blend(13, y, '#ffffff', 0.18)
    for x, y in ((11, 4), (10, 5), (9, 6), (8, 7), (12, 5), (11, 6), (10, 7), (9, 8)):
        c.blend(x, y, '#ffffff', 0.34)
    for x in (3, 7, 12):
        c.set(x, 1, s[7])
        c.set(x + 1, 1, s[2])
        c.set(x, 14, s[7])
        c.set(x + 1, 14, s[1])
    for x in (5, 6, 9, 10):
        c.set(x, 14, flames[4 if x in (5, 9) else 3])
        c.set(x, 15, flames[1])
    return c


def tank_top(id):
    """Lid with a bolted flange and a filler cap in the flame color of the metal."""
    s = steel.ramp
    f = ramp(ALKALI[id][0])
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            ring = min(x, y, 15 - x, 15 - y)
            low = x == 15 or y == 15
            c.set(x, y, s[(1 if low else 6) if ring == 0 else 4 if ring > 1 else 5 if x + y < 15 else 3])
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            lit = -(dx + dy)
            if r < 2.4:
                c.set(x, y, f[5 if lit > 1.5 else 4 if lit > -1 else 2])
            elif r < 3.4:
                c.set(x, y, s[1])
            elif r < 5.9:
                c.set(x, y, s[6 if lit > 5 else 5 if lit > 1 else 4 if lit > -4 else 3])
            elif r < 6.8:
                c.set(x, y, s[2 if lit > 0 else 1])
    for k in range(8):
        a = math.radians(k * 45 + 22.5)
        x, y = int(8 + math.cos(a) * 4.7), int(8 + math.sin(a) * 4.7)
        c.set(x, y, s[1])
    return c


def tank_bottom():
    s = steel.ramp
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            ring = min(x, y, 15 - x, 15 - y)
            low = x == 15 or y == 15
            c.set(x, y, s[(2 if low else 5) if ring == 0 else (4 if x + y < 15 else 2) if ring == 3 else 3])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.set(x, y, s[6])
    return c


def facets(seed, count, lo, hi, ridge, edge):
    """Crystal faces as float shades. Every cell is split by a ridge into a lit and a dark side."""
    points = spread(seed, count)
    near, d1, d2 = voronoi(points)
    rnd = random.Random(seed * 7 + 1)
    tone = [rnd.uniform(lo, hi) for _ in points]
    turn = [rnd.uniform(-0.7, 0.7) for _ in points]
    out = np.zeros((16, 16))
    for y in range(16):
        for x in range(16):
            k = near[y, x]
            dx, dy = torus(x + 0.5 - points[k][0]), torus(y + 0.5 - points[k][1])
            a = turn[k]
            side = dx * math.cos(a) + dy * math.sin(a)
            v = tone[k] + (-ridge if side > 0 else ridge * 0.6)
            if d2[y, x] - d1[y, x] < 0.95:
                v += edge if dx + dy < 0 else -edge * 1.3
            out[y, x] = v
    return out, near, d2 - d1


def boron():
    r = ['#0f0b10', '#1f171c', '#33272a', '#4c3b38', '#6f5a50', '#a08a7a', '#e2d2be']
    v, near, gap = facets(41, 11, 1.4, 3.2, 1.0, 1.1)
    c = paint(to_index(v), r)
    for k in (2, 6, 9):
        ys, xs = np.where((near == k) & (gap > 1.6))
        for y, x in zip(ys, xs):
            c.blend(int(x), int(y), '#9a4a22', 0.42)
    for x, y in ((3, 2), (11, 6), (6, 11), (14, 13)):
        c.set(x, y, r[6])
        c.set((x + 1) % 16, y, r[5])
    return c


def graphite_block():
    r = ['#101018', '#1c1d28', '#2b2d3a', '#3e414e', '#575b68', '#7e8490', '#b4bac2']
    points = [(3, 1.2), (11, 2.6), (6, 4.6), (14, 5.4), (1.5, 7.2), (9, 7.6), (4.5, 10), (12.5, 10.4), (0.5, 12.8), (8, 13), (14, 14.8), (5, 15.2)]
    near, d1, d2 = voronoi(points, sx=0.42, sy=1.75)
    tone = [2.6, 3.4, 2.2, 3.0, 3.6, 2.4, 3.2, 2.0, 2.6, 3.7, 2.8, 2.2]
    v = np.zeros((16, 16))
    for y in range(16):
        for x in range(16):
            k = near[y, x]
            v[y, x] = tone[k] + 0.25 * math.sin(x * 1.1 + k * 2)
            if near[(y - 1) % 16, x] != k:
                v[y, x] += 1.7
            elif near[(y + 1) % 16, x] != k:
                v[y, x] -= 1.6
            elif near[y, (x + 1) % 16] != k:
                v[y, x] -= 1.0
    return paint(to_index(v), r)


def silicon_block():
    r = ['#1b1f3a', '#2b3354', '#404c74', '#5b6a96', '#8090b8', '#aebcdc', '#e8f0fc']
    points = [(3, 3), (10.5, 1.5), (14, 8), (6.5, 8.5), (1.5, 12), (10.5, 13.2)]
    near, d1, d2 = voronoi(points)
    lines = [(1, 1), (1, 0), (1, -1), (0, 1), (1, 1), (1, -1)]
    tone = [4, 2, 3, 5, 2, 4]
    hue = ['#4a6ad8', '#6a50c0', '#4a90d8', '#5a78d0', '#5a48b0', '#7a60cc']
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            k = near[y, x]
            a, b = lines[k]
            band = (a * x + b * y) % 8
            i = tone[k] + (1 if band in (0, 1) else -1 if band == 4 else 0)
            if near[(y - 1) % 16, x] != k or near[y, (x - 1) % 16] != k:
                i += 1
            elif near[(y + 1) % 16, x] != k or near[y, (x + 1) % 16] != k:
                i -= 2
            c.set(x, y, mix(r[max(0, min(6, i))], hue[k], 0.20))
    return c


def phosphorus_block():
    r = ['#26060e', '#480d18', '#701a20', '#9c2c26', '#c44a34', '#e8805a', '#ffc49a']
    v = 2.0 + 2.6 * (smooth(3, 4) * 0.6 + smooth(8, 8) * 0.4)
    points = spread(15, 6)
    near, d1, d2 = voronoi(points)
    rnd = random.Random(15)
    for y in range(16):
        for x in range(16):
            k = near[y, x]
            dx, dy = torus(x + 0.5 - points[k][0]), torus(y + 0.5 - points[k][1])
            v[y, x] -= (dx + dy) * 0.14
            gap = d2[y, x] - d1[y, x]
            if gap < 0.75:
                v[y, x] = 0.8
            elif gap < 1.7 and dx + dy < 0:
                v[y, x] += 1.0
            elif rnd.random() < 0.10:
                v[y, x] += 1.2
    return paint(to_index(v), r)


def sulfur_block():
    r = ['#5c3806', '#93650c', '#c4951a', '#e8c22c', '#f8e04c', '#fff38a', '#fffde0']
    c = paint(to_index(facets(16, 9, 2.6, 4.2, 0.9, 1.3)[0]), r)
    for x, y in ((4, 3), (12, 2), (8, 9), (1, 12), (13, 12)):
        c.set(x, y, r[6])
    return c


def germanium_block():
    """Two diagonal stems with side branches, like a frozen melt surface."""
    r = ['#26242c', '#3e3b43', '#5e5a60', '#7f7a7c', '#a49e9c', '#cfc9c2', '#f6f1e8']
    ix = to_index(2.5 + (smooth(6, 4) - 0.5) * 1.8, 2, 3)
    def put(x, y, i):
        ix[y % 16, x % 16] = max(ix[y % 16, x % 16], i)
    lengths = [6, 0, 3, 0, 5, 0, 2, 0, 6, 0, 3, 0, 4, 0, 2, 0]
    for ox, flip in ((0, 1), (8, -1)):
        for s in range(16):
            for n in range(1, lengths[(s + ox // 2) % 16] + 1):
                put(ox + s + n * flip, s, 5 if n < 3 else 4)
                put(ox + s, s + n * flip, 4)
        for s in range(16):
            put(ox + s, s, 6 if s % 2 == 0 else 5)
    for y in range(16):
        for x in range(16):
            if ix[y, x] < 4 and ix[(y - 1) % 16, (x - 1) % 16] > 4:
                ix[y, x] = 1
    return paint(ix, r)


def arsenic_block():
    r = ['#1c1f20', '#30342f', '#4a5048', '#6a7166', '#8f968a', '#bcc2b4', '#eaeee0']
    points = [(4, 4), (12, 3), (8.5, 10), (15.5, 11), (2, 13)]
    near, d1, d2 = voronoi(points)
    lut = [6, 5, 4, 5, 3, 4, 2, 3, 1, 1]
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            k = near[y, x]
            dx, dy = torus(x + 0.5 - points[k][0]), torus(y + 0.5 - points[k][1])
            i = lut[min(9, int(d1[y, x] * 1.35))]
            lit = -(dx + dy) / max(1, d1[y, x])
            i += 1 if lit > 0.9 else -1 if lit < -0.9 else 0
            if d2[y, x] - d1[y, x] < 0.7:
                i = 1
            color = r[max(0, min(6, i))]
            if int(d1[y, x] * 1.35) in (2, 4):
                color = mix(color, '#8a6a3a', 0.25)
            c.set(x, y, color)
    return c


def selenium_block():
    r = ['#1d0f18', '#351a26', '#552a36', '#7c444c', '#a56a6c', '#d2a09a', '#f8ddd0']
    points = [(3, 13), (11, 5)]
    near, d1, d2 = voronoi(points)
    rnd = random.Random(8)
    bins = 20
    streak = [[(1.3 if n % 2 else -0.9) + rnd.uniform(-0.6, 0.6) for n in range(bins)] for _ in points]
    v = np.zeros((16, 16))
    for y in range(16):
        for x in range(16):
            k = near[y, x]
            dx, dy = torus(x + 0.5 - points[k][0]), torus(y + 0.5 - points[k][1])
            a = (math.atan2(dy, dx) / (2 * math.pi)) % 1
            v[y, x] = 3.5 + streak[k][int(a * bins)] - d1[y, x] * 0.22 - (dx + dy) * 0.09
            if d1[y, x] < 1.5:
                v[y, x] = 5
            elif d2[y, x] - d1[y, x] < 1.0:
                v[y, x] = 1 if dx + dy > 0 else 2
    return paint(to_index(v), r)


def tellurium_block():
    r = ['#2a2430', '#473e4c', '#6e6470', '#9a8f96', '#c2b8b8', '#e2dbd6', '#fbf8f2']
    points = [(1, 2), (5, 9), (3, 15), (8.5, 3), (9.5, 12), (12.5, 7), (14.5, 14.5), (15, 0.5), (7, 6.5)]
    near = np.zeros((16, 16), dtype=int)
    v = np.zeros((16, 16))
    tone = [4.0, 3.0, 4.6, 3.4, 4.4, 3.0, 3.8, 4.8, 2.6]
    for y in range(16):
        for x in range(16):
            best = []
            for k, (px, py) in enumerate(points):
                dy = torus(y + 0.5 - py)
                dx = torus(x + 0.5 - px + dy * 0.5)
                best.append((abs(dx) * 1.7 + abs(dy) * 0.42, k, dx))
            best.sort()
            _, k, dx = best[0]
            near[y, x] = k
            v[y, x] = tone[k] + (1.0 if dx < -0.5 else 0.2 if dx < 0.6 else -1.2)
            if best[1][0] - best[0][0] < 0.32:
                v[y, x] -= 1.6 if dx > 0 else 0.5
    return paint(to_index(v), r)


def iodine_block():
    r = ['#130a22', '#241238', '#3c2058', '#5a3580', '#8058ac', '#b48ede', '#efd8ff']
    rnd = random.Random(53)
    ix = np.full((16, 16), 1)
    plates = [(1, 1), (9, 0), (5, 4), (13, 5), (0, 8), (8, 8), (4, 12), (12, 12), (15, 2), (2, 5), (10, 13)]
    for n, (px, py) in enumerate(plates):
        w, h, tone = rnd.choice((5, 6, 7)), rnd.choice((4, 5)), rnd.choice((2, 3, 3, 4))
        for yy in range(h):
            for xx in range(w):
                sx = px + xx + (h - 1 - yy) // 2
                i = tone + (2 if yy == 0 else 1 if xx == 0 else -1 if yy == h - 1 or xx == w - 1 else 0)
                if (xx + yy) == 3 and tone > 2:
                    i += 1
                ix[(py + yy) % 16, sx % 16] = i
    return paint(ix, r)


CRYSTALS = {'boron': boron, 'graphite': graphite_block, 'silicon': silicon_block, 'phosphorus': phosphorus_block, 'sulfur': sulfur_block,
            'germanium': germanium_block, 'arsenic': arsenic_block, 'selenium': selenium_block, 'tellurium': tellurium_block, 'iodine': iodine_block}


def beams(shades):
    """Steel girders stacked crosswise, upper half shows two ends and lower half one long side."""
    side = [
        '1555555115555551',
        '1444443114444431',
        '0011310000113100',
        '0001410000014100',
        '0001410000014100',
        '0011310000113100',
        '1555555115555551',
        '1333332113333321',
        '5666666666655555',
        '3444444444444333',
        '1111111111111111',
        '2232222223222232',
        '2622222622222622',
        '2122222122222122',
        '5555555555555555',
        '3333333333333332',
    ]
    top = [('1' + '54' + '4445'[n % 4] + '4' + '43' + '1') * 2 for n in range(16)]
    ix = grid(top)
    for x in (2, 5, 10, 13):
        for y in (2, 10):
            ix[y, x], ix[y + 1, x] = 6, 2
    return paint(grid(side), shades), paint(ix, shades)


def polished(shades):
    """Brushed sheets in a parquet, the grain turns by a quarter from sheet to sheet."""
    rnd = random.Random(304)
    ix = np.zeros((16, 16), dtype=int)
    for j in range(2):
        for i in range(2):
            tone = [rnd.choice((3, 4, 4, 5)) for _ in range(8)]
            tone[2], tone[5] = 5, 3
            for y in range(8):
                for x in range(8):
                    v = tone[y if (i + j) % 2 == 0 else x]
                    if x + y in (5, 6) or x + y == 9:
                        v += 1
                    if x == 0 or y == 0:
                        v = 6 if x + y < 5 else 5
                    if x == 7 or y == 7:
                        v = 2 if x + y > 9 else 3
                    ix[j * 8 + y, i * 8 + x] = max(2, min(6, v))
            ix[j * 8 + 7, i * 8 + 7] = 1
    return paint(ix, shades)


def honeycomb(shades):
    """Heat tinted honeycomb seal of a turbine."""
    cell = [
        '0112211001122110',
    ]
    tint = ['#e8b060', '#c87878', '#8860b0', '#4a68c0']
    c = Canvas(16, 16)
    points = [(4, 4), (12, 4), (0, 12), (8, 12)]
    for y in range(16):
        for x in range(16):
            d = []
            for px, py in points:
                dx, dy = abs(torus(x + 0.5 - px)), abs(torus(y + 0.5 - py))
                d.append((max(dx, dx * 0.5 + dy * 0.94), torus(x + 0.5 - px), torus(y + 0.5 - py)))
            d.sort()
            m, dx, dy = d[0]
            lit = -(dx + dy)
            if d[1][0] - m < 1.0:
                i = 6 if lit > 2.4 else 5 if lit > 0 else 4 if lit > -2.5 else 3
            elif m > 2.7:
                i = 1 if lit > 0 else 3
            else:
                i = 0 if lit > 0 else 1
            color = shades[i]
            if i > 2:
                color = mix(color, tint[((x + y) // 4) % 4], 0.28)
            c.set(x, y, color)
    return c


def inserts(shades):
    """Cutting inserts with a clamp hole, two edges have a gold coating."""
    rows = [
        '0gGGGG30',
        'G5665443',
        'G6554432',
        'G5400442',
        'G5401542',
        'G4445432',
        '34443321',
        '03222210',
    ]
    c = Canvas(16, 16)
    gold = {'g': '#ffe89a', 'G': '#d2a040'}
    for j in range(2):
        for i in range(2):
            for y, row in enumerate(rows):
                for x, ch in enumerate(row):
                    c.set(i * 8 + x, j * 8 + y, gold[ch] if ch in gold else shades[int(ch)])
    return c


def overlay(stamps, layout, shades, **extra):
    """Places ascii crystals on a clear seamless tile. Later ones cover earlier ones."""
    colors = {str(i): c for i, c in enumerate(shades)}
    colors.update(extra)
    c = Canvas(16, 16)
    for name, x, y in layout:
        for yy, row in enumerate(stamps[name]):
            for xx, ch in enumerate(row):
                if ch not in '. ':
                    c.set((x + xx) % 16, (y + yy) % 16, colors[ch])
    return c


def bauxite():
    s = {
        'a': ['.cCc.', 'cC43c', 'C4213', 'c3123', '.332.'],
        'b': ['.cC.', 'C43c', 'c213', '.32.'],
        'c': ['Cc', 'c2'],
        'd': ['.c.', 'c43', '.31'],
    }
    return overlay(s, [('a', 1, 1), ('b', 6, 0), ('c', 5, 5), ('b', 9, 4), ('d', 13, 6), ('a', 4, 8), ('d', 1, 11), ('c', 9, 9), ('b', 12, 11), ('c', 14, 1),
                       ('d', 8, 13)],
                   ['#3a140e', '#64261a', '#963e28', '#be5e3e', '#dc8a60', '#eeb48c', '#fbe2c4'], c='#d79a70', C='#f2cfa6')


def cassiterite():
    s = {
        'a': ['...4..', '..453.', '.46332', '453221', '342110', '.2110.', '..00..'],
        'b': ['..5.', '.432', '4321', '3210', '.10.'],
        'c': ['.4.', '432', '210', '.0.'],
        'q': ['.Qq', 'Qq.'],
    }
    return overlay(s, [('q', 6, 3), ('q', 0, 9), ('q', 13, 5), ('q', 8, 14), ('a', 1, 2), ('b', 8, 0), ('a', 9, 7), ('c', 5, 9), ('b', 2, 12), ('c', 13, 2), ('c', 14, 12)],
                   ['#150b0d', '#2b1a19', '#4a3028', '#75503c', '#ab8058', '#e4c088', '#fff6da'], Q='#ded6c8', q='#a89c8e')


def galena():
    s = {
        'a': ['555554', '544443', '543323', '543243', '544433', '322221'],
        'b': ['6554', '5432', '5322', '3221'],
        'c': ['654', '532', '321'],
    }
    return overlay(s, [('b', 5, 1), ('a', 1, 3), ('c', 0, 10), ('c', 12, 1), ('a', 9, 8), ('b', 3, 11), ('c', 8, 13)],
                   ['#1f2230', '#343a4e', '#525b72', '#77819b', '#9da8c0', '#c4cfdf', '#f6fbff'])


def ilmenite():
    s = {
        'a': ['......54', '....5432', '..543321', '54332110', '3211000.', '100.....'],
        'b': ['....65', '..5432', '543210', '3210..', '0.....'],
        'c': ['..54', '5321', '210.'],
    }
    return overlay(s, [('a', 0, 1), ('b', 7, 4), ('c', 4, 6), ('a', 6, 8), ('b', 0, 11), ('c', 12, 1), ('c', 13, 13)],
                   ['#0b0c16', '#1a1c2c', '#2f324a', '#4d5274', '#767ea8', '#a6b0d8', '#e6eefc'])


def chromite():
    s = {
        'a': ['.332.', '35321', '33211', '22110', '.110.'],
        'b': ['.32.', '3531', '2211', '.10.'],
        'c': ['32', '10'],
        'g': ['gGg.', '.gGg'],
        'h': ['Gg'],
    }
    row = [('g', 0, 0), ('h', 5, 0), ('g', 8, 1), ('h', 13, 0), ('g', 1, 4), ('h', 7, 4), ('g', 11, 4), ('a', 2, 0), ('b', 7, 0), ('a', 11, 0), ('b', 15, 1), ('b', 5, 3),
           ('c', 10, 5), ('c', 0, 5)]
    layout = [(n, x, y + 2) for n, x, y in row] + [(n, x + 7, y + 9) for n, x, y in row if (n, x) not in (('a', 11), ('h', 13), ('c', 0))]
    return overlay(s, layout, ['#08090c', '#15161b', '#26282e', '#3d4146', '#666c6e', '#a4acaa', '#e4eae4'], g='#3c6a44', G='#74a85c')


def pentlandite():
    s = {
        'a': ['..5554..', '.456443.', '45644332', '34433321', '.332221.', '..211...'],
        'b': ['.554.', '56443', '44332', '.221.'],
        'v': ['.43', '32.'],
        'w': ['43', '.2'],
        'p': ['pP', '.p'],
    }
    return overlay(s, [('v', 7, 4), ('w', 10, 6), ('v', 13, 10), ('w', 5, 9), ('v', 0, 8), ('w', 15, 15), ('a', 0, 2), ('b', 10, 1), ('a', 7, 8), ('b', 1, 11), ('p', 3, 4),
                       ('p', 10, 10), ('p', 12, 2)],
                   ['#33190f', '#5c3a1c', '#8c6229', '#bd9046', '#deb868', '#f4dc98', '#fffbe0'], p='#a86a5c', P='#d49a84')


def wolframite():
    s = {
        'a': ['.54', '542', '432', '532', '421', '531', '421', '431', '321', '210', '.0.'],
        'b': ['...54', '..543', '.5421', '5321.', '421..', '10...'],
        'c': ['.5', '42', '31', '21', '0.'],
        'q': ['.QQ.', 'QQqq', '.qq.'],
        'r': ['Qq', 'q.'],
    }
    return overlay(s, [('q', 4, 2), ('r', 0, 5), ('q', 11, 8), ('r', 6, 12), ('r', 13, 2), ('q', 1, 13), ('a', 3, 1), ('a', 9, 4), ('b', 11, 0), ('b', 5, 9), ('c', 0, 8),
                       ('c', 14, 9), ('c', 7, 2)],
                   ['#0d0a0c', '#1d1718', '#332a28', '#544840', '#867668', '#bcac98', '#f0e8d8'], Q='#f0ece6', q='#b8b2ae')


def molybdenite():
    s = {
        'a': ['....55..', '..55443.', '55443355', '43355443', '.5544322', '..43221.', '....1...'],
        'b': ['...55.', '.55443', '54435.', '435432', '..321.'],
        'c': ['.56', '543', '321'],
    }
    return overlay(s, [('a', 0, 1), ('b', 9, 2), ('a', 6, 8), ('b', 0, 10), ('c', 6, 6), ('c', 13, 13)],
                   ['#182030', '#2a364c', '#42526e', '#617390', '#8a9cb6', '#bac9dc', '#f2f8ff'])


def monazite():
    s = {
        'a': ['.65.', '6543', '4334', '.24.'],
        'b': ['.6.', '543', '324'],
        'c': ['65', '32'],
        'd': ['5'],
    }
    return overlay(s, [('a', 2, 1), ('b', 8, 0), ('c', 12, 3), ('b', 5, 5), ('a', 10, 6), ('c', 1, 7), ('b', 14, 9), ('a', 4, 10), ('c', 9, 11), ('b', 0, 13), ('b', 12, 12),
                       ('d', 7, 3), ('d', 14, 1), ('d', 8, 14), ('d', 3, 7), ('d', 6, 8)],
                   ['#3a1408', '#6a2c10', '#a2541e', '#d28434', '#f0b45c', '#fcdc94', '#fffbe0'])


def pitchblende():
    s = {
        'a': ['.y21y.', 'y34211', '234621'[:6], '123211', '112110', '.1000.'],
        'b': ['.21y', '3421', '1310', '.00.'],
        'c': ['32', '10'],
    }
    return overlay(s, [('b', 6, 1), ('a', 1, 3), ('b', 6, 5), ('c', 4, 9), ('c', 12, 1), ('b', 14, 5), ('a', 9, 8), ('b', 6, 11), ('b', 13, 12), ('c', 1, 12), ('c', 10, 6)],
                   ['#060809', '#121619', '#232a2b', '#3d4744', '#7e9478', '#b8d49c', '#effbd0'], y='#7fb81e')


def coltan():
    s = {
        'a': ['5554', '4443', '4b32', '4332', '43p2', '4332', '2211'],
        'b': ['...54..', '..5432.', '.543b1.', '5432p1.', '.3321..', '..11...'],
        'c': ['54', '43', '32', '11'],
        'f': ['.Ff', 'Fff'],
        'g': ['Ff', '.f'],
    }
    return overlay(s, [('f', 5, 1), ('g', 12, 2), ('f', 0, 9), ('g', 6, 13), ('f', 13, 13), ('a', 1, 1), ('b', 6, 4), ('c', 13, 7), ('b', 1, 10), ('a', 9, 9), ('c', 10, 0)],
                   ['#0a0a12', '#181924', '#2b2c3c', '#434559', '#686c82', '#9ca2b6', '#e0e6f0'], b='#4a62c8', p='#a0508c', F='#ecd0b8', f='#b8917c')


def zircon():
    s = {
        'a': ['.6.', '654', '643', '543', '432', '.1.'],
        'b': ['..65.', '.6543', '6543.', '432..', '.1...'],
        'c': ['.655.', '65443', '.321.'],
        'd': ['.5.', '543', '432', '.1.'],
        'e': ['5', '3'],
    }
    return overlay(s, [('a', 2, 0), ('b', 8, 1), ('c', 0, 8), ('d', 13, 5), ('a', 7, 7), ('b', 10, 11), ('d', 3, 12), ('e', 6, 5), ('e', 12, 9), ('e', 0, 5), ('e', 8, 15),
                       ('d', 14, 14)],
                   ['#2a0d0c', '#561c15', '#883524', '#b85638', '#e08a60', '#f8c49c', '#fff0e0'])


def lepidolite():
    s = {
        'a': ['.55554.', '5333332', '.55554.', '5333332', '.44443.', '3222221', '.1111..'],
        'b': ['..554', '55332', '.3554', '55332', '.2221'],
        'c': ['554', '332', '211'],
        'd': ['6.'],
    }
    return overlay(s, [('b', 7, 0), ('a', 0, 3), ('c', 13, 3), ('b', 8, 7), ('a', 4, 10), ('c', 13, 11), ('c', 0, 13), ('d', 2, 3), ('d', 10, 7), ('d', 6, 10), ('d', 9, 0)],
                   ['#38204c', '#5c3874', '#86589e', '#ae80c6', '#d0a8e2', '#eccff6', '#fff4ff'])


def barite():
    s = {
        'a': ['5..5..5..', '45.55.54.', '.45455443', '5.4544332', '455443321', '.3443321.', '..22211..'],
        'b': ['.5.5.', '45543', '.4432', '.321.'],
        'c': ['5.5', '443', '.2.'],
    }
    return overlay(s, [('a', 0, 2), ('b', 10, 1), ('a', 7, 9), ('b', 1, 11), ('c', 12, 6), ('c', 5, 0)],
                   ['#3c4a60', '#5e7088', '#8a9db4', '#b2c4d6', '#d6e2ec', '#f2f8fb', '#ffffff'])


def halite():
    s = {
        'a': ['555554', '533333', '534443', '534.43'.replace('.', '3'), '534433', '433332'],
        'b': ['5554', '5333', '5342', '4322'],
        'c': ['554', '532', '321'],
    }
    return overlay(s, [('b', 6, 0), ('a', 0, 2), ('c', 11, 2), ('c', 6, 6), ('a', 9, 7), ('b', 2, 10), ('c', 0, 14), ('c', 7, 13), ('c', 14, 14)],
                   ['#7a4650', '#a86c70', '#d09a96', '#eec4bc', '#fadcd4', '#fff3ee', '#ffffff'])


def sylvite():
    s = {
        'a': ['.3443.', '346543', '345542', '234432', '.2222.'],
        'b': ['.343.', '34543', '24432', '.222.'],
        'c': ['.33.', '3543', '.22.'],
    }
    diagonal = [('a', 0, 9), ('b', 5, 6), ('a', 9, 3), ('b', 13, 0), ('b', 1, 13), ('a', 5, 11), ('b', 10, 8), ('a', 14, 5), ('c', 4, 1), ('c', 12, 13)]
    return overlay(s, diagonal, ['#4c1510', '#7e2a1c', '#b84c2c', '#e27a4c', '#f6a87c', '#fdd8bc', '#fffaf2'])


def fluorite():
    s = {
        'a': ['..66..', '.6555.', '645543', '644332', '64g3h2', '5443h2', '.4321.', '..21..'],
        'b': ['.65.', '6543', '64g2', '53h2', '.21.'],
        'c': ['.6.', '642', '531', '.1.'],
    }
    return overlay(s, [('b', 7, 0), ('a', 1, 1), ('c', 12, 2), ('b', 5, 6), ('a', 9, 7), ('c', 1, 10), ('b', 4, 11), ('c', 14, 13)],
                   ['#2c1252', '#4c2684', '#7446b8', '#9c70dc', '#c29cf2', '#e4ccfd', '#fff8ff'], g='#58d0a8', h='#2e8c8c')


def borax():
    """Cross fibre vein, the threads stand upright between two seams."""
    r = ['#6a7068', '#92998e', '#b8beb2', '#d8dcd0', '#ecefe6', '#f9faf4', '#ffffff']
    c = Canvas(16, 16)
    rnd = random.Random(20)
    upper = [1, 1, 2, 2, 3, 3, 3, 2, 2, 1, 1, 0, 0, 0, 1, 1]
    lower = [12, 12, 12, 11, 11, 10, 10, 10, 10, 11, 11, 12, 12, 13, 13, 12]
    for tops, tall in ((upper, 5), (lower, 3)):
        for x in range(16):
            tone = (5, 3, 6, 4)[x % 4] if rnd.random() < 0.8 else 4
            for k in range(-1, tall + 1):
                y = (tops[x] + k) % 16
                if k == -1 or k == tall:
                    if (x + tall) % 7:
                        c.set(x, y, r[1 if k == -1 else 0])
                else:
                    c.set(x, y, r[max(1, min(6, tone - (1 if k == tall - 1 else 0)))])
    for x, y in ((5, 8), (13, 6), (12, 7), (3, 7)):
        c.set(x, y, r[4])
        c.set((x + 1) % 16, y, r[2])
    return c


def apatite():
    s = {
        'a': ['.566.', '56554', '34443', '54322', '54322', '54322', '43221', '.111.'],
        'b': ['.55.', '5665', '5443', '4332', '.11.'],
        'c': ['..565.', '.55443', '654321', '54321.', '.321..'],
    }
    return overlay(s, [('a', 2, 0), ('b', 9, 1), ('c', 10, 7), ('a', 6, 8), ('b', 0, 10), ('b', 12, 13)],
                   ['#0a2c38', '#12505a', '#1f7c7e', '#3aaca2', '#74d6c4', '#b4f4e0', '#f2fff8'])


def stibnite():
    s = {
        'a': ['..........65', '.......5543.', '....554321..', '..5443211...', '.443211.....', '32211.......'],
        'b': ['...65', '...54', '..643', '..53.', '..52.', '.543.', '.42..', '.42..', '431..', '32...', '21...'],
        'c': ['.......65', '......543', '.....542.', '....532..', '...5421..', '..4321...', '.4321....', '3321.....', '221......'],
        'd': ['23...', '143..', '.254.', '.1354', '..165', '....6'],
        'e': ['123344556', '.11122233'],
        'f': ['.1.', '243', '254', '.35', '.36', '..5'],
    }
    return overlay(s, [('d', 10, 0), ('f', 14, 1), ('e', 1, 14), ('a', 1, 9), ('b', 1, 3), ('c', 1, 6)],
                   ['#161a26', '#2a3142', '#465066', '#6c7a94', '#93a3bc', '#c4d1e2', '#fbfdff'])


def cinnabar():
    s = {
        'a': ['..554.', '.56443', '564332', '54332.', '.221..'],
        'b': ['.554', '5443', '432.', '.1..'],
        'v': ['.43', '43.', '3..'],
        'w': ['44', '.3'],
        'm': ['MH', 'mM'],
        'n': ['H', 'm'],
    }
    return overlay(s, [('v', 6, 5), ('w', 9, 4), ('v', 13, 8), ('v', 4, 13), ('w', 0, 9), ('a', 0, 2), ('b', 10, 1), ('a', 8, 9), ('b', 2, 10), ('b', 14, 13), ('m', 6, 3),
                       ('m', 13, 6), ('n', 6, 12), ('n', 3, 8), ('n', 11, 15)],
                   ['#3c0410', '#6e0a18', '#aa1624', '#e0322e', '#fa6a4c', '#ffae88', '#fff0de'], M='#b8c4d2', H='#f8fcff', m='#6c7a8e')


def native_sulfur():
    s = {
        'a': ['...5..', '..564.', '.56543', '565432', '554332', '.43321', '..321.', '...1..'],
        'b': ['..5.', '.564', '5543', '4432', '.321', '..1.'],
        'c': ['.5.', '543', '432', '.1.'],
        'd': ['54', '32'],
    }
    return overlay(s, [('b', 7, 0), ('a', 1, 1), ('c', 12, 2), ('d', 5, 8), ('a', 9, 6), ('b', 2, 10), ('c', 7, 12), ('d', 14, 14), ('d', 14, 7), ('d', 0, 8)],
                   ['#4e2a08', '#8a5a0c', '#c2921a', '#eac42a', '#fae452', '#fff69a', '#fffeec'])


def iridosmine():
    s = {
        'a': ['..666..', '.65544.', '6554443', '5544432', '.44332.', '..221..'],
        'b': ['.665.', '65544', '54432', '.321.'],
        'c': ['...66.', '.65544', '655443', '54432.', '.221..'],
        'd': ['65', '53', '.1'],
    }
    return overlay(s, [('a', 1, 1), ('b', 10, 1), ('c', 7, 6), ('b', 1, 9), ('a', 9, 11), ('d', 15, 6), ('d', 6, 13), ('d', 14, 10), ('d', 4, 14), ('d', 8, 3)],
                   ['#20283c', '#3a4664', '#5a6a8e', '#7b8db2', '#a0b1d0', '#ccd8ec', '#ffffff'])


ORES = {f.__name__: f for f in (bauxite, cassiterite, galena, ilmenite, chromite, pentlandite, wolframite, molybdenite, monazite, pitchblende, coltan, zircon,
                                lepidolite, barite, halite, sylvite, fluorite, borax, apatite, stibnite, cinnabar, native_sulfur, iridosmine)}
NODULE = ['#17131a', '#251f25', '#352c30', '#473c3c', '#5c4e49', '#786860', '#a08e7e']
NODULES = [
    [((6.3, 6.3), (7, 3, 5), 22.5), ((6.3, 6.3), (5, 4, 7), 22.5), ((6.3, 6.3), (4, 5, 4), 22.5), ((11.5, 4.5), (4, 2, 3), -22.5), ((11.5, 4.5), (3, 3, 4), -22.5),
     ((10.8, 10.8), (5, 2, 4), 45), ((10.8, 10.8), (4, 3, 5), 45), ((5, 12), (3, 2, 2), 0), ((5, 12), (2, 1, 3), 0)],
    [((9.5, 9), (7, 3, 6), -22.5), ((9.5, 9), (6, 4, 7), -22.5), ((9.5, 9), (4, 5, 4), -22.5), ((4.5, 5), (4, 2, 3), 45), ((4.5, 5), (3, 3, 4), 45),
     ((4, 11), (3, 2, 3), 22.5), ((9.5, 3.5), (3, 2, 2), 0), ((9.5, 3.5), (2, 1, 3), 0)],
]


def nodule_texture():
    """Knobbly skins. The upper half holds two tops that are lit in the middle, the lower half holds sides that get dark at the floor."""
    rnd = random.Random(31)
    points = [(x * 2.7 + rnd.uniform(-0.6, 0.6), y * 2.7 + rnd.uniform(-0.6, 0.6)) for x in range(6) for y in range(6)]
    near, d1, d2 = voronoi(points)
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            k = near[y, x]
            knob = -(torus(x + 0.5 - points[k][0]) + torus(y + 0.5 - points[k][1])) * 0.42 + (k * 7 % 5 - 2) * 0.16
            if y < 9:
                cx, cy, rx, ry = (4.5, 4.5, 4.6, 4.6) if x < 9 else (12.5, 3.5, 3.6, 3.6)
                r = math.hypot((x + 0.5 - cx + 0.8) / rx, (y + 0.5 - cy + 0.8) / ry)
                base = 4.9 - r * r * 1.9
            else:
                base = [4.2, 3.6, 3.0, 2.3, 1.6, 1.3, 1.0][y - 9]
            c.set(x, y, NODULE[int(max(0, min(6, round(base + knob))))])
    for x, y in ((6, 11), (13, 10), (7, 7)):
        c.blend(x, y, '#b87440', 0.5)
    return c


def nodule_models():
    """Each nodule is a pile of crossed boxes around one center, given as center, size and turn."""
    result = []
    for cluster in NODULES:
        elements = []
        for (cx, cz), (w, h, d), turn in cluster:
            big = max(w, d) > 4
            tx, tz = (4.5, 4.5) if big else (12.5, 3.5)
            top = [tx - w / 2, tz - d / 2, tx + w / 2, tz + d / 2]
            shift = 0 if big else 9
            faces = {f: {'uv': [shift, 9, shift + (w if f in ('north', 'south') else d), 9 + h], 'texture': '#all'} for f in ('north', 'south', 'west', 'east')}
            faces['up'] = {'uv': top, 'texture': '#all'}
            faces['down'] = {'uv': top, 'texture': '#all', 'cullface': 'down'}
            e = {'from': [cx - w / 2, 0, cz - d / 2], 'to': [cx + w / 2, h, cz + d / 2], 'faces': faces}
            if turn:
                e['rotation'] = {'origin': [cx, 0, cz], 'axis': 'y', 'angle': turn}
            elements.append(e)
        result.append(elements)
    return result


SIDES = ('up', 'down', 'left', 'right')
CORNERS = {'topLeft': ('up', 'left'), 'topRight': ('up', 'right'), 'bottomLeft': ('down', 'left'), 'bottomRight': ('down', 'right')}
ALONE = {k: False for k in SIDES + tuple(CORNERS)}
LIT = ('u', 'l', 'ul')
BRIGHT_FRAME = ({'u': 6, 'l': 6, 'ul': 7, 'd': 3, 'r': 3, 'dr': 2}, {'d': 6, 'dr': 6})
LEAD_FRAME = ({'u': 6, 'l': 6, 'ul': 7, 'd': 2, 'r': 2, 'dr': 1}, {'d': 6, 'r': 5, 'dr': 6, 'ur': 5, 'dl': 5})


def contexts():
    """All 47 neighbour sets that can happen, a corner only counts when both sides next to it are connected."""
    for bits in range(256):
        c = {k: bool(bits >> i & 1) for i, k in enumerate(SIDES + tuple(CORNERS))}
        if all(not c[k] or c[a] and c[b] for k, (a, b) in CORNERS.items()):
            yield c


def tile_index(c):
    """Sheet position of a neighbour set, the same rules as AllCTTypes.OMNIDIRECTIONAL in Create."""
    borders = sum(not c[k] for k in SIDES)
    x = c['up'] + 2 * c['down']
    y = c['left'] + 2 * c['right']
    if borders == 0:
        x += c['topRight'] + 2 * c['topLeft']
        y += 2 * c['bottomRight'] + c['bottomLeft']
    if borders == 1:
        for side, row, a, b in (('right', 4, 'bottomLeft', 'topLeft'), ('left', 5, 'bottomRight', 'topRight'),
                                ('down', 6, 'topLeft', 'topRight'), ('up', 7, 'bottomLeft', 'bottomRight')):
            if not c[side] and (c[a] or c[b]):
                x, y = c[a] + 2 * c[b] - 1, row
    if borders == 2 and any(c[k] for k in CORNERS):
        x += 3
    return x + 8 * y


def ring_side(x, y, c):
    """Distance to the nearest open border and the side it belongs to. Inner corners count as two letter sides."""
    found = []
    for side, d in (('up', y), ('left', x), ('down', 15 - y), ('right', 15 - x)):
        if not c[side]:
            found.append((d, side[0]))
    for name, (a, b) in CORNERS.items():
        if c[a] and c[b] and not c[name]:
            dy = y if a == 'up' else 15 - y
            dx = x if b == 'left' else 15 - x
            found.append((max(dx, dy), a[0] + b[0]))
    if not found:
        return 99, ''
    least = min(d for d, _ in found)
    sides = [s for d, s in found if d == least]
    return least, ''.join(sorted(set(''.join(sides)), key='uldr'.index))


def single(painter, c=ALONE):
    tile = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            ring, side = ring_side(x, y, c)
            color = painter(x, y, ring, side, c)
            if isinstance(color, tuple):
                tile.set(x, y, *color)
            else:
                tile.set(x, y, color)
    return tile


def connected(painter):
    """The 128 by 128 sheet for a painter fn(x, y, ring, side, context) that returns a color or a color with alpha."""
    sheet = Canvas(128, 128)
    for c in contexts():
        i = tile_index(c)
        sheet.paste(single(painter, c), i % 8 * 16, i // 8 * 16)
    return sheet


def stainless_steel_casing(x, y, ring, side, c):
    s, d = steel.ramp, dark_steel.ramp
    if ring < 2:
        return s[BRIGHT_FRAME[ring].get(side, 5)]
    rib = [5, 4, 3, 2][y % 4]
    if (x + y // 4 * 7) % 16 in (3, 4, 5) and rib > 2:
        rib += 1
    if ring == 2:
        rib = max(0, rib - 2) if side in LIT else rib - 1
    return d[rib]


def titanium_casing(x, y, ring, side, c):
    t = titanium.ramp
    deep = ['#1a1b34', '#262a46', '#353b5c', '#474f74', '#606a92', '#848eb4']
    if ring < 2:
        return t[BRIGHT_FRAME[ring].get(side, 5)]
    u, v = x % 4, y % 4
    i = 2
    if (x // 4 + y // 4) % 2 == 0:
        i = 5 if (u, v) == (2, 1) else 4 if u + v == 3 else 1 if u + v == 4 else 2
    else:
        i = 5 if (u, v) == (1, 1) else 4 if u == v else 1 if u == v - 1 else 2
    if ring == 2:
        i = max(0, i - 2) if side in LIT else max(1, i - 1)
    return deep[i]


def lead_lined_casing(x, y, ring, side, c):
    p = lead.ramp
    if ring < 2:
        return p[LEAD_FRAME[ring].get(side, 4)]
    row = y // 4
    u, v = (x + (4 if row % 2 else 0)) % 8, y % 4
    i = 1 if v == 3 or u == 7 else 5 if v == 0 or u == 0 else 4
    if v == 0 and u == 0:
        i = 6
    elif (u, v) in ((6, 1), (6, 2), (3, 2)):
        i = 3
    if ring == 2:
        i = max(0, i - 2) if side in LIT else max(1, i - 1)
    if c == ALONE:
        r = math.hypot(x - 7.5, y - 7.5)
        if r < 5.9:
            black = 2 <= x < 14 and 2 <= y < 14 and TREFOIL[y - 2][x - 2] != '.'
            lit = x + y < 15
            return BLACK[1 if r < 5.1 else 0] if black else YELLOW[(3 if lit else 2) if r < 5.1 else 4 if lit else 1]
    return p[i]


def reinforced_glass(x, y, ring, side, c):
    s = steel.ramp
    if ring < 1:
        return s[BRIGHT_FRAME[0].get(side, 5)]
    if ring == 1:
        return (s[2], 190) if side in LIT else (s[6], 130)
    u, v = x % 8, y % 8
    if u == 7 or v == 7:
        if u == 7 and v == 7:
            return s[6], 225
        return s[4], 165 if (u + v) % 2 else 135
    d = x + y
    if d in (9, 10) and 3 <= x <= 6:
        return '#ffffff', 130
    if d == 12 and 4 <= x <= 7:
        return '#ffffff', 80
    if d in (23, 24) and 10 <= x <= 13:
        return '#ffffff', 70
    return '#c4e6ea', 22


def lead_glass(x, y, ring, side, c):
    p = lead.ramp
    if ring < 2:
        return p[LEAD_FRAME[ring].get(side, 4)]
    if ring == 2:
        return ('#8a8a3a', 170) if side in LIT else ('#f2eca0', 150)
    d = (x + y) % 16
    if d in (5, 6):
        return '#fffde0', 150
    if d == 8:
        return '#fffde0', 105
    return ('#d8d676', 92) if d < 11 else ('#c8c860', 100)


CONNECTED = {'stainless_steel_casing': stainless_steel_casing, 'titanium_casing': titanium_casing, 'lead_lined_casing': lead_lined_casing,
             'reinforced_glass': reinforced_glass, 'lead_glass': lead_glass}


def lab_tiles():
    r = ['#424a5f', '#69748c', '#929eb2', '#b6c0cd', '#d1d8de', '#e6eaea', '#f6f7f2', '#ffffff']
    ix = np.zeros((16, 16), dtype=int)
    tone = ((0, -1), (-1, 0))
    for y in range(16):
        for x in range(16):
            i, j, u, v = x // 8, y // 8, x % 8, y % 8
            t = 6 + tone[j][i]
            if u == 7 or v == 7:
                t = 2 if u == 7 and v == 7 else 3
            elif u == 0 or v == 0:
                t = 7 if u + v < 5 else 6
            elif u == 6 or v == 6:
                t = 4
            elif u + v == 4 and u < 4:
                t = 7
            elif u + v > 8:
                t -= 1
            ix[y, x] = t
    return paint(ix, r)


def dark_lab_tiles():
    """Octagon tiles with a small teal dot between them."""
    r = ['#15171e', '#20232c', '#2c303b', '#3a404c', '#4a515e', '#5f6875', '#828d99']
    teal = ['#0d3b44', '#17616a', '#2b9298', '#6cd0cc']
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            dx, dy = abs(torus(x + 0.5)), abs(torus(y + 0.5))
            if dx + dy <= 3:
                lit = torus(x + 0.5) + torus(y + 0.5)
                c.set(x, y, teal[3 if lit < -1.5 else 2 if lit <= 0 else 1 if lit < 2.5 else 0])
                continue
            if dx + dy <= 4 or x == 15 or y == 15:
                c.set(x, y, r[0])
                continue
            i = 3
            if x == 0 or y == 0:
                i = 5
            elif x == 14 or y == 14:
                i = 1
            elif dx + dy <= 5:
                i = 5 if torus(x + 0.5) > 0 and torus(y + 0.5) > 0 else 2
            elif x + y in (9, 10) and 2 < x < 8:
                i = 4
            elif x + y > 18:
                i = 2
            c.set(x, y, r[i])
    return c


def hazard_block():
    yellow = ['#8a5a12', '#c88a16', '#f0b41e', '#fcd23c', '#ffe97a']
    black = ['#0f0e13', '#1a1920', '#26252d', '#34333c', '#4a4a54']
    n = smooth(77, 8)
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            d = (x + y) % 16
            shades = yellow if d < 8 else black
            k = d % 8
            i = 4 if k == 0 else 3 if k < 5 else 2 if k < 7 else 1
            if n[y, x] > 0.80:
                i = max(0, i - 1)
            elif n[y, x] < 0.13:
                i = min(4, i + 1)
            c.set(x, y, shades[i])
    s = steel.ramp
    for x, y, i in ((3, 2, 5), (4, 2, 3), (12, 10, 5), (12, 11, 3), (6, 13, 5), (13, 4, 4), (1, 9, 4)):
        c.set(x, y, s[i])
    return c


def led_panel(color):
    """Matrix of round diodes with a hot center, painted for full brightness."""
    r = {'red': ['#3a0710', '#7a0d18', '#d41e24', '#ff5a44', '#ffc0a0', '#fff4ea'],
         'green': ['#06280f', '#0c5a1c', '#1fb032', '#5cf05a', '#c4ffa8', '#f8fff0'],
         'blue': ['#081140', '#10258c', '#2150f0', '#4c9cff', '#b0e0ff', '#f4fcff'],
         'white': ['#39404e', '#6d7a8e', '#b4c4d4', '#e2eef4', '#f8fdff', '#ffffff']}[color]
    cell = ['0111', '1343', '1454', '1343']
    ix = np.tile(grid(cell), (4, 4))
    for y in range(16):
        for x in range(16):
            if (x // 4 + y // 4) % 2 and ix[y, x] == 4:
                ix[y, x] = 3
    return paint(ix, r)


def server_front(frame, frames=16):
    """Rack front with four units. The diodes blink in their own pattern, the small screen shows a moving curve."""
    d = dark_steel.ramp
    green, amber, blue = ('#17401e', '#58e84c', '#dcffc0'), ('#4a2c0c', '#ffae2e', '#ffe9a8'), ('#14305c', '#48a8ff', '#d0f2ff')
    rnd = random.Random(7)
    blink = [[rnd.random() for _ in range(frames)] for _ in range(24)]
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            c.set(x, y, d[6 if x == 0 or y == 0 else 1 if x == 15 or y == 15 else 0])
    for y0, h in ((1, 3), (5, 3), (9, 3), (13, 2)):
        for k in range(h):
            c.hline(1, y0 + k, 14, d[(5, 4, 2)[k] if h == 3 else (4, 3)[k]])
        c.set(1, y0, d[6])
        c.set(1, y0 + 1, d[2])
        c.set(14, y0 + 1, d[2])
    for x in (3, 5, 7, 9):
        c.set(x, 2, d[0])
        c.set(x, 1, d[6])
        c.set(x + 1, 2, d[3])
    c.set(11, 2, green[1 + (blink[0][frame] < 0.25)])
    c.set(13, 2, amber[1 if blink[1][frame] < 0.4 else 0])
    for x in range(3, 10):
        for k in range(3):
            c.set(x, 5 + k, '#0a262c')
        lift = [0, 1, 2, 1, 0, 0, 1, 0][(x + frame // 2) % 8]
        c.set(x, 7 - lift, '#58f0d8')
        if lift:
            c.set(x, 7, '#17606a')
    c.set(11, 6, blue[1 + (frame % 4 < 2)])
    c.set(13, 6, blue[1 if blink[2][frame] < 0.6 else 0])
    for x in (3, 4, 6, 7, 9):
        c.set(x, 10, d[0])
        c.set(x, 11, d[1])
    c.set(11, 10, green[1 if blink[3][frame] < 0.7 else 0])
    c.set(12, 10, green[1 if blink[4][frame] < 0.5 else 0])
    c.set(13, 10, green[1 if blink[5][frame] < 0.35 else 0])
    for n, x in enumerate(range(2, 14, 2)):
        on = blink[6 + n][frame // 2 * 2]
        c.set(x, 13, green[2 if on < 0.2 else 1 if on < 0.7 else 0])
        c.set(x, 14, d[0])
        c.set(x + 1, 14, d[1])
    return c


def server_side():
    d = dark_steel.ramp
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            ring = min(x, y, 15 - x, 15 - y)
            low = x == 15 or y == 15
            i = (1 if low else 6) if ring == 0 else 3 if ring == 1 and (x == 1 or y == 1) else 5 if ring == 1 else 4
            c.set(x, y, d[i])
    for y in (4, 6, 8, 10):
        for x in range(4, 12):
            c.set(x, y, d[0])
            c.set(x, y + 1, d[6 if x < 9 else 5])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.set(x, y, d[7])
        c.set(x, y + 1 if y < 13 else y - 1, d[1 if y < 13 else 2])
    return c


def server_top():
    """Lid with a round fan behind a guard."""
    d = dark_steel.ramp
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            ring = min(x, y, 15 - x, 15 - y)
            low = x == 15 or y == 15
            i = (1 if low else 6) if ring == 0 else 4
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            if r < 6.2:
                a = math.degrees(math.atan2(dy, dx)) + r * 11
                i = 1 if r > 5.3 and dx + dy < 0 else 6 if r > 5.3 else 5 if r < 1.6 else 2 if a % 60 < 34 else 0
                if 1.6 <= r <= 5.3 and (abs(r - 3.6) < 0.45):
                    i = 5
            c.set(x, y, d[i])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.set(x, y, d[7])
    return c


def vent_grate():
    """Steel frame with slanted slats, the gaps are clear."""
    s = steel.ramp
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            ring = min(x, y, 15 - x, 15 - y)
            low = x == 15 or y == 15
            if ring == 0:
                c.set(x, y, s[2 if low else 6])
            elif ring == 1:
                c.set(x, y, s[5 if x == 14 or y == 14 else 3])
            else:
                v = (y - 2) % 4
                if v < 3:
                    c.set(x, y, s[(6, 4, 2)[v]])
    for y in range(2, 14):
        for x in (7, 8):
            c.set(x, y, s[5 if x == 7 else 3])
    c.set(15, 0, s[4])
    c.set(0, 15, s[4])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.set(x, y, s[7])
    return c


GAS = {
    'helium': ('#f0743c', '#ffb084', '#ffe0c4', '#fffaf0'),
    'neon': ('#d81c14', '#ff4a22', '#ff9a5c', '#ffeccc'),
    'argon': ('#7a6ae4', '#b4a6ff', '#dcd4ff', '#fdfaff'),
    'krypton': ('#74cf9c', '#b8f4d0', '#e2ffec', '#ffffff'),
    'xenon': ('#2444e0', '#5c8cff', '#a8ccff', '#f2faff'),
    'radon': ('#129a34', '#4ce85c', '#a8ff98', '#f4ffe8'),
    'hydrogen': ('#c0186c', '#ff52a8', '#ffa2d4', '#fff0f8'),
    'nitrogen': ('#5a1cb4', '#a04cf0', '#d49cff', '#fcecff'),
    'mercury': ('#4c9cdc', '#a4dcff', '#dcf4ff', '#ffffff'),
    'sodium': ('#e07804', '#ffb020', '#ffdc68', '#fffbd8'),
}


def lamp_cap():
    """Sheet for the end fittings: end plate, steel rim, brass cup, electrode."""
    s, b = steel.ramp, brass.ramp
    c = Canvas(16, 16)
    for y in range(8):
        for x in range(8):
            ring = min(x, y, 7 - x, 7 - y)
            low = x == 7 or y == 7
            i = (3 if low else 6) if ring == 0 else 4
            c.set(x, y, s[i])
            dx, dy = x - 3.5, y - 3.5
            r = math.hypot(dx, dy)
            if r < 1.3:
                c.set(x, y, b[6 if dx + dy < 0 else 4])
            elif r < 2.7:
                c.set(x, y, b[2 if dx + dy < 0 else 5])
    c.set(0, 0, s[7])
    c.set(7, 7, s[2])
    for x in range(8):
        c.set(8 + x, 0, s[[5, 7, 6, 5, 5, 4, 4, 3][x]])
    for x in range(7):
        c.set(8 + x, 2, b[[4, 7, 6, 5, 5, 4, 3][x]])
        c.set(8 + x, 3, b[[3, 5, 4, 4, 3, 3, 2][x]])
    for y in range(7):
        for x in range(7):
            ring = min(x, y, 6 - x, 6 - y)
            c.set(8 + x, 8 + y, b[(6 if x + y < 6 else 3) if ring == 0 else 2])
    for y in range(3):
        for x in range(2):
            c.set(x, 8 + y, s[[5, 3][x] - (1 if y == 2 else 0)])
        c.set(2, 8 + y, s[4])
    return c


def lamp_off(gas=None):
    """Clear tube, a filled one has a faint tint of its gas."""
    c = Canvas(16, 16)
    tint = GAS[gas][1] if gas else '#bfe4ec'
    for y in range(10):
        for x in range(6):
            if x in (0, 5):
                c.set(x, y, mix('#d4eef2', tint, 0.35 if gas else 0), 150 if x == 0 else 120)
            elif x == 1:
                c.set(x, y, '#ffffff', 170 if y in (1, 2, 3, 4, 6) else 70)
            else:
                c.set(x, y, tint, 58 if gas else 34)
    c.set(4, 8, '#ffffff', 110)
    c.set(4, 7, '#ffffff', 80)
    if gas == 'mercury':
        for x, y in ((2, 9), (3, 9), (4, 9), (3, 8)):
            c.set(x, y, '#d8e0e8' if y == 8 else '#a8b4c2', 235)
    if gas == 'sodium':
        for x, y in ((2, 8), (4, 9), (3, 1), (4, 2), (2, 9)):
            c.set(x, y, '#d8cdb0', 210)
    return c


def lamp_lit(gas, frame, frames):
    """Glass, halo, hot core and gas column of a burning lamp, side by side. Striations drift along the core.

    Halo and gas are only seen on the far side of the core, so the core stays white hot from every angle.
    """
    edge, body, soft, hot = GAS[gas]
    c = Canvas(16, 16)
    for y in range(10):
        wave = math.sin(2 * math.pi * (y / 5 - frame / frames))
        end = y in (0, 9)
        for x in range(6):
            c.set(x, y, edge if end else body, 70 if end else 34)
        if y in (1, 2, 3, 6):
            c.set(1, y, '#ffffff', 135)
        for x in range(4):
            c.set(6 + x, y, mix(body, soft, 0.45 + 0.3 * wave), int(205 + wave * 25))
            c.set(12 + x, y, mix(edge, body, 0.55 if not end else 0.1), 190)
        for x in range(2):
            c.set(10 + x, y, hot if wave > -0.4 else mix(soft, hot, 0.55))
    return c
