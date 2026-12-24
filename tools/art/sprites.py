"""Item sprites in the way Minecraft builds them: flat planes, few tones, tinted outline. Rules: .claude/skills/minecraft-textures."""
import math

import numpy as np

from .core import Canvas, from_oklch, oklch

SIZE = 16
EMPTY = -1
# Outline and shadow tones as a share of the lightness of the material, light tones as steps above it.
# 0 to 2 are the outline from the dark to the lit side, 5 is the plain color, 8 a glint.
DARK = (0.46, 0.55, 0.66, 0.75, 0.86, 0.96)
LIGHT = (0.045, 0.115, 0.20)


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
        c, h = chroma * (1 + 0.3 * depth if depth > 0 else 1 + 0.9 * depth), hue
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


def ingot(foot=None):
    """Cast bar. Top plane, left end and long front side, the edges between them catch the light."""
    s = Sprite()
    if foot:
        s.art(foot, 6, 11)
    a, b, c, d = (1.2, 7.2), (10.6, 3.0), (14.6, 5.4), (5.4, 9.8)
    s.poly([d, c, (15.2, 8.4), (5.2, 13.2)], 3)
    s.poly([a, d, (5.2, 13.2), (0.9, 10.4)], 4)
    s.poly([a, b, c, d], 6)
    s.art([
        '..........55...',
        '........6665...',
        '......66665555.',
        '...7666666555..',
        '.8776666667784.',
        '.4866667788744.',
        '.548677874433..',
        '.54587743333...',
        '..458433344....',
        '...4753344.....',
        '....53.........',
    ], 0, 3)
    return s.outline()


def billet():
    """Thick round bar for metals that melt too hot for casting."""
    s = Sprite()
    x0, y0, x1, y1, r = 4.3, 9.7, 12.4, 6.1, 3.55
    length = math.hypot(x1 - x0, y1 - y0)
    ux, uy = (x1 - x0) / length, (y1 - y0) / length
    for y in range(SIZE):
        for x in range(SIZE):
            px, py = x + 0.5 - x0, y + 0.5 - y0
            along, across = px * ux + py * uy, (py * ux - px * uy) / r
            if abs(across) <= 1 and -0.2 < along and along < length + 1.5 * math.sqrt(max(0, 1 - across * across)):
                s.set(x, y, 5 if across < -0.72 else 7 if across < -0.36 else 6 if across < 0.02 else 5 if across < 0.34 else 4 if across < 0.68 else 3)
            if (along / 1.75) ** 2 + across ** 2 <= 1:
                rim = (along / 1.05) ** 2 + (across / 0.68) ** 2 > 1
                s.set(x, y, (8 if across < -0.1 else 6) if rim else 4)
    return s.outline()


def slab():
    """Thin minted bar with a stamped field."""
    return Sprite().art([
        '.........66....',
        '.......666665..',
        '.....6665556665',
        '...66655555766.',
        '.6666555557668.',
        '8666555576688..',
        '4866557668833..',
        '.48667688333...',
        '..486688333....',
        '...4883333.....',
        '....4733.......',
    ], 0, 3).outline()


def dome():
    """Button of melted metal from an arc plate, it rests on a thin rim."""
    return Sprite().art([
        '....6666.....',
        '..77766655...',
        '.7887666555..',
        '.8876666555..',
        '788766665554.',
        '7776666655544',
        '6666666555444',
        '4666655554443',
        '.44444444433.',
        '..555444333..',
    ], 1, 3).outline()


def puck(core=None):
    """Short pressed cylinder. The field on top can have a material of its own."""
    s = Sprite().art([
        '....8777....',
        '..88555577..',
        '.8555555557.',
        '.8555555557.',
        '.6885555776.',
        '566677774443',
        '566665554443',
        '566665554443',
        '.5666555443.',
        '...6555443..',
    ], 2, 3)
    if core is not None:
        for x, y in ((6, 4), (7, 4), (8, 4), (9, 4), *((x, y) for y in (5, 6) for x in range(4, 12)), (6, 7), (7, 7), (8, 7), (9, 7)):
            s.mat[y, x] = core
    return s.outline()


