"""Own pixel letters for element symbols, built from bars, chamfered bowls and diagonals.

    glyph('T', LARGE) returns a boolean array, one cell per pixel, row 0 is the top of the capitals.
"""
from collections import namedtuple

import numpy as np

Size = namedtuple('Size', 'cap x descent stem bar')
LARGE = Size(14, 10, 4, 3, 2)
SMALL = Size(10, 7, 3, 2, 2)

UPPER = 'ABCDEFGHIKLMNOPRSTUVWXYZ'
LOWER = 'abcdefghiklmnoprstuvy'


class Pen:
    def __init__(self, size):
        self.size = size
        self.height = size.cap + size.descent
        self.cells = np.zeros((self.height, 40), dtype=bool)

    def box(self, x0, y0, x1, y1, on=True):
        self.cells[max(0, y0):max(0, y1), max(0, x0):max(0, x1)] = on

    def left(self, x, y0, y1):
        self.box(x, y0, x + self.size.stem, y1)

    def line(self, x0, y0, x1, y1, width):
        """Diagonal stroke from row y0 to row y1, x is the left edge of the stroke at the middle of a row."""
        for y in range(y0, y1):
            t = (y - y0) / max(1, y1 - 1 - y0)
            x = x0 + (x1 - x0) * t
            start = int(np.floor(x + 0.5))
            self.box(start, y, start + width, y + 1)

    def bowl(self, x0, y0, x1, y1, corners='abcd', cut=None):
        """Outline of a box. Corners a b c d are upper left, upper right, lower right and lower left, those get chamfered."""
        stem, bar = self.size.stem, self.size.bar
        cut = (2 if stem == 3 else 1) if cut is None else cut
        for y in range(y0, y1):
            for x in range(x0, x1):
                if self._inside(x, y, x0, y0, x1, y1, corners, cut) and not self._inside(x, y, x0 + stem, y0 + bar, x1 - stem, y1 - bar, corners, cut - 1):
                    if 0 <= y < self.height:
                        self.cells[y, x] = True

    @staticmethod
    def _inside(x, y, x0, y0, x1, y1, corners, cut):
        if not (x0 <= x < x1 and y0 <= y < y1):
            return False
        near = {'a': (x - x0, y - y0), 'b': (x1 - 1 - x, y - y0), 'c': (x1 - 1 - x, y1 - 1 - y), 'd': (x - x0, y1 - 1 - y)}
        return all(sum(near[c]) >= cut for c in corners)


