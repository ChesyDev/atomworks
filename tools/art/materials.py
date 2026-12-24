"""Painters for machine faces, 16 pixels per block.

A paint is called with a face size and returns a Canvas: steel(16, 12, seed=3)
Add decorations with plus: steel + rivets() + gauge(4, 3)
Every pixel comes from a small ramp, so shadows and decorations stay inside the palette.
"""
import math
import random

import numpy as np

from .core import Canvas, hex_rgb, mix, ramp, rgb_hex

LOOKUP = {}
EMPTY = -1


def register(shades):
    for i, c in enumerate(shades):
        LOOKUP.setdefault(hex_rgb(c), (shades, i))
    return shades


def _seed(*parts):
    value = 2166136261
    for ch in '|'.join(str(p) for p in parts):
        value = ((value ^ ord(ch)) * 16777619) & 0xffffffff
    return value


def shifted(rgb, steps):
    """Moves a color along its own ramp. Unknown colors are darkened or lightened with a small hue shift."""
    key = tuple(int(c) for c in rgb)
    found = LOOKUP.get(key)
    if found:
        shades, i = found
        return hex_rgb(shades[max(0, min(len(shades) - 1, i + steps))])
    if steps < 0:
        f = 0.80 ** -steps
        return tuple(int(c * k) for c, k in zip(key, (f * 0.98, f * 0.98, min(1, f * 1.04))))
    f = 1 - 0.80 ** steps
    return tuple(int(c + (255 - c) * f) for c in key)


def shift(canvas, x, y, steps):
    if 0 <= x < canvas.w and 0 <= y < canvas.h and canvas.px[y, x, 3] > 0:
        canvas.px[y, x, :3] = shifted(canvas.px[y, x, :3], steps)


class Edges:
    """Tells a painter which border pixels are real outer edges. All of them by default."""

    def __init__(self, w, h, sides='tblr'):
        self.t = np.full(w, 't' in sides)
        self.b = np.full(w, 'b' in sides)
        self.l = np.full(h, 'l' in sides)
        self.r = np.full(h, 'r' in sides)

    def mirrored(self):
        other = Edges(len(self.t), len(self.l))
        other.t, other.b, other.l, other.r = self.t[::-1].copy(), self.b[::-1].copy(), self.r.copy(), self.l.copy()
        return other


class Paint:
    """Base painter plus decorations. The painter is fn(w, h, rnd, edges) and returns a Canvas."""

    def __init__(self, name, fn, decos=(), clear=False, glow=False, ao=True, material=None):
        self.name, self.fn, self.decos = name, fn, tuple(decos)
        self.clear, self.glow, self.ao, self.material = clear, glow, ao, material

    def __call__(self, w, h, seed=0, edges=None, mirror=False):
        """Mirror flips the light of the base paint for faces whose right side points up. Decorations stay in place."""
        w, h = max(1, int(math.ceil(w - 1e-6))), max(1, int(math.ceil(h - 1e-6)))
        rnd = random.Random(_seed(self.name, w, h, seed))
        edges = edges or Edges(w, h)
        canvas = self.fn(w, h, rnd, edges.mirrored()).flip_x() if mirror else self.fn(w, h, rnd, edges)
        for deco in self.decos:
            deco(canvas, rnd)
        return canvas

    def __add__(self, deco):
        decos = deco if isinstance(deco, (list, tuple)) else (deco,)
        return Paint(self.name, self.fn, self.decos + tuple(decos), self.clear, self.glow, self.ao, self.material)

    def flat(self):
        """Same paint without automatic contact shadows."""
        return Paint(self.name, self.fn, self.decos, self.clear, self.glow, False, self.material)


def _noise(rnd, w, h, sx, sy):
    """Smooth value noise from minus one to one. The cell size sets how long the clusters are."""
    gw, gh = int(w / sx) + 3, int(h / sy) + 3
    grid = np.array([[rnd.uniform(-1, 1) for _ in range(gw)] for _ in range(gh)])
    x = (np.arange(w) + 0.5) / sx + rnd.random()
    y = (np.arange(h) + 0.5) / sy + rnd.random()
    x0, y0 = np.floor(x).astype(int), np.floor(y).astype(int)
    fx, fy = x - x0, y - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b = grid[np.ix_(y0, x0)], grid[np.ix_(y0, x0 + 1)]
    c, d = grid[np.ix_(y0 + 1, x0)], grid[np.ix_(y0 + 1, x0 + 1)]
    return (a * (1 - fx) + b * fx) * (1 - fy[:, None]) + (c * (1 - fx) + d * fx) * fy[:, None]