PIECES = {
    'ingot': (['.666..', '667765', '877743', '.7433.'], ['.66..', '87765', '.743.']),
    'rod': (['..677.', '867654', '446543', '.4433.'], ['.676.', '86543', '.443.']),
    'bar': (['..666.', '866678', '.8783.', '..33..'], ['.666.', '86678', '.833.']),
    'button': (['.7766.', '876654', '666544', '.5443.'], ['.776.', '87654', '.543.']),
    'puck': (['.8877.', '855557', '587743', '.5433.'], ['.887.', '85557', '.643.']),
    'jar': (['.776..', '876654', '666544', '.544..'], ['.77..', '8765.', '.543.']),
}


def nugget(shape, core=None):
    """Two small pieces in the shape of the metal."""
    front, back = Sprite().art(PIECES[shape][0], 3, 8), Sprite().art(PIECES[shape][1], 8, 5)
    if core is not None and shape == 'puck':
        for piece, y, xs in ((front, 9, range(4, 8)), (back, 6, range(9, 12))):
            for x in xs:
                piece.set(x, y, 8 if x == xs[1] else 7, core)
    return back.outline().over(front.outline())


HEAPS = (
    ['.....67.....', '....7665....', '...76855....', '...656654...', '..76565453..', '..58654543..', '.5665465343.', '.6545534433.', '..44543433..', '....3433....'],
    ['.....76.....', '....66554...', '...768655...', '..6656545...', '..75654543..', '.665464543..', '.5686544334.', '.4554543433.', '..34434333..', '....3333....'],
    ['............', '.....676....', '...67685....', '..7656554...', '.665465443..', '.76565544543', '.55464543434', '..4543343433', '...343333...', '............'],
)


# Places where glowing grains sit in a heap.
SPARKS = ((7, 4), (5, 7), (9, 7), (4, 10), (7, 9), (10, 10), (8, 12))


def dust(kind, core=None):
    """Loose heap in the middle of the slot, grains are single pixels on purpose."""
    s = Sprite().art(HEAPS[kind], 2, 3)
    if core is not None:
        for x, y in SPARKS:
            if s.ix[y, x] != EMPTY:
                s.set(x, y, 8, core)
    return s.outline()


def jar():
    """Metal under oil. Materials: 0 metal, 1 glass, 2 oil, 3 lid."""
    s = Sprite().art(['.665544.', '66666655', '77555554', '75555554', '75555554', '75555554', '75555554', '.555554.'], 4, 6, 1).outline()
    s.art(['77777766', '66666655', '66666655', '66666655', '.666655.'], 4, 9, 2)
    s.art(['.776..', '776655', '766554', '.5544.'], 5, 9, 0)
    s.art(['8', '8', '7'], 4, 7, 1)
    return s.over(Sprite().art(['.776655.', '87766554'], 4, 3, 3).outline())


EMPTY_TRAP = ['11122211', '11222111', '12221111', '12211112', '11111122', '11111222', '11112221', '11122211']


def ion_trap(view=EMPTY_TRAP):
    """Capsule with two copper coils. Materials: 0 steel, 1 copper, 2 the trapped atoms. The view is eight by eight pixels."""
    s = Sprite().art(['7' + '1' * 8 + '4'] * 8, 3, 4, 0)
    s.art([row.replace('.', '1') for row in view], 4, 4, 2)
    s.outline()
    for y in (2, 12):
        s.over(Sprite().art(['8776666555', '6655555444'], 3, y, 1).outline())
    return s


def plate():
    """Rolled sheet with two bands of light and a thin bright edge."""
    s = Sprite()
    for y in range(SIZE):
        for x in range(SIZE):
            if inside([(0.9, 8.4), (9.6, 3.4), (15.1, 6.2), (6.4, 11.4)], x + 0.5, y + 0.5):
                band = x + y * 1.6
                s.set(x, y, 7 if 15.5 < band < 18.4 or 21.8 < band < 23.2 else 6 if band < 19.8 else 5)
    for x in range(1, 15):
        edge = int(np.nonzero(s.ix[:, x] != EMPTY)[0].max())
        s.set(x, edge, 7 if x < 6 else 8)
        s.set(x, edge + 1, 4 if x < 6 else 3)
    return s.outline()


SHAPES = {'ingot': ingot, 'rod': billet, 'bar': slab, 'button': dome, 'puck': puck}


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
