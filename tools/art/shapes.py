import math
import random

import numpy as np

from .core import Canvas

EMPTY = -1


class Shape:
    """Palette index image. Index 0 is the darkest shade, -1 is transparent."""

    def __init__(self, w=16, h=16):
        self.w, self.h = w, h
        self.ix = np.full((h, w), EMPTY, dtype=int)

    def copy(self):
        other = Shape(self.w, self.h)
        other.ix = self.ix.copy()
        return other

    def set(self, x, y, i):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.ix[int(y), int(x)] = i
        return self

    def poly(self, points, i):
        for y in range(self.h):
            for x in range(self.w):
                if _inside(points, x + 0.5, y + 0.5):
                    self.ix[y, x] = i
        return self

    def ellipse(self, cx, cy, rx, ry, i):
        for y in range(self.h):
            for x in range(self.w):
                if ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2 <= 1:
                    self.ix[y, x] = i
        return self

    def line(self, x0, y0, x1, y1, i, only_filled=False):
        steps = int(max(abs(x1 - x0), abs(y1 - y0))) or 1
        for s in range(steps + 1):
            x = int(math.floor(x0 + (x1 - x0) * s / steps + 0.5))
            y = int(math.floor(y0 + (y1 - y0) * s / steps + 0.5))
            if 0 <= x < self.w and 0 <= y < self.h and (not only_filled or self.ix[y, x] >= 0):
                self.ix[y, x] = i
        return self

    def blob(self, cx, cy, r, lo=1, hi=6, light=(-0.55, -0.7), squash=1.0):
        for y in range(self.h):
            for x in range(self.w):
                dx, dy = (x + 0.5 - cx) / r, (y + 0.5 - cy) / (r * squash)
                d = dx * dx + dy * dy
                if d > 1:
                    continue
                nz = math.sqrt(1 - d)
                shade = -(dx * -light[0] + dy * -light[1]) * 0.75 + nz * 0.45
                v = lo + (hi - lo) * max(0, min(1, 0.35 + shade * 0.62))
                self.ix[y, x] = int(round(v))
        return self

    def cube(self, cx, top, s, tops=5, left=3, right=2, edge=6):
        """Isometric cube, s is half width in pixels and top is the y of the upper corner."""
        h = s / 2
        a, b, c, d = (cx - s, top + h), (cx, top), (cx + s, top + h), (cx, top + s)
        self.poly([a, d, (cx, top + s * 2), (cx - s, top + h + s)], left)
        self.poly([d, c, (cx + s, top + h + s), (cx, top + s * 2)], right)
        self.poly([a, b, c, d], tops)
        if edge is not None:
            self.line(cx - s, top + h - 0.5, cx - 1, top, edge, True)
            self.line(cx - 0.5, top + s, cx - 0.5, top + s * 2 - 1, min(left + 1, 6), True)
        return self

    def prism(self, x, y, angle, length, width, light=5, dark=2, tip=0.32, edge=6):
        """Pointed crystal growing from x, y. The angle is in degrees from straight up."""
        a = math.radians(angle)
        ux, uy = math.sin(a), -math.cos(a)
        nx, ny = -uy, ux
        hw = width / 2
        body = length * (1 - tip)
        p = lambda along, side: (x + ux * along + nx * side, y + uy * along + ny * side)
        flip = nx > 0
        l, d = (light, dark) if flip else (dark, light)
        self.poly([p(0, -hw), p(body, -hw), p(length, 0), p(0, 0)], l)
        self.poly([p(0, hw), p(body, hw), p(length, 0), p(0, 0)], d)
        if edge is not None and width >= 3:
            sx, sy = p(body * 0.35, -hw * 0.55)
            ex, ey = p(body * 0.95, -hw * 0.55)
            self.line(sx - 0.5, sy - 0.5, ex - 0.5, ey - 0.5, edge, True)
        return self

    def octa(self, cx, cy, r, h=None):
        h = h or r * 1.25
        self.poly([(cx, cy - h), (cx - r, cy), (cx - r * 0.1, cy + r * 0.28)], 5)
        self.poly([(cx, cy - h), (cx + r, cy), (cx - r * 0.1, cy + r * 0.28)], 3)
        self.poly([(cx, cy + h), (cx - r, cy), (cx - r * 0.1, cy + r * 0.28)], 2)
        self.poly([(cx, cy + h), (cx + r, cy), (cx - r * 0.1, cy + r * 0.28)], 1)
        self.set(cx - r * 0.35, cy - h * 0.35, 6)
        return self

    def mask(self):
        return self.ix >= 0

    def outline(self, dark=0, soft=2, soft_top=True):
        """Selective outline. The lower right silhouette is dark, the upper left one is softer."""
        src = self.ix.copy()
        filled = src >= 0

        def solid(x, y):
            return 0 <= x < self.w and 0 <= y < self.h and filled[y, x]

        for y in range(self.h):
            for x in range(self.w):
                if not filled[y, x]:
                    continue
                low = not solid(x, y + 1) or not solid(x + 1, y)
                high = not solid(x, y - 1) or not solid(x - 1, y)
                if low:
                    self.ix[y, x] = min(src[y, x], dark)
                elif high and soft_top:
                    self.ix[y, x] = min(src[y, x], soft)
        return self

    def grow_outline(self, i=0):
        src = self.ix >= 0
        for y in range(self.h):
            for x in range(self.w):
                if src[y, x]:
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    xx, yy = x + dx, y + dy
                    if 0 <= xx < self.w and 0 <= yy < self.h and src[yy, xx]:
                        self.ix[y, x] = i
                        break
        return self

    def grain(self, seed, amount=0.12, lo=1, hi=6, step=1):
        rnd = random.Random(seed)
        for y in range(self.h):
            for x in range(self.w):
                if self.ix[y, x] > 0 and rnd.random() < amount:
                    self.ix[y, x] = max(lo, min(hi, self.ix[y, x] + rnd.choice((-step, step))))
        return self

    def art(self, rows, ox=0, oy=0):
        for yy, row in enumerate(rows):
            for xx, ch in enumerate(row):
                if ch.isdigit():
                    self.set(ox + xx, oy + yy, int(ch))
                elif ch == '_':
                    self.set(ox + xx, oy + yy, EMPTY)
        return self

    def paint(self, shades, canvas=None, alpha=255):
        canvas = canvas or Canvas(self.w, self.h)
        for y in range(self.h):
            for x in range(self.w):
                i = self.ix[y, x]
                if i >= 0:
                    canvas.set(x, y, shades[min(i, len(shades) - 1)], alpha)
        return canvas


def _inside(points, x, y):
    inside = False
    j = len(points) - 1
    for i in range(len(points)):
        xi, yi = points[i]
        xj, yj = points[j]
        if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
            inside = not inside
        j = i
    return inside