class Material:
    """One substance with a ramp from dark to light. Calling it paints a flat plate."""

    clear = False
    glow = False
    ao = True

    def __init__(self, name, shades, mid=4, grain='h', streak=0.85, slope=0.9, sheen=0.0, bevel=2, length=5.0):
        self.name = name
        self.ramp = register(shades)
        self.mid, self.grain, self.streak, self.slope, self.sheen, self.bevel, self.length = mid, grain, streak, slope, sheen, bevel, length

    def shade(self, offset=0):
        return self.ramp[max(0, min(len(self.ramp) - 1, self.mid + offset))]

    def canvas(self, ix):
        h, w = ix.shape
        out = Canvas(w, h)
        table = np.array([(*hex_rgb(c), 255) for c in self.ramp], dtype=np.uint8)
        out.px[:] = table[np.clip(ix, 0, len(self.ramp) - 1)]
        out.px[ix <= EMPTY] = 0
        return out

    def _body(self, w, h, rnd, mid, grain=None, streak=None, slope=None, sheen=None):
        grain = grain or self.grain
        streak = self.streak if streak is None else streak
        slope = self.slope if slope is None else slope
        sheen = self.sheen if sheen is None else sheen
        yy, xx = np.mgrid[0:h, 0:w]
        value = np.full((h, w), float(mid))
        small = min(w, h)
        streak *= 0.55 if small <= 4 else (0.72 if small <= 6 else 1.0)
        if grain == 'v':
            value += streak * _noise(rnd, w, h, 1.3, self.length)
        elif grain == 'h':
            value += streak * _noise(rnd, w, h, self.length, 1.3)
        else:
            value += streak * _noise(rnd, w, h, 2.6, 2.6)
        if min(w, h) >= 5:
            value += slope * (0.5 - (0.35 * (xx + 0.5) / w + 0.65 * (yy + 0.5) / h))
        if sheen and min(w, h) >= 6:
            start = rnd.randrange(0, 5) + (w + h) * 0.28
            d = xx + yy * 1.0
            value += sheen * ((d >= start) & (d < start + 3)) + sheen * ((d >= start + 5) & (d < start + 6))
        return np.floor(value + 0.5).astype(int)

    def _bevel(self, ix, rnd, edges, mid, power=None):
        h, w = ix.shape
        power = self.bevel if power is None else power
        if power <= 0:
            return ix
        wear = lambda n: (_noise(rnd, n, 1, 2.6, 1)[0] > 0.45).astype(int)
        top, left, bottom, right = wear(w), wear(h), wear(w), wear(h)
        if h >= 2:
            if h >= 3:
                ix[-1, :] = np.where(edges.b, mid - power + bottom, ix[-1, :])
            ix[0, :] = np.where(edges.t, mid + power - top, ix[0, :])
            if h == 2:
                ix[-1, :] = np.where(edges.b, mid - 1, ix[-1, :])
        if w >= 2:
            if w >= 3:
                ix[:, -1] = np.where(edges.r, np.minimum(ix[:, -1], mid - power + right), ix[:, -1])
                if h >= 3 and edges.t[-1] and edges.r[0]:
                    ix[0, -1] = mid
            keep = np.ones(h, dtype=bool)
            if h >= 3 and edges.b[0]:
                keep[-1] = False
                if edges.l[-1]:
                    ix[-1, 0] = mid - 1
            ix[:, 0] = np.where(edges.l & keep, np.maximum(ix[:, 0], mid + power - left - (1 if w <= 3 else 0)), ix[:, 0])
            if w == 2:
                ix[:, -1] = np.where(edges.r, np.minimum(ix[:, -1], mid - 1), ix[:, -1])
        if h >= 4 and w >= 4 and edges.t[0] and edges.l[0]:
            ix[0, 0] = mid + power + 1
        return ix

    def __call__(self, w, h, seed=0, edges=None):
        return self.plate()(w, h, seed, edges)

    def __add__(self, deco):
        return self.plate() + deco

    def flat(self):
        return self.plate().flat()

    def _paint(self, kind, fn):
        return Paint(self.name + kind, fn, material=self)

    def plate(self, tone=0, grain=None, bevel=None, streak=None, sheen=None):
        """Brushed plate with a one pixel bevel. Tone moves the whole plate along the ramp."""
        mid = self.mid + tone

        def fn(w, h, rnd, edges):
            ix = self._body(w, h, rnd, mid, grain, streak, None, sheen)
            return self.canvas(self._bevel(ix, rnd, edges, mid, bevel))
        return self._paint('plate%s%s%s%s%s' % (tone, grain, bevel, streak, sheen), fn)

    def panel(self, border=2, tone=-1, fill=None, grain=None):
        """Raised border around a sunken field, like the casings of Create. Fill can be another material."""
        inner = fill or self

        def fn(w, h, rnd, edges):
            ix = self._body(w, h, rnd, self.mid)
            out = self.canvas(self._bevel(ix, rnd, edges, self.mid))
            iw, ih = w - border * 2, h - border * 2
            if iw < 2 or ih < 2:
                return out
            mid = inner.mid + tone
            field = inner._body(iw, ih, rnd, mid, grain, None, 0.4)
            field[0, :] = mid - 2
            field[:, 0] = np.minimum(field[:, 0], mid - 1)
            out.paste(inner.canvas(field), border, border)
            if border >= 2:
                a, b = border - 1, border
                for x in range(a, w - a):
                    out.set(x, a, self.shade(-1))
                    out.set(x, h - b, self.shade(2 if x < w * 0.6 else 1))
                for y in range(a, h - a):
                    out.set(a, y, self.shade(-1))
                    out.set(w - b, y, self.shade(1))
                out.set(a, a, self.shade(-2))
                out.set(w - b, h - b, self.shade(2))
            return out
        return self._paint('panel%s%s%s%s' % (border, tone, inner.name, grain), fn)

    def round(self, axis='v', rims=1, tone=0, low=None, high=None):
        """Cylinder shading. Axis v is a standing cylinder, h is a lying one. Rims adds collars at both ends."""
        mid = self.mid + tone
        lo = mid - 2 if low is None else low
        hi = mid + 2 if high is None else high

        def fn(w, h, rnd, edges):
            across, along = (w, h) if axis == 'v' else (h, w)
            t = (np.arange(across) + 0.5) / across * 2 - 1
            light = np.cos(np.clip(np.arcsin(np.clip(t, -1, 1)) - math.asin(-0.42), -math.pi / 2, math.pi / 2))
            profile = lo + (hi - lo + 0.4) * np.clip(light, 0, 1) ** 1.9
            if across >= 4:
                profile[-1] = lo - 0.6
            if across >= 6:
                profile[0] = min(profile[0], mid - 0.8)
            field = np.repeat(profile[:, None], along, axis=1)
            field = field + (0.42 if across > 6 else 0.2) * _noise(rnd, along, across, 4.5, 1.2)
            ix = np.floor(field + 0.5).astype(int)
            start, end = (edges.t, edges.b) if axis == 'v' else (edges.l, edges.r)
            if rims and along >= 4:
                ix[:, 0] = np.where(start, ix[:, 0] + 1, ix[:, 0])
                ix[:, -1] = np.where(end, ix[:, -1] - 1, ix[:, -1])
                if rims >= 2 and along >= 7:
                    ix[:, 1] = np.where(start, ix[:, 1] + 1, ix[:, 1])
                    ix[:, 2] = np.where(start, ix[:, 2] - 1, ix[:, 2])
                    ix[:, -2] = np.where(end, ix[:, -2] + 1, ix[:, -2])
                    ix[:, -3] = np.where(end, ix[:, -3] - 1, ix[:, -3])
            ix = np.clip(ix, 0, None)
            return self.canvas(ix.T if axis == 'v' else ix)
        return self._paint('round%s%s%s%s%s' % (axis, rims, tone, low, high), fn)

    def facet(self, rims=1, tone=0):
        """Side of an eight sided tank: calm, light on the left edge and dark on the right one. Rims adds collars at both ends."""
        mid = self.mid + tone

        def fn(w, h, rnd, edges):
            ix = self._body(w, h, rnd, mid, 'v', 0.62, 0.5, 0)
            if w >= 3:
                ix[:, 0] = mid + 1
                ix[:, -1] = mid - 1
            if h >= 3 and rims:
                ix[0] = np.where(edges.t, ix[0] + 1, ix[0])
                ix[-1] = np.where(edges.b, ix[-1] - 1, ix[-1])
            if rims >= 2 and h >= 8:
                ix[1] = np.where(edges.t, ix[1] + 1, ix[1])
                ix[2] = np.where(edges.t, ix[2] - 2, ix[2])
                ix[-2] = np.where(edges.b, ix[-2] + 1, ix[-2])
                ix[-3] = np.where(edges.b, ix[-3] - 1, ix[-3])
            return self.canvas(np.clip(ix, 0, None))
        return self._paint('facet%s%s' % (rims, tone), fn)

    def cap(self, rings=2, tone=0):
        """Concentric steps for the end of a round or square body."""
        mid = self.mid + tone

        def fn(w, h, rnd, edges):
            ix = self._body(w, h, rnd, mid, None, None, 0.5)
            ix = self._bevel(ix, rnd, edges, mid)
            for ring in range(1, rings + 1):
                a = ring * 2 - 1
                if min(w, h) - a * 2 < 3:
                    break
                ix[a, a:w - a] = mid - 1
                ix[a:h - a, a] = mid - 1
                ix[h - 1 - a, a:w - a] = mid + 1
                ix[a:h - a, w - 1 - a] = mid + 1
                ix[a, a], ix[h - 1 - a, w - 1 - a] = mid - 2, mid + 2
            return self.canvas(ix)
        return self._paint('cap%s%s' % (rings, tone), fn)

    def lathe(self, rings=2, tone=0, step=2):
        """Turned round face with concentric grooves, for discs and end caps. Use it with rounded or Part.disc."""
        mid = self.mid + tone

        def fn(w, h, rnd, edges):
            ix = self._body(w, h, rnd, mid, 'd', 0.35, 0.5, 0)
            r = min(w, h) / 2
            for y in range(h):
                for x in range(w):
                    dx, dy = abs(x + 0.5 - w / 2), abs(y + 0.5 - h / 2)
                    d = int(r - max(dx, dy, (dx + dy) * 0.7072) + 0.35)
                    light = 1 if (x + 0.5 - w / 2) + (y + 0.5 - h / 2) < -0.4 else -1
                    if d <= 0:
                        ix[y, x] = mid + (1 if light > 0 else -2)
                    elif d % step == 0 and d // step <= rings and r - d > 0.8:
                        ix[y, x] = mid - light
            return self.canvas(np.clip(ix, 0, None))
        return self._paint('lathe%s%s%s' % (rings, tone, step), fn)

    def lid(self, rim=1, groove=1, tone=0):
        """Slab of an eight sided cap. The light rim is at the upper and lower end, a groove follows inside."""
        mid = self.mid + tone

        def fn(w, h, rnd, edges):
            ix = self._body(w, h, rnd, mid, None, None, 0.3, 0)
            for end, row, step in ((edges.t, 0, 1), (edges.b, h - 1, -1)):
                if h < 3:
                    break
                for k in range(rim):
                    ix[row + k * step] = np.where(end, mid + 1, ix[row + k * step])
                for k in range(groove):
                    if h > (rim + groove) * 2:
                        ix[row + (rim + k) * step] = np.where(end, mid - 1, ix[row + (rim + k) * step])
            return self.canvas(np.clip(ix, 0, None))
        return self._paint('lid%s%s%s' % (rim, groove, tone), fn)

    def lip(self, tone=0):
        """End face of a hollow wall, light on the outer side and darker toward the opening."""
        mid = self.mid + tone

        def fn(w, h, rnd, edges):
            rows = {1: [1], 2: [2, -1], 3: [2, 0, -2]}.get(h) or [2] + [0] * (h - 3) + [-1, -2]
            worn = _noise(rnd, w, h, 2.6, 1) > 0.5
            return self.canvas(np.clip(mid + np.array(rows)[:, None] - worn, 0, None))
        return self._paint('lip%s' % tone, fn)

    def mouth(self, wall=2, inside=None):
        """Open end of a pipe: a bevelled flange with a dark hole in the middle."""
        dark = inside or VOID

        def fn(w, h, rnd, edges):
            ix = self._bevel(self._body(w, h, rnd, self.mid, None, 0.5, 0.6, 0), rnd, edges, self.mid)
            out = self.canvas(ix)
            for y in range(h):
                for x in range(w):
                    ring = min(x, y, w - 1 - x, h - 1 - y) - wall
                    corner = min(x, w - 1 - x) + min(y, h - 1 - y) - wall * 2
                    if ring < 0 or corner <= 0 and w - wall * 2 >= 4:
                        continue
                    upper = x + y < w - 1
                    if ring == 0 or corner == 1 and w - wall * 2 >= 5:
                        out.set(x, y, self.shade(-3 if upper else -1))
                    else:
                        out.set(x, y, dark[min(len(dark) - 1, 0 if upper else 1)])
            return out
        return self._paint('mouth%s%s' % (wall, inside), fn)

    def dark(self, tone=-3):
        """Unlit inner wall without bevel."""
        mid = max(0, self.mid + tone)

        def fn(w, h, rnd, edges):
            ix = self._body(w, h, rnd, mid, None, 0.6, 1.2)
            return self.canvas(np.clip(ix, 0, None))
        return self._paint('dark%s' % tone, fn)


