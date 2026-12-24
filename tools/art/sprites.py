"""Item sprites in the way Minecraft builds them: flat planes, few tones, tinted outline. Rules: .claude/skills/minecraft-textures."""
import math

import numpy as np

from .core import Canvas, from_oklch, oklch

SIZE = 16
EMPTY = -1
# Outline and shadow tones as a share of the lightness of the material, light tones as steps above it.
# 0 to 2 are the outline from the dark to the lit side, 5 is the plain color, 8 a glint.
DARK = (0.46, 0.55, 0.66, 0.75, 0.86, 0.96)
LIGHT = (0.05, 0.15, 0.27)


def tones(color, contrast=1.0):
    """Nine tones of a material, shadows lean to blue or red, lights to yellow."""
    light, chroma, hue = oklch(color)
    cold = 95 < hue < 300
    result = []
    for i in range(9):
        # The outline does not follow the contrast, it would turn black.
        value = light * (1 + (DARK[i] - 1) * (contrast if i > 2 else 1)) if i < 6 else light + LIGHT[i - 6] * contrast
        if value > 0.9:
            value = 0.9 + (value - 0.9) * 0.5
        depth = (5 - i) / 5
        c, h = chroma * (1 + 0.3 * depth if depth > 0 else 1 + 0.55 * depth), hue
        if depth > 0:
            # Dark blue already looks violet, it gets no turn.
            h += (0 if 235 < hue < 300 else 8 if cold else -10) * depth
            c = min(c, max(chroma, 0.12))
            if chroma < 0.03:
                c, h = c + 0.014 * depth, 268 if chroma < 0.012 else h
        else:
            h += (-6 if cold else 6) * -depth
        result.append(from_oklch(max(0.1, min(0.985, value)), max(0, c), h))
    return result


def inside(points, x, y):
    result = False
    for i, (x1, y1) in enumerate(points):
        x0, y0 = points[i - 1]
        if (y0 > y) != (y1 > y) and x < (x1 - x0) * (y - y0) / (y1 - y0) + x0:
            result = not result
    return result


class Sprite:
    """Index picture with a tone and a material for every pixel."""

    def __init__(self):
        self.ix = np.full((SIZE, SIZE), EMPTY)
        self.mat = np.zeros((SIZE, SIZE), int)

    def set(self, x, y, tone, mat=None):
        if 0 <= x < SIZE and 0 <= y < SIZE:
            self.ix[y, x] = tone
            if mat is not None:
                self.mat[y, x] = mat

    def poly(self, points, tone, mat=0):
        for y in range(SIZE):
            for x in range(SIZE):
                if inside(points, x + 0.5, y + 0.5):
                    self.set(x, y, tone, mat)
        return self

    def line(self, a, b, tone, mat=None):
        steps = max(abs(b[0] - a[0]), abs(b[1] - a[1]), 1)
        for i in range(steps + 1):
            x, y = a[0] + (b[0] - a[0]) * i / steps, a[1] + (b[1] - a[1]) * i / steps
            self.set(int(math.floor(x + 0.5)), int(math.floor(y + 0.5)), tone, mat)
        return self

    def art(self, rows, x=0, y=0, mat=None):
        """Digits are tones, a dot leaves the pixel alone, an x clears it."""
        for dy, row in enumerate(rows):
            for dx, ch in enumerate(row):
                if ch == 'x':
                    self.set(x + dx, y + dy, EMPTY)
                elif ch != '.':
                    self.set(x + dx, y + dy, int(ch), mat)
        return self

    def outline(self, lit=2, side=1, dark=0):
        """Closes the shape with a line around it: light above and left, dark below and right."""
        solid = self.ix != EMPTY
        old = self.ix.copy()
        for y in range(SIZE):
            for x in range(SIZE):
                if solid[y, x]:
                    continue
                at = lambda dx, dy: 0 <= x + dx < SIZE and 0 <= y + dy < SIZE and solid[y + dy, x + dx]
                below, right, above, left = at(0, 1), at(1, 0), at(0, -1), at(-1, 0)
                if not (below or right or above or left):
                    continue
                score = int(below) + int(right) - int(above) - int(left)
                self.ix[y, x] = lit if score > 0 else dark if score < 0 else side
                nx, ny = next((dx, dy) for dx, dy in ((0, 1), (1, 0), (0, -1), (-1, 0)) if at(dx, dy))
                self.mat[y, x] = self.mat[y + ny, x + nx]
        return self

    def pic(self, rows, x=0, y=0):
        """Drawing with several materials: 0 to 8 are tones of the first one, a to i of the second, j to r of the third, A to I and J to R of the next."""
        for dy, row in enumerate(rows):
            for dx, ch in enumerate(row):
                if ch == '.':
                    continue
                for mat, first in enumerate('0ajAJ'):
                    if 0 <= ord(ch) - ord(first) < 9:
                        self.set(x + dx, y + dy, ord(ch) - ord(first), mat)
                        break
        return self

    def tint(self, rows, x=0, y=0, least=4):
        """Digits pick the material of pixels that are already there, the tone stays."""
        for dy, row in enumerate(rows):
            for dx, ch in enumerate(row):
                if ch != '.' and 0 <= x + dx < SIZE and 0 <= y + dy < SIZE and self.ix[y + dy, x + dx] >= least:
                    self.mat[y + dy, x + dx] = int(ch)
        return self

    def over(self, other):
        """Puts another drawing on top."""
        drawn = other.ix != EMPTY
        self.ix[drawn], self.mat[drawn] = other.ix[drawn], other.mat[drawn]
        return self

    def canvas(self, *ramps):
        c = Canvas(SIZE, SIZE)
        for y in range(SIZE):
            for x in range(SIZE):
                if self.ix[y, x] != EMPTY:
                    c.set(x, y, ramps[self.mat[y, x]][self.ix[y, x]])
        return c


