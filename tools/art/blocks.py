"""Block textures drawn by code: decor, connected glass and casings, lamps, nodules. Storage blocks are in plates.py, ores in ores.py."""
import math
import random

import numpy as np

from .brush import BLOTCHES, BROAD, DIAGONAL, FLAKES, SHARDS, field, runs, spread_tones
from .core import Canvas, from_oklch, mix, oklch, ramp
from .materials import brass, dark_steel, lead, steel, titanium


def grain(seed, waves, less=22, more=16):
    """One tone darker or lighter in painted strokes, as shares in percent."""
    return spread_tones(field(seed, waves), {-1: less, 0: 100 - less - more, 1: more})


FLAT, SLANTED, SPOTTED, SCRATCHED, SOFT = grain(3, FLAKES), grain(6, DIAGONAL), grain(7, BLOTCHES), grain(5, SHARDS, 14, 10), grain(9, BROAD, 26, 20)
BROKEN = runs(4), runs(9)


def edge(shades, i, x, y, side):
    """Frame tone in short uneven runs instead of a ruler line."""
    along = x if side[:1] in 'ud' else y
    return shades[max(0, i - BROKEN[i % 2][along])]


def worn(shades, i, x, y, strokes):
    return shades[max(0, min(len(shades) - 1, i + strokes[y, x]))]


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


def metal(color, contrast=1.0):
    """Ramp for solid metal blocks, the two darkest shades are less saturated than in a plain ramp."""
    shades = ramp(color, contrast=contrast)
    for i, keep in ((0, 0.55), (1, 0.8)):
        l, c, h = oklch(shades[i])
        shades[i] = from_oklch(l, c * keep, h)
    return shades


def padded(c):
    """Fills unused space with the nearest used pixel, else mipmaps mix clear pixels into the parts of a texture sheet."""
    used = np.argwhere(c.px[..., 3] > 0)
    source = c.px.copy()
    for y, x in np.argwhere(c.px[..., 3] == 0):
        near = used[np.argmin(((used - (y, x)) ** 2).sum(axis=1))]
        c.px[y, x] = source[near[0], near[1]]
    return c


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


SLATS = ['#4a5462', '#545f6e', '#5d6979', '#667384', '#718092']
DEEP_BLUE = ['#3d4564', '#465070', '#4f597c', '#586387', '#667196']
LEAD_BRICKS = ['#45485a', '#4d5164', '#555a6e', '#5c6177', '#666c83']
SIGN_YELLOW, SIGN_BLACK = ['#bf8a26', '#e6b43c', '#f4d05a'], ['#2a2830', '#35323b', '#45424c']
RADIATION = [
    '....oooo....',
    '..##oooo##..',
    '.####oo####.',
    '.####oo####.',
    'o####oo####o',
    'oo##o##o##oo',
    'ooooo##ooooo',
    'oooooooooooo',
    '.oooo##oooo.',
    '.ooo####ooo.',
    '..o######o..',
    '....####....',
]


def stainless_steel_casing(x, y, ring, side, c):
    """Bright frame around four calm slats."""
    if ring < 2:
        return edge(steel.ramp, BRIGHT_FRAME[ring].get(side, 5), x, y, side)
    i = {0: 4, 3: 1}.get(y % 4, 3)
    if ring == 2 and side in LIT:
        i = max(1, i - 1)
    return worn(SLATS, i, x, y, FLAT) if i > 1 else SLATS[i]


def titanium_casing(x, y, ring, side, c):
    """Light frame around one brushed dark plate."""
    if ring < 2:
        return edge(titanium.ramp, BRIGHT_FRAME[ring].get(side, 5), x, y, side)
    if ring == 2:
        return DEEP_BLUE[0 if side in LIT else 3 + BROKEN[0][x]]
    return worn(DEEP_BLUE, 2, x, y, SLANTED)