steel = Material('steel', ['#27303c', '#434f5c', '#66737f', '#8593a0', '#a2afb8', '#bfcacf', '#dbe4e4', '#f5faf4'], 4, 'h', 0.80, 1.0, 0.7)
dark_steel = Material('dark_steel', ['#17181f', '#262832', '#373a47', '#494e5c', '#5c6370', '#747d89', '#939da6', '#bcc6ca'], 4, 'h', 0.72, 0.9, 0.5)
titanium = Material('titanium', ['#2a2a42', '#414361', '#5c607e', '#777d99', '#9298b0', '#aeb3c5', '#cccfd9', '#eeeeec'], 4, 'v', 0.70, 0.9, 0.6)
brass = Material('brass', ['#46202a', '#6c3730', '#955b38', '#ba8144', '#d8a551', '#eec463', '#fbde82', '#fff3bd'], 4, 'd', 0.75, 1.0, 0.9)
copper = Material('copper', ['#3b1527', '#61232d', '#8a3a34', '#ab513f', '#c6684d', '#db8061', '#ec9d7b', '#fac3a0'], 4, 'd', 0.75, 1.0, 0.8)
andesite = Material('andesite', ['#2b3532', '#414d49', '#5b6963', '#75847d', '#8d9c94', '#a5b2a9', '#bfcac0', '#dde4d8'], 4, 'v', 0.95, 0.7, 0.0)
lead = Material('lead', ['#24242f', '#363744', '#4a4c5a', '#5b5f6d', '#6d7280', '#818793', '#989ea7', '#b5bbbf'], 4, 'd', 0.85, 0.7, 0.0)
graphite = Material('graphite', ['#141419', '#1e1f26', '#2a2b33', '#363841', '#444650', '#565963', '#6e727a', '#8f9396'], 4, 'v', 0.85, 0.7, 0.5)
ceramic = Material('ceramic', ['#424a5f', '#69748c', '#929eb2', '#b6c0cd', '#d1d8de', '#e6eaea', '#f6f7f2', '#ffffff'], 5, 'd', 0.55, 0.9, 0.0)
rubber = Material('rubber', ['#121116', '#1a1a21', '#23232c', '#2c2d37', '#373944', '#464954', '#5b5f69', '#7a7f86'], 4, 'd', 0.50, 0.6, 0.0, 1)
wood = Material('wood', ['#2c1a1a', '#432a20', '#583a27', '#6d4a2e', '#805a37', '#957045', '#ae8a5a', '#c9a979'], 4, 'h', 1.05, 0.6, 0.0, 1, 6.0)
gold = Material('gold', ['#5c2a22', '#8f4d1d', '#c27a1c', '#e3a328', '#f7c53b', '#ffe062', '#fff29b', '#fffcdc'], 4, 'd', 0.6, 1.0, 1.0)
iron = Material('iron', ['#2b2b32', '#434349', '#5f5f63', '#7a7a7c', '#949494', '#afafac', '#cbcbc6', '#e9e9e2'], 4, 'h', 0.85, 0.9, 0.5)

METALS = (steel, dark_steel, titanium, brass, copper, andesite, lead, graphite, ceramic, rubber, wood, gold, iron)
VOID = register(['#08070b', '#110e15', '#1b1720', '#27222c', '#36303b'])
PAPER = register(['#6d5f58', '#a08f7d', '#cfc0a2', '#ece0c2', '#fbf5e2'])
RED = register(['#3f0d1b', '#74151f', '#b32426', '#df4431', '#ff8a5c'])
YELLOW = register(['#6b3d16', '#a8661a', '#e0a021', '#fbcf3a', '#fff08c'])
BLACK = register(['#121116', '#1d1c23', '#2a2932', '#3b3a45', '#55545f'])

