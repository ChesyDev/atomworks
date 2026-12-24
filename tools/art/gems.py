"""Turns the drawings of the minerals, tools and components into sprites with an outline."""
import numpy as np

from . import palette, pixels
from .sprites import EMPTY, SIZE, Sprite, drawing

NEXT = ((1, 0), (-1, 0), (0, 1), (0, -1))


def edged(s):
    """Outline that follows the drawing: every pixel of it is a dark version of the tone next to it, darker below and on the right."""
    solid, old, mat = s.ix != EMPTY, s.ix.copy(), s.mat.copy()
    for y in range(SIZE):
        for x in range(SIZE):
            if solid[y, x]:
                continue
            near = [(dx, dy) for dx, dy in NEXT if 0 <= x + dx < SIZE and 0 <= y + dy < SIZE and solid[y + dy, x + dx]]
            if near:
                tone = np.mean([old[y + dy, x + dx] for dx, dy in near])
                lit = sum(dx + dy for dx, dy in near) > 0
                s.ix[y, x] = (3 if tone > 9 else 2) if lit else (1 if tone > 7 else 0)
                s.mat[y, x] = mat[y + near[0][1], x + near[0][0]]
    return s


def gem(id):
    """The item of a mineral or a crystal."""
    if id in pixels.NINE_TONES:
        body, shadow, *second = palette.MINERALS.get(id) or palette.CRYSTALS[id]
        return drawing(pixels.NINE_TONES[id]).canvas(palette.gem_ramp(body, shadow), *(palette.gem_ramp(c, body) for c in second if c))
    rows = pixels.MINERALS.get(id) or pixels.CRYSTALS[id]
    if isinstance(rows, tuple):
        whole = Sprite()
        for cube, x, y in rows:
            whole.over(edged(drawing(pixels.CUBES[cube], x, y)))
    else:
        whole = edged(drawing(rows, 1, 1))
    body, shadow, *second = palette.MINERALS.get(id) or palette.CRYSTALS[id]
    ramp = palette.solid_ramp(body, shadow)
    others = [palette.light_ramp(ramp, id)] if id in palette.GLOW else [palette.solid_ramp(c, c) for c in second if c]
    return whole.canvas(palette.fine_ramp(ramp), *(palette.fine_ramp(r) for r in others))


def paint(rows, *colors, x=1, y=1, grip=None):
    """A drawing of pixels_items.py with its outline, one (body, shadow) for every material. The grip of a tool is so thin that it needs a softer outline."""
    s = edged(drawing(rows, x, y))
    if grip is not None:
        s.ix[(s.mat == grip) & (s.ix >= 2) & (s.ix <= 3)] = 5
        s.ix[(s.mat == grip) & (s.ix >= 0) & (s.ix <= 1)] = 2
    return s.canvas(*(palette.fine_ramp(palette.solid_ramp(*color)) for color in colors))