def lead_lined_casing(x, y, ring, side, c):
    """Lead bricks in a lead frame, a single block also carries the radiation sign."""
    if ring < 2:
        return edge(lead.ramp, LEAD_FRAME[ring].get(side, 4), x, y, side)
    if c == ALONE and RADIATION[y - 2][x - 2] != '.':
        return worn(SIGN_BLACK if RADIATION[y - 2][x - 2] == '#' else SIGN_YELLOW, 1, x, y, SCRATCHED)
    u, v = (x + (4 if y // 4 % 2 else 0)) % 8, y % 4
    i = 1 if v == 3 or u == 7 else 4 if v == 0 or u == 0 else 3
    if ring == 2 and side in LIT:
        i = max(1, i - 1)
    return worn(LEAD_BRICKS, i, x, y, SPOTTED) if i > 1 else LEAD_BRICKS[i]


PRESSURE = ['#33363d', '#3d4149', '#474c55', '#525862', '#5f6670']


def reactor_casing(x, y, ring, side, c):
    """Thick welded plates with a brass bolt in every corner of the frame."""
    corner = {x, y} <= {2, 13}
    if corner and all(not c[k] for k in ('up' if y == 2 else 'down', 'left' if x == 2 else 'right')):
        return brass.shade(1 if x == 2 and y == 2 else 0)
    if ring < 2:
        return edge(dark_steel.ramp, ({'u': 7, 'l': 7, 'ul': 7, 'd': 3, 'r': 3, 'dr': 2} if ring == 0 else {'d': 6, 'dr': 6}).get(side, 5), x, y, side)
    if ring == 2:
        return PRESSURE[0 if side in LIT else 3]
    if x in (7, 8) and y in (7, 8):
        return worn(PRESSURE, 2, x, y, SPOTTED)
    if x == 8 or y == 8:
        return PRESSURE[1]
    if x == 9 and y != 8 or y == 9 and x != 8:
        return PRESSURE[3]
    return worn(PRESSURE, 2, x, y, SPOTTED)


def reinforced_glass(x, y, ring, side, c):
    s = steel.ramp
    if ring < 1:
        return edge(s, BRIGHT_FRAME[0].get(side, 5), x, y, side)
    if ring == 1:
        return (s[2], 190) if side in LIT else (s[6], 130)
    u, v = x % 8, y % 8
    if u == 7 or v == 7:
        if u == 7 and v == 7:
            return s[5], 190
        return s[4], 100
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
        return edge(p, LEAD_FRAME[ring].get(side, 4), x, y, side)
    if ring == 2:
        return ('#8a8a3a', 170) if side in LIT else ('#f2eca0', 150)
    d = (x + y) % 16
    if d in (5, 6):
        return '#fffde0', 150
    if d == 8:
        return '#fffde0', 105
    return ('#d8d676', 92) if d < 11 else ('#c8c860', 100)


CONNECTED = {'stainless_steel_casing': stainless_steel_casing, 'titanium_casing': titanium_casing, 'lead_lined_casing': lead_lined_casing,
             'reactor_casing': reactor_casing,
             'reinforced_glass': reinforced_glass, 'lead_glass': lead_glass}


def lab_tiles():
    """Four white tiles with a thin grey joint."""
    r = ['#b4bdc7', '#c6ced6', '#d6dce1', '#e2e7ea', '#ecf0f1', '#f8faf9']
    ix = np.zeros((16, 16), dtype=int)
    for y in range(16):
        for x in range(16):
            u, v = x % 8, y % 8
            if u == 7 or v == 7:
                ix[y, x] = BROKEN[0][x if v == 7 else y]
            elif u == 0 or v == 0:
                ix[y, x] = 5 - BROKEN[1][x if v == 0 else y]
            else:
                ix[y, x] = (2 if u == 6 or v == 6 else 3 + (x // 8 + y // 8) % 2) + (SOFT[y, x] if u < 6 and v < 6 else 0)
    return paint(ix, r)


def dark_lab_tiles():
    """Dark octagon tiles with a small teal dot between them."""
    r = ['#262932', '#2f333e', '#383d49', '#404653', '#4b5260']
    teal = ['#1b5b63', '#28787e', '#3f9c9c']
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            a, b = torus(x + 0.5), torus(y + 0.5)
            corner = abs(a) + abs(b)
            if corner <= 3:
                c.set(x, y, teal[2 if a + b < 0 else 1 if a + b < 2 else 0])
            elif corner <= 4 or x == 15 or y == 15:
                c.set(x, y, r[0])
            else:
                c.set(x, y, r[4] if x == 0 or y == 0 else r[1] if x == 14 or y == 14 else worn(r, 2, x, y, SLANTED))
    return c


def hazard_block():
    """Warning stripes with a little wear."""
    yellow, black = ['#a8741c', '#cf9726', '#e6b230', '#f3c84c'], ['#232229', '#2b2a32', '#35343c', '#43424c']
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            d = (x + y) % 16
            c.set(x, y, worn(yellow if d < 8 else black, 3 if d % 8 == 0 else 1 if d % 8 == 7 else 2, x, y, SCRATCHED))
    return c


def led_panel(color):
    """Sixteen diodes in a steel frame, painted for full brightness."""
    dark, plain, light = {'red': ('#a01c26', '#ff5a48', '#ffb09a'), 'green': ('#167236', '#4ce45c', '#b8ffb0'),
                          'blue': ('#1b3fae', '#4c94ff', '#b4dcff'), 'white': ('#8296ac', '#e6f0f6', '#ffffff')}[color]
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            ring, u, v = min(x, y, 15 - x, 15 - y), (x - 2) % 3, (y - 2) % 3
            if ring < 2:
                lit = x + y < 15
                c.set(x, y, edge(dark_steel.ramp, (6 if lit else 3) if ring == 0 else (2 if lit else 4), x, y, 'u' if y in (ring, 15 - ring) else 'l'))
            elif u == 2 or v == 2:
                c.set(x, y, mix(dark, plain, 0.25) if u != v else dark)
            else:
                c.set(x, y, light if u == v == 0 else plain if u + v == 1 else mix(plain, dark, 0.3))
    return c


def soften(c, amount):
    """Pulls all colors toward their average, that lowers the contrast."""
    px = c.px.astype(float)
    middle = px[..., :3].reshape(-1, 3).mean(axis=0)
    px[..., :3] = middle + (px[..., :3] - middle) * amount
    c.px[...] = px.round().astype(c.px.dtype)
    return c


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
            c.set(x, y, worn(d, i, x, y, SLANTED) if ring else edge(d, i, x, y, 'u' if y in (0, 15) else 'l'))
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
                c.set(x, y, edge(s, 2 if low else 6, x, y, 'u' if y in (0, 15) else 'l'))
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