def lathe(profile, start, end, tones_across=(5, 7, 7, 6, 5, 4, 3)):
    """Round body along a line. Profile maps the distance from the start to a radius. Returns the sprite and the distance of every pixel."""
    s, at = Sprite(), {}
    length = math.dist(start, end)
    ux, uy = (end[0] - start[0]) / length, (end[1] - start[1]) / length
    for y in range(SIZE):
        for x in range(SIZE):
            px, py = x + 0.5 - start[0], y + 0.5 - start[1]
            along, across = px * ux + py * uy, py * ux - px * uy
            r = profile(along) if 0 <= along <= length else 0
            if r and abs(across) <= r:
                s.set(x, y, tones_across[min(len(tones_across) - 1, int((across / r + 1) / 2 * len(tones_across)))])
                at[x, y] = along
    return s, at


def disc(cx, cy, r):
    """Flat round thing, returns the sprite and the offsets from its center."""
    s, at = Sprite(), {}
    for y in range(SIZE):
        for x in range(SIZE):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            if math.hypot(dx, dy) <= r:
                s.set(x, y, 5)
                at[x, y] = dx, dy
    return s, at


# The three basic shapes stay the same for every metal, players know them from Minecraft, Create and other mods.
INGOT = [
    '................',
    '................',
    '.........222....',
    '.......2266622..',
    '.....22666666622',
    '...2266666666881',
    '.226666666688551',
    '2886666668844540',
    '2558866884433400',
    '155558844333300.',
    '1555584433300...',
    '.1455743300.....',
    '..1456300.......',
    '...1100.........',
]
PLATE = [
    '................',
    '................',
    '................',
    '.........222....',
    '.......2266622..',
    '.....22666666622',
    '...2266666666881',
    '.226666666688400',
    '28866666688400..',
    '144886688400....',
    '.004488400......',
    '...004400.......',
    '.....00.........',
]
NUGGET = [
    '.....222........',
    '....2876122.....',
    '....28766561....',
    '....17665441....',
    '.....1655440....',
    '......154430....',
    '.......1000.....',
]
HEAP = [
    '.......22.......',
    '......2861......',
    '.....267651.....',
    '....27656541....',
    '...2765675441...',
    '..276566545431..',
    '..265756454430..',
    '..156645654340..',
    '...1545443430...',
    '....11443300....',
    '......0000......',
]
# Glowing grains of radioactive metals.
SPARKS = {
    'ingot': ((10, 4), (5, 6), (6, 6), (9, 6), (3, 10), (9, 9)),
    'plate': ((10, 5), (6, 7), (7, 7), (4, 8), (9, 7)),
    'nugget': ((7, 6), (8, 8)),
    'dust': ((8, 5), (5, 8), (9, 8), (4, 11), (7, 11), (11, 10)),
}


