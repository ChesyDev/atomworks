"""Master drawings of the metal items, the dust heaps and the ion trap.

Drawings are ascii art. Digits are the eight shades of the first ramp, a to h of the second,
i to p of the third, q to x of the fourth, A to H of the fifth and I to P of the sixth.
"""
import math
import random

import numpy as np

from .core import Canvas, from_oklch, hex_rgb, mix, oklch

KEYS = '01234567abcdefghijklmnopqrstuvwxABCDEFGHIJKLMNOPQRSTUVWX'
NEAR = ((1, 0), (-1, 0), (0, 1), (0, -1))
BLANK = '................'


def _ab(chroma, hue):
    return chroma * math.cos(math.radians(hue)), chroma * math.sin(math.radians(hue))


def _toward(hue, target, amount):
    delta = (target - hue + 540) % 360 - 180
    return hue + max(-amount, min(amount, delta))


def _blend(light, pure, grey, vivid):
    a = grey[0] + (pure[0] - grey[0]) * vivid
    b = grey[1] + (pure[1] - grey[1]) * vivid
    return from_oklch(light, math.hypot(a, b), math.degrees(math.atan2(b, a)) % 360)


def shades(color, gloss=1.0, warm=False, sat=1.0):
    """Eight shades of one color. 0 is the outline, 4 the color itself, 7 the spark.

    Grey colors get blue shadows, strong colors turn their hue. gloss sets how bright the top shades are.
    """
    l, c, h = oklch(color)
    c *= sat
    if l > 0.76:
        l = 0.76 + (l - 0.76) * 0.5
    low = max(0.15, l * 0.34)
    high = min(0.99, l + (1 - l) * (0.55 + 0.42 * gloss))
    vivid = max(0.0, min(1.0, (c - 0.045) / 0.05))
    result = []
    for t in (0.0, 0.24, 0.50, 0.77):
        k = 1 - t
        pure = _ab(c * (1 - 0.08 * k), _toward(h, 280, 30 * k))
        grey = _ab(c * (1 - 0.45 * k), h)
        tint = _ab(0.030 * k, 278)
        result.append(_blend(low + (l - low) * t, pure, (grey[0] + tint[0], grey[1] + tint[1]), vivid))
    for t in (0.0, 0.36, 0.70, 1.0):
        pure = _ab(c * (1 - 0.72 * t ** 1.3), _toward(h, 95, 16 * t))
        grey = _ab(c * (1 - 0.75 * t), h)
        tint = _ab(0.016 * t, 88) if warm else _ab(0.008 * t, 230)
        result.append(_blend(l + (high - l) * t, pure, (grey[0] + tint[0], grey[1] + tint[1]), vivid))
    return result


def _rows(art):
    rows = art.strip('\n').split('\n') if isinstance(art, str) else art
    if len(rows) > 16 or max(map(len, rows)) > 16:
        raise ValueError('art is too big: %s' % [r for r in rows if len(r) > 16])
    return rows


def inside(points, x, y):
    hit = False
    j = len(points) - 1
    for i in range(len(points)):
        (xi, yi), (xj, yj) = points[i], points[j]
        if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
            hit = not hit
        j = i
    return hit