GLOW = {
    'cyan': register(['#0b3f63', '#11709a', '#1eaed2', '#58e2f0', '#b4fbfb', '#f2ffff']),
    'orange': register(['#5c1710', '#a5300f', '#e4610f', '#ff9c2a', '#ffd46b', '#fff6cf']),
    'green': register(['#0f3a1c', '#1d6f22', '#43b52c', '#8fe645', '#cbfb8a', '#f7ffe0']),
    'blue': register(['#101a5e', '#1b3cb4', '#2b74f0', '#5fb0ff', '#aee0ff', '#f1fbff']),
    'magenta': register(['#3f0d57', '#821c96', '#cf34c4', '#f971df', '#ffb6ef', '#fff0fc']),
    'red': register(['#470a14', '#8c1118', '#d62a22', '#ff5e41', '#ffa584', '#fff0e4']),
    'yellow': register(['#5d3a0c', '#a56c10', '#e5a91a', '#ffd93f', '#fff19a', '#fffde6']),
    'white': register(['#5a6a80', '#8fa3b8', '#c2d3e0', '#e4f0f6', '#f7fdff', '#ffffff']),
    'violet': register(['#241058', '#4a2499', '#7a48dc', '#a983ff', '#d6c2ff', '#f8f3ff']),
}
OFF = register(['#17191f', '#22262d', '#303640', '#434b57', '#5e6875', '#84909d'])
GLASS = register(['#3f6f86', '#6fa3b5', '#9ccbd6', '#c4e6ea', '#e6f8f8', '#ffffff'])


def _ring(x, y, w, h):
    return min(x, y, w - 1 - x, h - 1 - y)


def glow(color='cyan', style='solid', power=0):
    """Emissive surface. Styles: solid for lamps, core for a bright center, plasma for wavy bands, heat for glowing embers."""
    shades = GLOW[color]
    top = len(shades) - 1

    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        yy, xx = np.mgrid[0:h, 0:w]
        if style == 'solid':
            ring = np.minimum(np.minimum(xx, w - 1 - xx), np.minimum(yy, h - 1 - yy))
            ix = np.where(ring == 0, 2, 3) + (_noise(rnd, w, h, 4, 2) > 0.35)
            if min(w, h) >= 3:
                ix[ring >= 1] += 1
            if min(w, h) == 1:
                ix[:] = 3
        elif style == 'core':
            dx, dy = (xx + 0.5 - w / 2) / (w / 2), (yy + 0.5 - h / 2) / (h / 2)
            d = np.maximum(np.abs(dx), np.abs(dy)) if min(w, h) < 5 else np.sqrt(dx * dx + dy * dy) / 1.1
            ix = np.floor(np.clip(5.6 - d * 4.6, 0, 5)).astype(int)
        elif style == 'plasma':
            n = _noise(rnd, w, h, 4.2, 2.0) + 0.6 * _noise(rnd, w, h, 2.4, 1.4)
            band = np.cos((yy + 0.5 - h / 2) / max(h, 1) * math.pi)
            ix = np.floor(np.clip(1.3 + band * 2.6 + n * 1.3, 0, 5)).astype(int)
        else:
            n = _noise(rnd, w, h, 3.2, 2.6)
            ix = np.floor(np.clip(2.4 + n * 2.6, 0, 5)).astype(int)
        ix = np.clip(ix + power, 0, top)
        for y in range(h):
            for x in range(w):
                out.set(x, y, shades[int(ix[y, x])])
        return out
    return Paint('glow%s%s%s' % (color, style, power), fn, glow=True, ao=False)


def lamp_off():
    """The same shape as a lamp that is not lit."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h, OFF[2])
        out.hline(0, 0, w, OFF[1])
        if min(w, h) >= 3:
            out.set(1, 1, OFF[5])
            out.hline(0, h - 1, w, OFF[3])
        return out
    return Paint('lampoff', fn, ao=False)


def glass(tint=None, alpha=30, rim=True, streaks=True, cutout=False, flat=False):
    """Clear glass with a light rim and diagonal glints. Use flat for horizontal panes and cutout for the style of Create's tank windows.

    Rim can be False, or 'post' for a soft light on the left edge only, made for the facets of a round dome.
    """
    shades = GLASS if tint is None else register([mix(c, tint, 0.45) for c in GLASS])

    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        if not cutout:
            out.rect(0, 0, w, h, shades[2], alpha)
        full = lambda a: 255 if cutout else a
        if streaks and flat and min(w, h) >= 5:
            for i in range(max(2, w // 2 - 1)):
                out.set(2 + i, 2, shades[5], full(170))
            for i in range(max(1, h // 3)):
                out.set(2, 3 + i, shades[5 if i < 2 else 4], full(150))
            out.set(w - 3, h - 3, shades[4], full(120))
            out.set(w - 4, h - 3, shades[4], full(120))
        elif streaks and min(w, h) >= 3:
            small = min(w, h) < 7
            first = (w + h) // 4 + rnd.randrange(0, 2)
            for offset, strength in ((0, 150),) if small else ((0, 215), (1, 180), (3, 115)):
                for y in range(h):
                    x = first + offset - y
                    if 0 <= x < w and y < h * 0.62:
                        out.set(x, y, shades[5 if offset == 0 else 4], full(strength))
            if not small:
                x, y = w - 3, h - 3
                out.set(x, y, shades[4], full(150))
                out.set(x - 1, y + 1, shades[4], full(110))
        if rim == 'post':
            for y in range(h):
                out.set(0, y, shades[4], full(120))
        elif rim:
            for x in range(w):
                if edges.t[x]:
                    out.set(x, 0, shades[5 if x < w * 0.55 else 4], full(225))
                if edges.b[x] and h > 1:
                    out.set(x, h - 1, shades[1], full(170))
            for y in range(h):
                if edges.l[y] and not (y == h - 1 and edges.b[0]):
                    out.set(0, y, shades[5 if y < h * 0.55 else 4], full(225))
                if edges.r[y] and w > 1 and not (y == 0 and edges.t[-1]):
                    out.set(w - 1, y, shades[1], full(170))
        return out
    return Paint('glass%s%s%s%s%s%s' % (tint, alpha, rim, streaks, cutout, flat), fn, clear=True, ao=False)


def glass_lid(alpha=78, rim=215):
    """Round closed top of a dome, with a light rim and a curved highlight. Use it with Part.disc."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h, GLASS[3])
        out.px[..., 3] = alpha
        inner = lambda x, y: 0 <= x < w and 0 <= y < h and inside_octagon(x, y, w, h)
        ring = lambda x, y, k: inner(x, y) and not all(inner(x + dx, y + dy) for dx, dy in ((k, 0), (-k, 0), (0, k), (0, -k)))
        for y in range(h):
            for x in range(w):
                lit = x + y < (w + h) / 2 - 1
                if ring(x, y, 1):
                    out.set(x, y, GLASS[5 if lit else 4], rim if lit else rim - 45)
                elif w >= 8 and not ring(x, y, 2) and ring(x, y, 3) and (x + 0.5 < w * 0.5 and y + 0.5 < h * 0.62 or x + 0.5 < w * 0.62 and y + 0.5 < h * 0.5) and lit:
                    out.set(x, y, GLASS[5], 200)
        return out
    return Paint('glasslid%s%s' % (alpha, rim), fn, clear=True, ao=False)