def _upper(p, ch):
    s = p.size
    H, t, b, big = s.cap, s.stem, s.bar, s.stem == 3
    W = 10 if big else 7
    mid = H // 2 - 1
    if ch == 'A':
        p.bowl(0, 0, W, H + 6, 'ab')
        p.box(0, H, W, H + 6, False)
        p.box(t, H - 6 if big else H - 5, W - t, (H - 6 if big else H - 5) + b)
    elif ch == 'B':
        p.bowl(0, 0, W, mid + b, 'bc')
        p.bowl(0, mid, W, H, 'bc')
        p.box(W - 1, mid, W, mid + b, False)
    elif ch == 'C':
        p.bowl(0, 0, W, H)
        p.box(W - t, H // 2 - (2 if big else 1), W, H // 2 + (2 if big else 1), False)
    elif ch == 'D':
        p.bowl(0, 0, W, H, 'bc', 3 if big else 2)
    elif ch == 'E':
        W -= 1
        p.left(0, 0, H)
        for y, w in ((0, W), (mid, W - 1), (H - b, W)):
            p.box(0, y, w, y + b)
    elif ch == 'F':
        W -= 1
        p.left(0, 0, H)
        p.box(0, 0, W, b)
        p.box(0, mid, W - 1, mid + b)
    elif ch == 'G':
        p.bowl(0, 0, W, H)
        p.box(W - t, H // 2 - (3 if big else 2), W, H // 2 - (0 if big else 0), False)
        p.box(W // 2, H // 2, W, H // 2 + b)
    elif ch == 'H':
        p.left(0, 0, H)
        p.left(W - t, 0, H)
        p.box(0, mid, W, mid + b)
    elif ch == 'I':
        W = 7 if big else 6
        p.left((W - t) // 2, 0, H)
        p.box(0, 0, W, b)
        p.box(0, H - b, W, H)
    elif ch == 'K':
        p.left(0, 0, H)
        p.line(W - t, 0, t - 1, H // 2, t)
        p.line(t - 1, H // 2, W - t, H, t)
    elif ch == 'L':
        W -= 1
        p.left(0, 0, H)
        p.box(0, H - b, W, H)
    elif ch == 'M':
        W = 13 if big else 10
        p.left(0, 0, H)
        p.left(W - t, 0, H)
        deep = 8 if big else 6
        p.line(1, 0, W // 2 - t // 2 - (0 if W % 2 else 1), deep, t)
        p.line(W - t - 1, 0, W // 2 - t // 2, deep, t)
    elif ch == 'N':
        W = 11 if big else 8
        p.left(0, 0, H)
        p.left(W - t, 0, H)
        p.line(0, 0, W - t, H, t)
    elif ch == 'O':
        p.bowl(0, 0, W, H, cut=3 if big else 2)
    elif ch == 'P':
        p.bowl(0, 0, W, H // 2 + (2 if big else 1), 'bc')
        p.left(0, 0, H)
    elif ch == 'R':
        p.bowl(0, 0, W, H // 2 + (1 if big else 1), 'bc')
        p.left(0, 0, H)
        p.line(W // 2 - 1, H // 2 + 1, W - t, H, t)
    elif ch == 'S':
        p.bowl(0, 0, W, mid + b, 'abd')
        p.box(W - t, b + (1 if big else 1), W, mid, False)
        p.bowl(0, mid, W, H, 'bcd')
        p.box(0, mid + b, t, H - b - (1 if big else 1), False)
    elif ch == 'T':
        W = 11 if big else 8
        p.box(0, 0, W, b)
        p.left((W - t) // 2, 0, H)
    elif ch == 'U':
        p.bowl(0, -6, W, H, 'cd')
        p.box(0, -6, W, 0, False)
    elif ch == 'V':
        W = 11 if big else 8
        p.line(0, 0, (W - t) / 2, H, t)
        p.line(W - t, 0, (W - t) / 2, H, t)
    elif ch == 'W':
        W = 13 if big else 10
        p.left(0, 0, H)
        p.left(W - t, 0, H)
        high = H - (8 if big else 6)
        p.line(W // 2 - t // 2 - (0 if W % 2 else 1), high, 1, H, t)
        p.line(W // 2 - t // 2, high, W - t - 1, H, t)
    elif ch == 'X':
        W = 11 if big else 8
        p.line(0, 0, W - t, H, t)
        p.line(W - t, 0, 0, H, t)
    elif ch == 'Y':
        W = 11 if big else 8
        p.line(0, 0, (W - t) / 2, H // 2 + 1, t)
        p.line(W - t, 0, (W - t) / 2, H // 2 + 1, t)
        p.left((W - t) // 2, H // 2, H)
    elif ch == 'Z':
        p.box(0, 0, W, b)
        p.box(0, H - b, W, H)
        p.line(W - t, b, 0, H - b, t)


def _lower(p, ch):
    s = p.size
    H, t, b, big = s.cap, s.stem, s.bar, s.stem == 3
    top, base, W = H - s.x, H, 9 if big else 6
    if ch == 'a':
        if big:
            p.box(1, top, W - 1, top + b)
            p.box(W - t, top + 1, W, base)
            p.bowl(0, top + 4, W, base, 'ad')
        else:
            p.box(1, top, W - 1, top + 1)
            p.box(W - t, top + 1, W, base)
            p.box(1, top + 2, W, top + 3)
            p.box(0, top + 3, t, base - 1)
            p.box(1, base - 1, W, base)
    elif ch == 'b':
        p.bowl(0, top, W, base, 'bc')
        p.left(0, 0, base)
    elif ch == 'c':
        W -= 1
        p.bowl(0, top, W, base)
        p.box(W - t, top + b + (1 if big else 0), W, base - b - (1 if big else 0), False)
    elif ch == 'd':
        p.bowl(0, top, W, base, 'ad')
        p.left(W - t, 0, base)
    elif ch == 'e':
        p.bowl(0, top, W, base)
        middle = top + (4 if big else 3)
        p.box(W - t, middle + (2 if big else 1), W, base - b, False)
        p.box(t, middle, W, middle + (2 if big else 1))
    elif ch == 'f':
        W = 7 if big else 5
        p.bowl(1, 0, W + 4, H + 6, 'a')
        p.box(W, 0, W + 5, H + 6, False)
        p.box(0, H, W + 5, H + 6, False)
        p.box(0, top, W, top + b)
    elif ch == 'g':
        p.bowl(0, top, W, base, 'ad')
        p.box(W - t, top, W, base + s.descent - 1)
        p.box(1, base + s.descent - b, W - 1, base + s.descent)
    elif ch == 'h':
        p.bowl(0, top, W, H + 6, 'b')
        p.box(0, H, W, H + 6, False)
        p.left(0, 0, H)
    elif ch == 'i':
        p.left(0, top, base)
        p.box(0, 0 if big else 0, t, b if big else b)
    elif ch == 'k':
        p.left(0, 0, base)
        half = top + s.x // 2
        p.line(W - t, top, t - 1, half + 1, t)
        p.line(t - 1, half, W - t, base, t)
    elif ch == 'l':
        p.left(0, 0, base)
    elif ch == 'm':
        W = 13 if big else 10
        half = (W - t) // 2
        p.bowl(0, top, half + t, H + 6, 'b', 1)
        p.bowl(half, top, W, H + 6, 'b', 1 if not big else 2)
        p.box(0, H, W, H + 6, False)
    elif ch == 'n':
        p.bowl(0, top, W, H + 6, 'b')
        p.box(0, H, W, H + 6, False)
    elif ch == 'o':
        p.bowl(0, top, W, base)
    elif ch == 'p':
        p.bowl(0, top, W, base, 'bc')
        p.left(0, top, base + s.descent)
    elif ch == 'r':
        W = 7 if big else 5
        p.left(0, top, base)
        p.box(t, top, W, top + b)
        p.box(W - 1, top + b, W, top + b + (1 if big else 0))
    elif ch == 's':
        W -= 1
        middle = top + (4 if big else 3)
        thick = 2 if big else 1
        p.box(1, top, W, top + thick)
        p.box(0, top + 1, t, middle + 1)
        p.box(1, middle, W - 1, middle + thick)
        p.box(W - t, middle + thick - 1, W, base - 1)
        p.box(0, base - thick, W - 1, base)
    elif ch == 't':
        W = 7 if big else 5
        p.box(1, 1 if big else 1, 1 + t, base - 1)
        p.box(0, top, W, top + b)
        p.box(2, base - b, W, base)
    elif ch == 'u':
        p.bowl(0, top - 6, W, base, 'd')
        p.box(0, top - 6, W, top, False)
    elif ch == 'v':
        p.line(0, top, (W - t) / 2, base, t)
        p.line(W - t, top, (W - t) / 2, base, t)
    elif ch == 'y':
        p.line(0, top, (W - t) / 2, base, t)
        p.line(W - t, top, (W - t) / 2 - (1 if big else 1), base + s.descent, t)


def glyph(ch, size=LARGE):
    pen = Pen(size)
    (_upper if ch.isupper() else _lower)(pen, ch)
    used = np.nonzero(pen.cells.any(axis=0))[0]
    if not len(used):
        raise KeyError('no letter %r' % ch)
    return pen.cells[:, :used[-1] + 1]


def width(text, size=LARGE, gap=None):
    gap = (2 if size.stem == 3 else 1) if gap is None else gap
    return sum(glyph(c, size).shape[1] for c in text) + gap * (len(text) - 1)