class Form:
    """Shaded drawing with a shade, a ramp number and a zone letter for every pixel."""

    def __init__(self, art=BLANK, zones=None):
        self.ix = np.full((16, 16), -1)
        self.mat = np.zeros((16, 16), dtype=int)
        self.zone = np.full((16, 16), '.', dtype='<U1')
        self.stamp(art)
        for y, x in np.argwhere(self.ix >= 0):
            self.zone[y, x] = 'o' if self.edge(x, y) else 'f'
        for y, row in enumerate(_rows(zones) if zones else ()):
            for x, ch in enumerate(row):
                self.zone[y, x] = ch

    def edge(self, x, y):
        return any(not self.filled(x + dx, y + dy) for dx, dy in NEAR)

    def filled(self, x, y):
        return 0 <= x < 16 and 0 <= y < 16 and self.ix[y, x] >= 0

    def put(self, x, y, shade, mat=0, zone='f'):
        if 0 <= x < 16 and 0 <= y < 16:
            self.ix[y, x], self.mat[y, x], self.zone[y, x] = shade, mat, zone
        return self

    def stamp(self, art, x=0, y=0):
        """Draws ascii art over the form. A dot keeps the pixel, an underscore removes it."""
        for dy, row in enumerate(_rows(art)):
            for dx, ch in enumerate(row):
                if ch == '_':
                    self.ix[y + dy, x + dx] = -1
                elif ch != '.':
                    self.mat[y + dy, x + dx], self.ix[y + dy, x + dx] = divmod(KEYS.index(ch), 8)
        return self

    def spots(self, zones):
        return [(int(x), int(y)) for y, x in np.argwhere(self.ix >= 0) if self.zone[y, x] in zones]

    def shift(self, x, y, step, low=1, high=7):
        if self.filled(x, y):
            self.ix[y, x] = max(low, min(high, self.ix[y, x] + step))
        return self

    def dye(self, spots, mat):
        for x, y in spots:
            if self.filled(x, y):
                self.mat[y, x] = mat
        return self

    def patch(self, seed, x, y, size, mat, step=0, zones='f'):
        """Grows a ragged spot of another ramp from one pixel."""
        rnd = random.Random(seed)
        free = set(self.spots(zones))
        spot, rim = [], [(x, y)]
        while rim and len(spot) < size:
            here = rim.pop(rnd.randrange(len(rim)))
            if here in spot or here not in free:
                continue
            spot.append(here)
            rim += [(here[0] + dx, here[1] + dy) for dx, dy in NEAR]
        for px, py in spot:
            self.mat[py, px] = mat
            self.shift(px, py, step)
        return self

    def crystal(self, *faces, mat=0, soft=2, dark=0, ridge=0):
        """Flat faces with one outline around all of them, light on the upper left and dark on the lower right.

        A face is (shade, points) or (shade, points, ramp). Later faces win. ridge brightens the edges between two faces.
        """
        body, face = {}, {}
        for i, (shade, points, *ramp) in enumerate(faces):
            for y in range(16):
                for x in range(16):
                    if inside(points, x + 0.5, y + 0.5):
                        body[x, y], face[x, y] = (shade, ramp[0] if ramp else mat), i
        for (x, y), (shade, ramp) in dict(body).items() if ridge else ():
            for next in ((x + 1, y), (x, y + 1)):
                if next in face and face[next] != face[x, y] and faces[face[next]][0] < shade:
                    body[x, y] = min(7, shade + ridge), ramp
        for x, y in list(body):
            if sum((x + dx, y + dy) in body for dx, dy in NEAR) < 2:
                del body[x, y]
        for y in range(16):
            for x in range(16):
                if (x, y) in body or soft is None:
                    continue
                far = (x - 1, y) in body or (x, y - 1) in body
                near = (x + 1, y) in body or (x, y + 1) in body
                if near and (x, y - 1) not in body:
                    self.put(x, y, (soft + dark) // 2 if far else soft, mat, 'o')
                elif far:
                    self.put(x, y, dark, mat, 'o')
                elif near:
                    self.put(x, y, soft, mat, 'o')
        for (x, y), (shade, ramp) in body.items():
            self.put(x, y, shade, ramp)
        return self

    def line(self, x0, y0, x1, y1, shade, mat=None):
        steps = max(abs(x1 - x0), abs(y1 - y0)) or 1
        for i in range(steps + 1):
            x, y = round(x0 + (x1 - x0) * i / steps), round(y0 + (y1 - y0) * i / steps)
            if self.filled(x, y):
                self.ix[y, x] = shade
                if mat is not None:
                    self.mat[y, x] = mat
        return self

    def prism(self, x0, y0, x1, y1, width, light=6, front=4, side=2, tip=1.6, mat=0, share=0.3):
        """Long pointed crystal from the root x0, y0 to the tip x1, y1."""
        length = math.hypot(x1 - x0, y1 - y0)
        ux, uy = (x1 - x0) / length, (y1 - y0) / length
        nx, ny = (uy, -ux) if uy < 0 else (-uy, ux)

        def p(along, across):
            return x0 + ux * along + nx * across, y0 + uy * along + ny * across

        neck = length - width * tip
        return self.crystal(
            (front, [p(0, width), p(neck, width), p(length, 0), p(neck, -width), p(0, -width)]),
            (light, [p(0, width), p(neck, width), p(length, 0), p(0, width * share)]),
            (side, [p(0, -width), p(neck, -width), p(length, 0), p(0, -width * share)]), mat=mat)

    def paint(self, *ramps):
        canvas = Canvas(16, 16)
        for y, x in np.argwhere(self.ix >= 0):
            canvas.set(x, y, ramps[self.mat[y, x]][self.ix[y, x]])
        return canvas

    def text(self):
        """Ascii art of the form, handy to turn a construction into a hand drawing."""
        return '\n'.join(''.join('.' if s < 0 else KEYS[m * 8 + s] for s, m in zip(*rows)) for rows in zip(self.ix, self.mat))


def glow(canvas, color, power=1.0):
    """Soft light around the drawing for radioactive things."""
    solid = canvas.px[..., 3] > 0
    for y in range(16):
        for x in range(16):
            if solid[y, x]:
                continue
            best = 0
            for dy in range(-2, 3):
                for dx in range(-2, 3):
                    if 0 <= x + dx < 16 and 0 <= y + dy < 16 and solid[y + dy, x + dx]:
                        best = max(best, {1: 88, 2: 50, 4: 30}.get(dx * dx + dy * dy, 0))
            if best:
                canvas.px[y, x] = *hex_rgb(color), min(255, int(best * power))
    return canvas


INGOT = '''
................
................
.........22.....
.......227611...
.....2277555611.
...227755445561.
..27754444556632
.277544455663320
.244665566333220
1444446633332220
134444533332200.
.133445322200...
..113453200.....
....11300.......
'''

INGOT_ZONES = '''
................
................
.........oo.....
.......oottoo...
.....oottttttoo.
...oottttttttto.
..otttttttttttro
.ottttttttttrrro
.ollttttttrrrrro
olllllttrrrrrrro
olllllerrrrrroo.
.ollllerrrroo...
..oollerroo.....
....ooooo.......
'''

BUTTON = '''
................
................
................
.....222222.....
....26666552....
..2267776555211.
.24677766555431.
2566766655554331
2656665555544331
2656555555443231
1455444444332331
.14553333322331.
..135544443320..
...0013333200...
.....000000.....
'''

BAR = '''
........22......
.......2771.....
......277661....
.....27736551...
....2773445651..
...277344455661.
..2773444566530.
.27734445665320.
27734444665320..
2264444665320...
234646665320....
.1346665320.....
..13655320......
...133320.......
....1220........
.....00.........
'''

ROD = '''
................
..........222...
.........267651.
........26765430
.......267654320
......2676543230
.....2676543230.
....2676543230..
...2676543230...
..2676543230....
.2667543230.....
.254467230......
.24434620.......
.1444460........
..13440.........
...110..........
'''

ROD_ZONES = '''
................
..........ooo...
.........obbbbo.
........obbbbbbo
.......obbbbbbbo
......obbbbbbbbo
.....obbbbbbbbo.
....obbbbbbbbo..
...obbbbbbbbo...
..obbbbbbbbo....
.offebbbbbo.....
.offfebbbo......
.offffeeo.......
.offffeo........
..offfo.........
...ooo..........
'''

PUCK = '''
................
................
................
.....222222.....
...2266666522...
..266555555551..
.26555555555551.
.27655555555661.
.24776555566331.
.24447766633321.
.24444433332221.
.14444433332220.
..144443333220..
...0144333200...
.....000000.....
'''

JAR = '''
.....rrrrrr.....
....rwxwvvus....
....rvvuuuts....
....qttsssrq....
.....beeeec.....
...bbeeeeeecb...
..bhfeeeeeeedb..
..bhnnnnnnnndb..
..bhmmmmmmmldb..
..bgmmmmmmlldb..
..bgmmmmmllldb..
..bflmmmmllkcb..
..bellllllkkcb..
..bdkkkkkkkkca..
...aabbbbbbaa...
'''

PLATE_ZONES = '''
................
................
.........oo.....
.......ootto....
.....oottttto...
...oottttttttto.
.oottttttttttto.
otttttttttttttto
otttttttttttttto
.ottttttttttttso
..ottttttttssoo.
...otttttssoo...
....ottssoo.....
.....ossoo......
......ooo.......
'''

PLATE = '''
................
................
.........22.....
.......22771....
.....22774461...
...22774477451..
.22774477444451.
2774477444444451
2564774444444660
.257444444466320
..2544444663200.
...2544663200...
....25632200....
.....132200.....
......000.......
'''

BEADS = '''
................
................
................
....22222.......
..227766511.....
.27776655541....
.277665555431...
.266655554431...
.2555554443320..
.14444433332222.
..13443332277651
...1133220276541
.....0000.155430
..........14330.
...........000..
'''

TABLET = '''
................
................
................
.........22.....
........2761....
.......277651...
......27735661..
.....277345660..
....2773446620..
...27734466320..
...2644666320...
...234666320....
....1366320.....
.....13320......
......120.......
.......0........
'''

SLUG = '''
................
................
.........222....
........27651...
.......2676541..
......267654320.
.....2676543230.
....2676543230..
...2667543230...
...254467230....
...24434620.....
...1444460......
....13440.......
.....110........
'''

SLUG_ZONES = '''
................
................
.........ooo....
........obbbo...
.......obbbbbo..
......obbbbbbbo.
.....obbbbbbbbo.
....obbbbbbbbo..
...offebbbbbo...
...offfebbbo....
...offffeeo.....
...offffeo......
....offfo.......
.....ooo........
'''

PELLET = '''
..22222..
.2666651.
266555551
276556631
244776330
244443320
.1144300.
...000...
'''

AMPOULE = '''
................
.............bb.
............bhgb
...........bwvub
.........bbwvub.
........bhgeedb.
.......bhgeedb..
......bh6654eb..
.....bh765432b..
....bg765432b...
...bf765432b....
..be765432b.....
..bf55432b......
..bg4432b.......
...bf32b........
....bbb.........
'''

HEAPS = (
    '.dcba8766789abd.',
    '.dba98877889acd.',
    '.dcb99ab98778acd',
    '.dba877678899bcd',
    'ddcbba98876789bd',
    '..dca8655679bd..',
)


def lump(form, cx, cy, r, rnd, squash=0.82, mat=0):
    """Rock with flat facets around a flat top."""
    n = rnd.choice((6, 7, 7, 8))
    turn = rnd.uniform(0, 360)
    ring = []
    for i in range(n):
        a = math.radians(turn + 360 / n * (i + rnd.uniform(-0.18, 0.18)))
        k = r * rnd.uniform(0.88, 1.06)
        ring.append((cx + math.cos(a) * k, cy + math.sin(a) * k * squash))
    size = rnd.uniform(0.45, 0.6)
    top = [(cx + (x - cx) * size - r * 0.18, cy + (y - cy) * size - r * 0.22) for x, y in ring]
    faces = [(4, ring)]
    for i in range(n):
        j = (i + 1) % n
        mx, my = (ring[i][0] + ring[j][0]) / 2 - cx, ((ring[i][1] + ring[j][1]) / 2 - cy) / squash
        lit = (-mx * 0.6 - my * 0.8) / r
        shade = 2 + sum(lit > step for step in (-0.62, -0.25, 0.1, 0.45, 0.8))
        faces.append((shade, [ring[i], ring[j], top[j], top[i]]))
    form.crystal(*faces, (5, top), mat=mat)
    mx, my = ((min(p[i] for p in top) + max(p[i] for p in top)) / 2 for i in (0, 1))
    for y in range(16):
        for x in range(16):
            if inside(top, x + 0.5, y + 0.5) and x + y + 1 - mx - my < -0.6:
                form.ix[y, x] = 6
            elif inside(ring, x + 0.5, y + 0.5) and form.ix[y, x] == 2 and 'o' in (form.zone[y, min(15, x + 1)], form.zone[min(15, y + 1), x]):
                form.ix[y, x] = 3


def chunk(seed):
    """Nugget with flat facets, one big and one small piece or a single wide one."""
    rnd = random.Random(seed)
    form = Form()
    layouts = (((6.4, 7.4, 5.0), (12.4, 11.6, 2.7)), ((9.6, 7.2, 5.0), (3.8, 11.4, 2.8)), ((5.2, 6.4, 3.8), (10.8, 10.0, 4.2)), ((8, 8.2, 5.9),))
    for part in layouts[rnd.randrange(4)]:
        lump(form, *part, rnd, 0.74 if part[2] > 5.5 else 0.82)
    return form


def bead(form, cx, cy, rx, ry, mat=0):
    """Small melted drop with a sharp spark and a dark lower right side."""
    body = {}
    for y in range(16):
        for x in range(16):
            dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
            d = dx * dx + dy * dy
            if d <= 1:
                lit = -0.62 * dx - 0.68 * dy + 0.55 * math.sqrt(1 - d)
                body[x, y] = 2 + sum(lit > step for step in (-0.42, -0.02, 0.36, 0.7, 0.9))
    for x, y in list(body):
        if sum((x + dx, y + dy) in body for dx, dy in NEAR) < 2:
            del body[x, y]
    for x, y in body:
        for dx, dy in NEAR:
            if (x + dx, y + dy) not in body:
                form.put(x + dx, y + dy, 0 if dx + dy > 0 else 2, mat, 'o')
    for (x, y), shade in body.items():
        form.put(x, y, shade, mat)


def beads(seed):
    """Two or three drops, the arrangement comes from the seed."""
    rnd = random.Random(seed)
    form = Form()
    layouts = (((6.0, 6.6, 5.0, 3.9), (12.0, 11.5, 2.95, 2.5)),
               ((9.6, 6.6, 4.9, 3.9), (4.0, 11.5, 2.95, 2.5)),
               ((5.5, 5.5, 3.6, 3.0), (11.0, 10.0, 3.9, 3.3)),
               ((8.0, 5.0, 3.6, 3.0), (4.0, 10.5, 2.95, 2.6), (11.5, 11.0, 3.5, 2.9)))
    for cx, cy, rx, ry in layouts[seed % 4]:
        size = rnd.uniform(0.96, 1.06) if rx > 3 else 1
        bead(form, cx, cy, rx * size, ry * size)
    return form


def pellets():
    form = Form().stamp(PELLET, 1, 1)
    return Form(form.stamp(PELLET, 6, 7).text())


def heap(seed, shape, sparks=3, spacing=2.0):
    """Pile of grains lit from the upper left. The shape string holds the top row of every column."""
    rnd = random.Random(seed)
    top = [16 if ch == '.' else int(ch, 16) for ch in HEAPS[shape]]
    for x in range(2, 14):
        if top[x] < 16 and rnd.random() < 0.3:
            top[x] = min(13, top[x] + rnd.choice((-1, 1)))
    for x in range(1, 15):
        if top[x] < min(top[x - 1], top[x + 1]):
            top[x] = min(top[x - 1], top[x + 1])
    columns = [x for x in range(16) if top[x] < 16]
    weight = [(15 - top[x]) ** 3 for x in columns]
    peak = sum(x * w for x, w in zip(columns, weight)) / sum(weight)
    form = Form()
    for x in columns:
        left, right = (top[i] if i in columns else 14 for i in (x - 1, x + 1))
        lean = max(-1, min(1, (left - right) / 2))
        for y in range(top[x], 14 + (3 < x < 12)):
            value = 4.6 + lean * 0.9 * max(0, 1 - (y - top[x]) / 6)
            value -= max(0, x - peak) * 0.16 + max(0, y - 11) * 0.45
            form.put(x, y, max(1, min(6, round(value))))
    base = form.ix.copy()
    form.grains = []
    for _ in range(1200):
        x, y = rnd.randrange(16), rnd.randrange(16)
        if base[y, x] >= 0 and all((x - a) ** 2 + (y - b) ** 2 >= spacing ** 2 for a, b in form.grains):
            form.grains.append((x, y))
    for x, y in form.grains:
        form.ix[y, x] = min(6, base[y, x] + 1)
        for a, b in ((x + 1, y + 1), (x, y + 1)):
            if form.filled(a, b) and (a, b) not in form.grains:
                form.ix[b, a] = max(1, base[b, a] - 1)
    for y in range(16):
        for x in range(16):
            if base[y, x] >= 0:
                continue
            right, left, below, above = (0 <= x + a < 16 and 0 <= y + b < 16 and base[y + b, x + a] >= 0 for a, b in NEAR)
            if above:
                form.put(x, y, 0, zone='o')
            elif left or right or below:
                form.put(x, y, 2 if x <= peak else 1, zone='o')
    lit = [(x, y) for x, y in form.grains if base[y, x] >= 5 and y < 12]
    rnd.shuffle(lit)
    for x, y in lit[:sparks]:
        form.ix[y, x] = 7
    return form


TRAP = '''
....22222221....
...2676655431...
.bhfgfgfeedcdcb.
.bdcdcdcbcbbaba.
..kn........ji..
..ko........ji..
..kp........ji..
..kp........ji..
..ko........ji..
..jn........ji..
..jm........ii..
..jl........ii..
.bhfgfgfeedcdcb.
.bdcdcdcbcbbaba.
...1454433320...
....00000000....
'''

EMPTY = '''
11111111
11112211
11122111
11221111
12211122
11111221
11112211
11111111
'''

# Eight by eight views into the trap. Each one hints at the person or place behind the name.
ATOMS = {
    # a single hot atom
    100: '''
........
...44...
..5665..
.467764.
.467764.
..5665..
...44...
........
''',
    # periodic table
    101: '''
6......6
56...656
65...565
56454656
65545565
........
..4545..
..5454..
''',
    # medal on a ribbon
    102: '''
.5....5.
.65..56.
..6556..
..6776..
.675576.
.675576.
..6776..
........
''',
    # cyclotron spiral
    103: '''
..5665..
.6....5.
5..56..5
5.7..6.5
4.6....5
.5.4455.
..5.....
...456..
''',
    # atom with crossed orbits
    104: '''
.55..55.
5..55..5
5.5..5.5
.5.77.5.
.5.77.5.
5.5..5.5
5..55..5
.55..55.
''',
    # storage ring with six bunches
    105: '''
..5775..
.5....5.
7......7
5......5
5......5
7......7
.5....5.
..5775..
''',
    # seven atoms side by side
    106: '''
...66...
66.77.66
76.44.67
...66...
...76...
66.44.66
76.66.67
...77...
''',
    # shells around a core
    107: '''
.445544.
4......4
4..66..7
5.6776.5
5.6776.5
7..66..4
4......4
.445544.
''',
    # stretched nucleus
    108: '''
.....45.
...45665
..567765
.567765.
.567765.
567765..
56654...
.54.....
''',
    # splitting nucleus
    109: '''
.55.....
5775..6.
5776....
.56.6...
...6.65.
....6775
.6..5775
.....55.
''',
    # straight beam
    110: '''
...66...
.3.77.3.
.4.66.4.
.5.55.5.
.5.77.5.
.4.66.4.
.3.55.3.
...77...
''',
    # x ray
    111: '''
76....67
676..676
.676676.
..6776..
..6776..
.676676.
676..676
76....67
''',
    # sun with one planet
    112: '''
..4444..
.4....7.
4..66..4
4.6776.4
4.6776.4
4..66..4
.4....4.
..4444..
''',
    # rising sun
    113: '''
..4554..
.567765.
46777764
57777775
57777775
46777764
.567765.
..4554..
''',
    # square lattice
    114: '''
7.6..6.7
........
6.7..7.6
...33...
...33...
6.7..7.6
........
7.6..6.7
''',
    # star
    115: '''
...66...
...77...
66777766
.677776.
..6776..
.667766.
.66..66.
.5....5.
''',
    # beams that meet in the middle
    116: '''
7..55..7
.6....6.
...66...
5.6776.5
5.6776.5
...66...
.6....6.
7..55..7
''',
    # three stars
    117: '''
.66.....
6776....
6776.66.
.66.6776
....6776
.66..66.
6776....
.66.....
''',
    # closed shells
    118: '''
.677776.
6......6
7.5665.7
7.6776.7
7.6776.7
7.5665.7
6......6
.677776.
''',
}


def ion_trap(color=None, number=None):
    """Capsule with two coils. Without arguments the trap is empty."""
    form = Form(TRAP)
    glass = '#8fc0d8' if color is None else mix('#8fc0d8', color, 0.4)
    canvas = form.paint(shades('#6f7890', gloss=0.9), shades('#c8794a', gloss=0.95, warm=True), shades(glass))
    if color is None:
        dark = shades('#33405f', gloss=0.3)
        for y, row in enumerate(_rows(EMPTY)):
            for x, ch in enumerate(row):
                canvas.set(4 + x, 4 + y, dark[int(ch)])
        return canvas
    light = shades(color, sat=1.1)
    rows = _rows(ATOMS[number])
    for y in range(8):
        for x in range(8):
            shade = rows[y][x]
            if shade == '.':
                near = sum(int(rows[b][a]) * math.exp(((x - a) ** 2 + (y - b) ** 2) / -1.4)
                           for b in range(8) for a in range(8) if rows[b][a] != '.')
                shade = 0 if near < 3.2 else 1 if near < 11 else 2
            canvas.set(4 + x, 4 + y, light[int(shade)])
    canvas.set(9, 14, light[6])
    canvas.set(10, 14, light[4])
    return canvas