def glass_edge(alpha=190):
    """Cut edge of thick glass, for the top of glass walls."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h, GLASS[3])
        for x in range(w):
            out.set(x, 0, GLASS[5 if (x + 1) % 4 else 4])
        out.px[..., 3] = alpha
        return out
    return Paint('glassedge%s' % alpha, fn, clear=True, ao=False)


def liquid(color, alpha=255):
    """Coloured contents for tubes and tanks with a light surface line."""
    shades = register(ramp(color, 6, mid=3, contrast=0.8))

    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        body = np.floor(3.2 + 0.7 * _noise(rnd, w, h, 2.5, 3) - 0.9 * (np.arange(h)[:, None] / max(1, h)) + 0.5).astype(int)
        for y in range(h):
            for x in range(w):
                i = 5 if y == 0 and h > 2 else int(body[y, x]) + (1 if x == 0 and w > 1 else 0) - (1 if x == w - 1 and w > 2 else 0)
                out.set(x, y, shades[max(0, min(5, i))], alpha)
        return out
    return Paint('liquid%s%s' % (color, alpha), fn, clear=alpha < 255)


def bricks(color='#b98a63', mortar='#6f5648', size=(6, 3)):
    """Refractory bricks with a running bond."""
    shades = register(ramp(color, 7, mid=4, contrast=0.72, cool=30))
    joints = register(ramp(mortar, 5, mid=2, contrast=0.6))
    bw, bh = size

    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        salt = rnd.random()
        for y in range(h):
            row = y // bh
            offset = (row % 2) * (bw // 2)
            for x in range(w):
                if y % bh == bh - 1:
                    out.set(x, y, joints[1])
                    continue
                cx = (x + offset) % bw
                if cx == bw - 1:
                    out.set(x, y, joints[1])
                    continue
                tone = random.Random(_seed(salt, row, (x + offset) // bw)).choice((-1, 0, 0, 1))
                i = 4 + tone + (1 if y % bh == 0 else 0) - (1 if cx == bw - 2 else 0)
                out.set(x, y, shades[max(0, min(6, i))])
        for x in range(w):
            if edges.b[x]:
                shift(out, x, h - 1, -1)
        return out
    return Paint('bricks%s%s%s' % (color, mortar, size), fn)


def screen(color='green', content='wave'):
    """Dark display with a glowing picture: wave, bars, text, grid, spectrum or off."""
    shades = GLOW[color]

    def fn(w, h, rnd, edges):
        back = mix(shades[0], '#05070a', 0.62)
        line = mix(shades[0], '#05070a', 0.35)
        out = Canvas(w, h, back)
        for y in range(1, h, 2):
            out.hline(0, y, w, line)
        if content == 'wave' and h >= 4:
            swing = (h - 3) / 2
            level = lambda x: int(round((h - 1) / 2 + swing * math.sin((x + 0.5) * math.pi / 4)))
            for x in range(1, w - 1):
                y, last = level(x), level(x - 1) if x > 1 else level(x)
                for yy in range(min(y, last), max(y, last) + 1):
                    out.set(x, yy, shades[4 if yy == y else 3])
        elif content == 'bars':
            for x in range(1, w - 1, 2):
                tall = rnd.randrange(1, max(2, h - 1))
                for y in range(h - 1 - tall, h - 1):
                    out.set(x, y, shades[4 if y == h - 1 - tall else 3])
        elif content == 'text':
            for y in range(1, h - 1, 2):
                x = 1
                while x < w - 1:
                    run = rnd.randrange(1, 4)
                    for xx in range(x, min(w - 1, x + run)):
                        out.set(xx, y, shades[3])
                    x += run + 1
        elif content == 'grid':
            for x in range(1, w - 1, 3):
                for y in range(1, h - 1, 3):
                    out.set(x, y, shades[4 if rnd.random() < 0.4 else 2])
        elif content == 'spectrum':
            for x in range(1, w - 1):
                if rnd.random() < 0.55:
                    out.vline(x, 1, h - 2, rnd.choice(['#e0483a', '#f0a030', '#f6e04a', '#53c84a', '#3a8cf0', '#8a4ae0']))
        if min(w, h) >= 4:
            out.set(1, 1, mix(shades[0], '#ffffff', 0.35))
        return out
    return Paint('screen%s%s' % (color, content), fn, glow=content != 'off', ao=False)


def inside_octagon(x, y, w, h):
    """True for pixels that belong to a round shape of this size."""
    cut = min(w, h) * (1 - 1 / math.sqrt(2))
    near = min(x + 0.5, w - x - 0.5) + min(y + 0.5, h - y - 0.5)
    return near >= cut + 0.001


def rounded(paint, rim=0):
    """Cuts the corners off, so a flat face looks like a round disc. Rim adds a light and dark border by that many shades."""
    paint = paint.plate() if isinstance(paint, Material) else paint

    def fn(w, h, rnd, edges):
        out = paint(w, h, rnd.randrange(9999), Edges(w, h, ''))
        inner = lambda x, y: 0 <= x < w and 0 <= y < h and inside_octagon(x, y, w, h)
        for y in range(h):
            for x in range(w):
                if not inner(x, y):
                    continue
                if rim and not all(inner(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    shift(out, x, y, rim if x + y < (w + h) / 2 - 0.6 else -rim)
        for y in range(h):
            for x in range(w):
                if not inner(x, y):
                    out.px[y, x] = 0
        return out
    return Paint('round' + paint.name + str(rim), fn, paint.decos and (), paint.clear, paint.glow, paint.ao, paint.material)


def void():
    """Black opening."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h, VOID[0])
        for x in range(w):
            out.set(x, h - 1, VOID[1])
        return out
    return Paint('void', fn, ao=False)


def windings(color='#c8703f', axis='v', gap=0):
    """Tight copper wire. Axis v means the wires run left to right around a standing core."""
    shades = register(ramp(color, 7, mid=4, contrast=0.95, cool=34, warm=20))

    def fn(w, h, rnd, edges):
        across, along = (w, h) if axis == 'v' else (h, w)
        out = Canvas(w, h)
        glint = max(1, int(across * 0.3))
        for i in range(along):
            step = i % (3 if gap else 2)
            for j in range(across):
                k = {0: 5, 1: 2, 2: 0}[step]
                if step == 0 and j in (glint, glint + 1):
                    k = 6
                if step == 0 and (j == across - 1 or j >= across * 0.8):
                    k = 4
                if across >= 4 and j == across - 1:
                    k -= 1
                x, y = (j, i) if axis == 'v' else (i, j)
                out.set(x, y, shades[max(0, k)])
        return out
    return Paint('windings%s%s%s' % (color, axis, gap), fn)


def fins(material=None, axis='h', pitch=2):
    """Cooling fins as light and dark lines."""
    material = material or steel

    def fn(w, h, rnd, edges):
        ix = np.full((h, w), material.mid)
        yy, xx = np.mgrid[0:h, 0:w]
        phase = (yy if axis == 'h' else xx) % pitch
        ix = np.where(phase == 0, material.mid + 2, np.where(phase == pitch - 1, material.mid - 3, material.mid))
        ix = ix + (_noise(rnd, w, h, 5, 5) > 0.5) * (phase == 0) - ((xx if axis == 'h' else yy) == (w if axis == 'h' else h) - 1)
        return material.canvas(np.clip(ix, 0, None))
    return Paint('fins%s%s%s' % (material.name, axis, pitch), fn)


class Deco:
    """Something that is drawn on top of a paint. None as position means centered, negative counts from the far side."""

    def __init__(self, fn, w=0, h=0, x=0, y=0):
        self.fn, self.w, self.h, self.x, self.y = fn, w, h, x, y

    def __call__(self, canvas, rnd):
        self.fn(canvas, rnd, place(self.x, self.w, canvas.w), place(self.y, self.h, canvas.h))


def place(at, size, room):
    if at is None:
        return (room - size) // 2
    return room - size + at + 1 if at < 0 else at


def _art(rows, colors, x, y):
    return Deco(lambda c, rnd, px, py: c.stamp(rows, px, py, colors), len(rows[0]), len(rows), x, y)


def rivet(x, y):
    """One pixel rivet with a shadow, shades are taken from the plate below."""
    def fn(c, rnd, px, py):
        shift(c, px, py, 2)
        shift(c, px, py + 1, -2)
    return Deco(fn, 1, 1, x, y)