def sheen(s, first=-4, tones=(6, 7)):
    """Two bands of light across the top, the way polished copper has them."""
    top, light = tones
    for y in range(SIZE):
        for x in range(SIZE):
            if s.ix[y, x] == top:
                along = x - 2 * y - first
                s.ix[y, x] = light if 0 <= along < 3 or 5 <= along < 6 else 5 if 6 <= along < 9 else top
    return s


def roughen(s, spots):
    for x, y in spots:
        if s.ix[y, x] in (4, 5, 6, 7):
            s.ix[y, x] -= 1
    return s


def sparkle(s, shape, core=1):
    for x, y in SPARKS[shape]:
        if s.ix[y, x] > 2:
            s.set(x, y, 7 if s.ix[y, x] > 4 else 5, core)
    return s


def ingot(finish='plain'):
    s = Sprite().art(INGOT)
    if finish == 'polished':
        sheen(s)
    elif finish == 'rough':
        roughen(s, ((10, 3), (8, 4), (12, 4), (6, 5), (9, 5), (4, 6), (7, 6), (11, 5), (5, 7), (8, 7), (12, 9), (8, 11), (3, 10), (10, 10)))
    elif finish == 'glow':
        sparkle(s, 'ingot')
    return s


def plate(finish='plain'):
    s = Sprite().art(PLATE)
    if finish == 'polished':
        sheen(s, -6)
    elif finish == 'rough':
        roughen(s, ((10, 4), (8, 5), (12, 5), (6, 6), (10, 6), (4, 7), (8, 7), (3, 8), (6, 8), (5, 9)))
    elif finish == 'glow':
        sparkle(s, 'plate')
    return s


def nugget(finish='plain'):
    s = Sprite().art(NUGGET, 0, 4)
    return sparkle(s, 'nugget') if finish == 'glow' else s


def dust(finish='plain'):
    s = Sprite().art(HEAP, 0, 3)
    return sparkle(s, 'dust') if finish == 'glow' else s


EMPTY_TRAP = ['11122211', '11222111', '12221111', '12211112', '11111122', '11111222', '11112221', '11122211']


def ion_trap(view=EMPTY_TRAP):
    """Capsule with two copper coils. Materials: 0 steel, 1 copper, 2 the trapped atoms. The view is eight by eight pixels."""
    s = Sprite().art(['7' + '1' * 8 + '4'] * 8, 3, 4, 0)
    s.art([row.replace('.', '1') for row in view], 4, 4, 2)
    s.outline()
    for y in (2, 12):
        s.over(Sprite().art(['8776666555', '6655555444'], 3, y, 1).outline())
    return s


def lit_outline(canvas, share=0.3):
    """Makes a plain dark outline one tone lighter where the light comes from, above and on the left."""
    px = canvas.px.copy()
    solid = px[..., 3] > 127
    lit = {}
    for y in range(SIZE):
        for x in range(SIZE):
            free = lambda dx, dy: not (0 <= x + dx < SIZE and 0 <= y + dy < SIZE and solid[y + dy, x + dx])
            if free(0, 0) or not (free(-1, 0) or free(0, -1)) or free(1, 0) or free(0, 1):
                continue
            inner = max((px[y + dy, x + dx, :3].astype(float) for dx, dy in ((1, 0), (0, 1))), key=sum)
            if sum(inner) > sum(px[y, x, :3].astype(float)):
                lit.setdefault(tuple(px[y, x, :3]), []).append((x, y, inner))
    for dark, places in lit.items():
        light = np.mean([inner for _, _, inner in places], axis=0)
        for x, y, _ in places:
            canvas.px[y, x, :3] = (np.array(dark) * (1 - share) + light * share).round()
    return canvas
