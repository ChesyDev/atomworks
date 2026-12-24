"""Item sprites in the way Minecraft builds them: flat planes, few tones, tinted outline. Rules: .claude/skills/minecraft-textures."""
import math

import numpy as np

from . import pixels, pixels_items
from .core import Canvas, from_oklch, oklch
from .palette import fine_ramp, solid_ramp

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


# Every character of the drawings as (tone, material).
MARKS = {ch: (tone, mat) for mat, chars in enumerate((pixels.TONES, 'ABCDEFGHIJKLMN', 'efghijklmnopqr')) for tone, ch in enumerate(chars)}
MARKS.update({ch: (tone, 3) for tone, ch in enumerate('OPQRSTUVWXYZ', 1)})


def drawing(rows, x=0, y=0):
    """A picture of pixels.py or pixels_items.py in fourteen tones."""
    s = Sprite()
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch != '.':
                s.set(x + dx, y + dy, *MARKS[ch])
    return s


def ingot(finish='soft'):
    return drawing(pixels.INGOTS[finish], 0, 2)


def plate(finish='soft'):
    return drawing(pixels.PLATES.get(finish, pixels.PLATES['soft']), 0, 3)


def nugget(finish='soft'):
    return drawing(pixels.NUGGETS[finish], 0, 4)


# Dust is the one drawing in nine tones, for metal_ramp of the palette.
HEAP = [
    '.......22.......',
    '......2761......',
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
# Glowing grains in the dust of radioactive metals.
SPARKS = ((8, 5), (5, 8), (9, 8), (4, 11), (7, 11), (11, 10), (6, 11))


def dust(finish='soft'):
    s = Sprite().art(HEAP, 0, 3)
    for x, y in SPARKS if finish == 'glow' else ():
        s.set(x, y, 7 if s.ix[y, x] > 4 else 5, 1)
    return s


EMPTY_TRAP = ['11122211', '11222111', '12221111', '12211112', '11111122', '11111222', '11112221', '11122211']
# The nine tones of the views in atoms.py on the scale of fourteen.
VIEW = (1, 3, 5, 6, 7, 9, 10, 12, 13)


TRAP_RAMPS = fine_ramp(solid_ramp('#a9b4c4', '#39435a')), fine_ramp(solid_ramp('#e08a58', '#6e2a1c'))


def ion_trap(view=EMPTY_TRAP):
    """Glass capsule between two copper coils. Materials: 0 steel, 1 copper, 2 the trapped atoms. The view is eight by eight pixels."""
    s = Sprite()
    for y, row in enumerate(view):
        s.set(3, 4 + y, (12, 11, 10, 11, 9, 10, 9, 8)[y], 0)
        s.set(12, 4 + y, (8, 7, 7, 6, 7, 6, 5, 5)[y], 0)
        for x, ch in enumerate(row):
            # Empty space gets darker to the lower right, two pixels of the glass reflect the light.
            back = 4 if (x, y) in ((0, 1), (1, 0)) else 3 if x + y < 6 else 2
            s.set(4 + x, 4 + y, back if ch == '.' else VIEW[int(ch)], 2)
    s.outline(2, 1, 0)
    for y in (2, 12):
        s.over(drawing(pixels_items.COIL, 3, y).outline(3, 2, 0))
    return s