def bolt(x, y, material=None):
    """Two by two bolt head with a shadow below."""
    def fn(c, rnd, px, py):
        if material:
            c.rect(px, py, 2, 2, material.shade(0))
        for dx, dy, s in ((0, 0, 3), (1, 0, 1), (0, 1, 1), (1, 1, -1)):
            shift(c, px + dx, py + dy, s)
        shift(c, px, py + 2, -1)
        shift(c, px + 1, py + 2, -2)
    return Deco(fn, 2, 2, x, y)


def rivets(inset=1, spacing=0, size=1, material=None, sides='tb'):
    """Rivets in all four corners. Spacing adds more of them along the sides in between."""
    def fn(c, rnd, px, py):
        make = (lambda x, y: rivet(x, y)) if size == 1 else (lambda x, y: bolt(x, y, material))
        far_x, far_y = c.w - inset - size, c.h - inset - size
        if far_x < inset or far_y < inset:
            return
        spots = {(inset, inset), (far_x, inset), (inset, far_y), (far_x, far_y)}
        if spacing:
            nx, ny = max(1, round((far_x - inset) / spacing)), max(1, round((far_y - inset) / spacing))
            if 't' in sides or 'b' in sides:
                for i in range(nx + 1):
                    x = round(inset + (far_x - inset) * i / nx)
                    spots |= {(x, inset)} if 't' in sides else set()
                    spots |= {(x, far_y)} if 'b' in sides else set()
            if 'l' in sides or 'r' in sides:
                for i in range(ny + 1):
                    y = round(inset + (far_y - inset) * i / ny)
                    spots |= {(inset, y)} if 'l' in sides else set()
                    spots |= {(far_x, y)} if 'r' in sides else set()
        for x, y in sorted(spots):
            make(x, y)(c, rnd)
    return Deco(fn)


def seam(at, axis='h', start=0, end=None):
    """Panel line, dark groove with a light lip. At can be negative or None for the middle."""
    def fn(c, rnd, px, py):
        room, length = (c.h, c.w) if axis == 'h' else (c.w, c.h)
        p = place(at, 1, room)
        for i in range(start, length if end is None else end):
            if axis == 'h':
                shift(c, i, p, -3)
                shift(c, i, p + 1, 1)
            else:
                shift(c, p, i, -3)
                shift(c, p + 1, i, 1)
    return Deco(fn)


def frame(x, y, w, h, material, sunken=True):
    """One pixel border in another material, for windows and screens."""
    def fn(c, rnd, px, py):
        ww = c.w - px * 2 if w is None else w
        hh = c.h - py * 2 if h is None else h
        for xx in range(px, px + ww):
            c.set(xx, py, material.shade(2))
            c.set(xx, py + hh - 1, material.shade(-2))
        for yy in range(py, py + hh):
            c.set(px, yy, material.shade(1 if yy < py + hh - 1 else -1))
            c.set(px + ww - 1, yy, material.shade(-1 if yy else 0))
        c.set(px, py, material.shade(3))
        c.set(px + ww - 1, py + hh - 1, material.shade(-3))
        if sunken:
            for xx in range(px, px + ww):
                shift(c, xx, py + hh, -1)
    return Deco(fn, w or 0, h or 0, x, y)


def inset(x, y, w, h, paint, border=None):
    """Paints a sunken field with any other paint, with a border material if wanted."""
    def fn(c, rnd, px, py):
        ww = c.w - px * 2 if w is None else w
        hh = c.h - py * 2 if h is None else h
        c.paste(paint(ww, hh, rnd.randrange(9999), Edges(ww, hh, '')), px, py)
        if border:
            frame(px - 1, py - 1, ww + 2, hh + 2, border, False)(c, rnd)
        else:
            for xx in range(px, px + ww):
                shift(c, xx, py - 1, -2)
                shift(c, xx, py + hh, 2)
            for yy in range(py, py + hh):
                shift(c, px - 1, yy, -1)
                shift(c, px + ww, yy, 1)
    return Deco(fn, w or 0, h or 0, x, y)


def vent(x, y, w, h, pitch=2):
    """Horizontal slots cut into the plate."""
    def fn(c, rnd, px, py):
        for i in range(0, h, pitch):
            for xx in range(px, px + w):
                c.set(xx, py + i, VOID[1 if xx > px else 0])
                shift(c, xx, py + i + 1, 2 if xx < px + w - 1 else 1)
            shift(c, px + w, py + i, 1)
    return Deco(fn, w, h, x, y)


def louvre(x, y, w, h):
    """Angled blades with three shades per blade."""
    def fn(c, rnd, px, py):
        for yy in range(h):
            k = yy % 3
            for xx in range(px, px + w):
                if k == 0:
                    shift(c, xx, py + yy, 1)
                elif k == 1:
                    shift(c, xx, py + yy, -1)
                else:
                    c.set(xx, py + yy, VOID[1])
        for yy in range(h):
            shift(c, px - 1, py + yy, -1)
            shift(c, px + w, py + yy, 1)
    return Deco(fn, w, h, x, y)


def grille(x, y, w, h):
    """Perforated sheet, a hole on every second pixel."""
    def fn(c, rnd, px, py):
        for yy in range(h):
            for xx in range(w):
                if (xx + yy) % 2 == 0:
                    c.set(px + xx, py + yy, VOID[1])
                else:
                    shift(c, px + xx, py + yy, -1 if yy % 2 else 0)
    return Deco(fn, w, h, x, y)


GAUGES = {
    5: ['.abb.', 'awwkb', 'awkwc', 'bwwwc', '.bcc.'],
    6: ['.aabb.', 'awwwkb', 'awwkwb', 'awkwwc', 'bvvvvc', '.bbcc.'],
    7: ['..aab..', '.awwwb.', 'awwwwkb', 'awwwkwc', 'bwwkwwc', '.bvvvc.', '..bcc..'],
    8: ['..aaab..', '.awwwwb.', 'awwwwkwb', 'awwwkwwb', 'awwkwwwc', 'bvwwwwvc', '.bvvvvc.', '..bccc..'],
}


def gauge(x, y, size=6, needle=None, rim=None):
    """Round dial with a needle. Sizes 5 to 8. Needle is the angle in degrees, 0 points up."""
    rim = rim or brass
    rows = GAUGES[size]

    def fn(c, rnd, px, py):
        colors = {'a': rim.shade(3), 'b': rim.shade(0), 'c': rim.shade(-2), 'w': PAPER[4], 'v': PAPER[2], 'k': PAPER[4] if needle is not None else RED[2]}
        c.stamp(rows, px, py, colors)
        if needle is not None:
            cx, cy = px + size / 2, py + size / 2 + (0.5 if size > 5 else 0)
            for i in range(int(size * 0.5)):
                r = i * 0.9
                x1, y1 = cx + math.sin(math.radians(needle)) * r, cy - math.cos(math.radians(needle)) * r
                ax, ay = int(x1 - px), int(y1 - py)
                if 0 < ay < size - 1 and rows[ay][min(size - 1, ax)] in 'wvk':
                    c.set(int(x1), int(y1), RED[2] if i else BLACK[1])
        if size >= 6:
            c.set(px + size // 2 - 1, py + 1, PAPER[1])
        for xx in range(px + 1, px + size - 1):
            shift(c, xx, py + size, -2)
    return Deco(fn, size, size, x, y)


def led(x, y, color='green', size=1, lit=True):
    """Small indicator in a dark socket. Use an emissive box when it should light up the dark."""
    def fn(c, rnd, px, py):
        shades = GLOW[color] if lit else OFF
        for xx in range(px - 1, px + size + 1):
            shift(c, xx, py - 1, -2)
        for yy in range(size):
            for xx in range(size):
                c.set(px + xx, py + yy, shades[4 if xx + yy == 0 else 3])
        for xx in range(size):
            shift(c, px + xx, py + size, 1)
    return Deco(fn, size, size, x, y)


def lamps(color='green', gap=0, dim=()):
    """Row of lamps for a small emissive decal. Gap leaves dark pixels between them, dim lists lamps that are off."""
    shades = GLOW[color]

    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        along = max(w, h)
        for i in range(along):
            off = gap and i % (gap + 1) == gap
            k = i // (gap + 1)
            tone = OFF[0] if off else (shades[1] if k in dim else shades[4 if k % 2 == 0 else 3])
            for j in range(min(w, h)):
                x, y = (i, j) if w >= h else (j, i)
                out.set(x, y, tone)
        return out
    return Paint('lamps%s%s%s' % (color, gap, dim), fn, glow=True, ao=False)


def led_strip(x, y, length, color='cyan', axis='h', lit=None):
    """Row of lamps in a dark channel. Lit is the number of lamps that are on."""
    def fn(c, rnd, px, py):
        shades = GLOW[color]
        count = length if lit is None else lit
        for i in range(length):
            xx, yy = (px + i, py) if axis == 'h' else (px, py + i)
            on = i < count if axis == 'h' else i >= length - count
            c.set(xx, yy, shades[4 if i % 3 == 1 else 3] if on else OFF[1])
            if axis == 'h':
                shift(c, xx, yy - 1, -2)
                shift(c, xx, yy + 1, 1)
            else:
                shift(c, xx - 1, yy, -2)
                shift(c, xx + 1, yy, 1)
    return Deco(fn, length if axis == 'h' else 1, 1 if axis == 'h' else length, x, y)


SIGNS = {
    'warning': ['...3...', '..343..', '..3k3..', '.33k33.', '.33333.', '333k333', '2222222'],
    'small': ['..3..', '.3k3.', '.3k3.', '33333', '32k22'],
    'bolt': ['...3...', '..34k..', '..3k3..', '.3kkk3.', '.33k33.', '33k3333', '2222222'],
    'nuclear': ['.33333.', '3kk3kk3', '3kk3kk3', '333k333', '3333333', '33kkk32', '.2kkk2.'],
    'cold': ['...w...', '.w.w.w.', '..www..', 'wwwbwww', '..www..', '.w.w.w.', '...w...'],
    'heat': ['...r...', '..rr.r.', '.rror..', '.roorr.', 'rooyor.', 'royyor.', '.ryyr..'],
    'magnet': ['ww...ww', 'ww...ww', 'rr...rr', 'rr...rr', 'rrr.rrr', '.rrrrr.', '..rrr..'],
}


def sign(x, y, kind='warning'):
    """Warning label: warning, small, bolt, nuclear, cold, heat or magnet."""
    colors = {'k': BLACK[1], '2': YELLOW[1], '3': YELLOW[3], '4': YELLOW[4], 'b': GLASS[2], 'w': GLASS[4], 'r': RED[3], 'o': GLOW['orange'][3], 'y': GLOW['orange'][4]}
    return _art(SIGNS[kind], colors, x, y)


def hazard(x, y, w, h, pitch=4):
    """Black and yellow diagonal stripes. Use None for w to fill the whole width."""
    def fn(c, rnd, px, py):
        ww = c.w - px * 2 if w is None else w
        hh = c.h - py * 2 if h is None else h
        for yy in range(hh):
            for xx in range(ww):
                on = (xx + yy) % (pitch * 2) < pitch
                edge = 1 if yy == 0 else (-1 if yy == hh - 1 and hh > 2 else 0)
                shades = YELLOW if on else BLACK
                c.set(px + xx, py + yy, shades[(3 if on else 2) + edge])
        for k in range(max(1, ww * hh // 40)):
            xx, yy = px + rnd.randrange(ww), py + rnd.randrange(hh)
            for d in range(rnd.randrange(1, 4)):
                if xx + d < px + ww:
                    shift(c, xx + d, yy, -1)
    return Deco(fn, w or 0, h or 0, x, y)


def cable(points, color='#2b2a31', width=1):
    """Cable along a list of corner points, drawn with a light upper side and a shadow."""
    shades = register(ramp(color, 5, mid=2, contrast=0.8))

    def fn(c, rnd, px, py):
        spots = []
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            n = max(abs(x1 - x0), abs(y1 - y0), 1)
            spots += [(round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n)) for i in range(n + 1)]
        body = {(x + dx, y + dy) for x, y in spots for dx in range(width) for dy in range(width)}
        for x, y in body:
            if (x, y + 1) not in body:
                shift(c, x, y + 1, -2)
        for x, y in body:
            c.set(x, y, shades[3 if (x, y - 1) not in body else (1 if (x, y + 1) not in body and width > 1 else 2)])
    return Deco(fn)


def pipe_end(x, y, size=6, material=None, inside=None):
    """Round opening with a flange, seen from the front."""
    material = material or copper

    def fn(c, rnd, px, py):
        for yy in range(size):
            for xx in range(size):
                corner = min(xx, size - 1 - xx) + min(yy, size - 1 - yy)
                if corner == 0:
                    continue
                ring = _ring(xx, yy, size, size)
                if ring == 0:
                    c.set(px + xx, py + yy, material.shade(2 if xx + yy < size - 1 else -2))
                elif ring == 1 and size >= 6:
                    c.set(px + xx, py + yy, material.shade(-2 if xx + yy < size - 1 else 1))
                else:
                    dark = inside or VOID
                    c.set(px + xx, py + yy, dark[0 if yy < size / 2 else 1])
    return Deco(fn, size, size, x, y)


def shaft_hole(size=6):
    """Dark round hole in the middle for a Create shaft, with a lit lower lip."""
    def fn(c, rnd, px, py):
        for yy in range(-1, size + 1):
            for xx in range(-1, size + 1):
                corner = min(xx + 1, size - xx) + min(yy + 1, size - yy)
                if corner <= 0:
                    continue
                if _ring(xx + 1, yy + 1, size + 2, size + 2) == 0:
                    shift(c, px + xx, py + yy, -2 if xx + yy < size - 1 else 2)
                else:
                    c.set(px + xx, py + yy, VOID[0 if yy < size - 1 else 1])
    return Deco(fn, size, size, None, None)


def cut(size=6, x=None, y=None, round=False, lip=True):
    """Punches a see through hole into a face. The model needs something dark behind it, Part.bore does both."""
    def fn(c, rnd, px, py):
        for yy in range(-1, size + 1):
            for xx in range(-1, size + 1):
                if _ring(xx + 1, yy + 1, size + 2, size + 2) == 0:
                    if lip:
                        shift(c, px + xx, py + yy, -2 if xx + yy < size - 1 else 1)
                elif not round or inside_octagon(xx, yy, size, size):
                    if 0 <= px + xx < c.w and 0 <= py + yy < c.h:
                        c.px[py + yy, px + xx] = 0
    return Deco(fn, size, size, x, y)


def sight_glass(x, y, w, h, color, level=0.6, rim=None):
    """Upright window that shows a liquid level, framed by two end caps."""
    rim = rim or brass
    shades = register(ramp(color, 6, mid=3, contrast=0.85))

    def fn(c, rnd, px, py):
        for xx in range(w):
            t = 1 if xx == 0 else (-1 if xx == w - 1 else 0)
            c.set(px + xx, py, rim.shade(2 + min(0, t)))
            c.set(px + xx, py + h - 1, rim.shade(-1 + min(0, t)))
        top = py + 1 + round((h - 2) * (1 - level))
        for yy in range(py + 1, py + h - 1):
            for xx in range(w):
                if yy < top:
                    c.set(px + xx, yy, GLASS[2 if xx else 4])
                else:
                    k = 5 if yy == top else (4 if xx == 0 else (3 if xx < w - 1 else 2))
                    c.set(px + xx, yy, shades[k])
            shift(c, px - 1, yy, -2)
            shift(c, px + w, yy, -1)
        for xx in range(w):
            shift(c, px + xx, py + h, -2)
    return Deco(fn, w, h, x, y)


def port(x, y, sign='+', size=5):
    """Round terminal marked plus or minus. Plus is red, minus is blue."""
    shades = GLOW['red'] if sign == '+' else GLOW['blue']

    def fn(c, rnd, px, py):
        m = size // 2
        for yy in range(size):
            for xx in range(size):
                if min(xx, size - 1 - xx) + min(yy, size - 1 - yy) == 0:
                    continue
                ring = _ring(xx, yy, size, size)
                base = shades[1] if ring == 0 else shades[2]
                if ring == 0 and xx + yy < size - 1:
                    base = shades[2]
                c.set(px + xx, py + yy, base)
        for i in range(1, size - 1):
            c.set(px + i, py + m, PAPER[4])
            if sign == '+':
                c.set(px + m, py + i, PAPER[4])
        for xx in range(px + 1, px + size - 1):
            shift(c, xx, py + size, -2)
    return Deco(fn, size, size, x, y)


GLYPHS = {
    'A': ['010', '101', '111', '101', '101'], 'B': ['110', '101', '110', '101', '110'], 'C': ['011', '100', '100', '100', '011'],
    'D': ['110', '101', '101', '101', '110'], 'E': ['111', '100', '110', '100', '111'], 'F': ['111', '100', '110', '100', '100'],
    'G': ['011', '100', '101', '101', '011'], 'H': ['101', '101', '111', '101', '101'], 'I': ['1', '1', '1', '1', '1'],
    'J': ['001', '001', '001', '101', '010'], 'K': ['101', '101', '110', '101', '101'], 'L': ['100', '100', '100', '100', '111'],
    'M': ['10001', '11011', '10101', '10001', '10001'], 'N': ['1001', '1101', '1011', '1001', '1001'], 'O': ['010', '101', '101', '101', '010'],
    'P': ['110', '101', '110', '100', '100'], 'Q': ['010', '101', '101', '010', '001'], 'R': ['110', '101', '110', '101', '101'],
    'S': ['011', '100', '010', '001', '110'], 'T': ['111', '010', '010', '010', '010'], 'U': ['101', '101', '101', '101', '111'],
    'V': ['101', '101', '101', '101', '010'], 'W': ['10001', '10001', '10101', '11011', '10001'], 'X': ['101', '101', '010', '101', '101'],
    'Y': ['101', '101', '010', '010', '010'], 'Z': ['111', '001', '010', '100', '111'],
    '0': ['111', '101', '101', '101', '111'], '1': ['01', '11', '01', '01', '01'], '2': ['110', '001', '010', '100', '111'],
    '3': ['110', '001', '010', '001', '110'], '4': ['101', '101', '111', '001', '001'], '5': ['111', '100', '110', '001', '110'],
    '6': ['011', '100', '110', '101', '010'], '7': ['111', '001', '010', '010', '010'], '8': ['010', '101', '010', '101', '010'],
    '9': ['010', '101', '011', '001', '110'], '-': ['00', '00', '11', '00', '00'], '+': ['000', '010', '111', '010', '000'],
    '.': ['0', '0', '0', '0', '1'], ' ': ['0', '0', '0', '0', '0'],
}


def text_width(text):
    return sum(len(GLYPHS[ch][0]) + 1 for ch in text) - 1


def label(text, x=None, y=None, color='#1d1c23', plate=None):
    """Five pixel tall text. Plate adds a small nameplate in that material behind it."""
    text = text.upper()
    width = text_width(text)

    def fn(c, rnd, px, py):
        if plate:
            for yy in range(py - 1, py + 6):
                for xx in range(px - 1, px + width + 1):
                    edge = 2 if yy == py - 1 else (-2 if yy == py + 5 else 1)
                    c.set(xx, yy, plate.shade(edge if yy in (py - 1, py + 5) else 1))
        xx = px
        for ch in text:
            rows = GLYPHS[ch]
            for yy, row in enumerate(rows):
                for dx, bit in enumerate(row):
                    if bit == '1':
                        c.set(xx + dx, py + yy, color)
            xx += len(rows[0]) + 1
    return Deco(fn, width, 5, x, y)


def scratches(count=3, tone=1):
    """A few short light strokes for used machines."""
    def fn(c, rnd, px, py):
        for _ in range(count):
            x, y, n = rnd.randrange(1, max(2, c.w - 3)), rnd.randrange(1, max(2, c.h - 2)), rnd.randrange(2, 4)
            for i in range(n):
                shift(c, x + i, y - (i if n > 2 else 0), tone)
    return Deco(fn)


def stain(x, y, w, h, tone=-1):
    """Soft dirt below pipes and vents. The lower edge is broken into drips."""
    def fn(c, rnd, px, py):
        for xx in range(w):
            for yy in range(max(1, h - rnd.randrange(0, 3))):
                shift(c, px + xx, py + yy, tone)
    return Deco(fn, w, h, x, y)


def band(at, height=2, material=None, axis='h', bolts=0):
    """Strap in another material around a body, with bolts at a spacing."""
    material = material or brass

    def fn(c, rnd, px, py):
        room, length = (c.h, c.w) if axis == 'h' else (c.w, c.h)
        p = place(at, height, room)
        for i in range(length):
            for j in range(height):
                k = 2 if j == 0 else (-2 if j == height - 1 else 0)
                k -= 1 if i >= length * 0.75 and height > 1 else 0
                x, y = (i, p + j) if axis == 'h' else (p + j, i)
                c.set(x, y, material.shade(k))
            x, y = (i, p + height) if axis == 'h' else (p + height, i)
            shift(c, x, y, -2)
        if bolts:
            for i in range(bolts // 2, length, bolts):
                x, y = (i, p + height // 2) if axis == 'h' else (p + height // 2, i)
                c.set(x, y, material.shade(3))
                if height > 2:
                    c.set(x, y + 1, material.shade(-3))
    return Deco(fn)


def weld(at, axis='h', start=0, end=None):
    """Weld bead, alternating light and dark dots."""
    def fn(c, rnd, px, py):
        room, length = (c.h, c.w) if axis == 'h' else (c.w, c.h)
        p = place(at, 1, room)
        for i in range(start, length if end is None else end):
            x, y = (i, p) if axis == 'h' else (p, i)
            shift(c, x, y, 1 if i % 2 else -2)
    return Deco(fn)


def dot(x, y, color, alpha=255):
    return Deco(lambda c, rnd, px, py: c.set(px, py, color, alpha), 1, 1, x, y)


def art(rows, colors, x=None, y=None):
    """Your own ascii art. Dots are skipped, every other character needs a color."""
    return _art(rows, colors, x, y)
