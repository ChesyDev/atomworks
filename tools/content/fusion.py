"""Tokamak: vessel, coil, glass and controller, loose and as parts of the finished ring.

The finished ring is one scene in ring coordinates that gets cut into one model per block. The pattern has four equal quarters,
so only the northern quarter is drawn and the blockstates turn it. See fusion.json for the pattern and FusionPattern for the same numbering in Java.
"""
import json
import math
import random
from copy import copy

import numpy as np

from art.core import Canvas
from art.materials import *
from art.model import FACES, Box, Face, Machine, Part, as_paint
from art.preview import rotation_matrix
from gen.generator import ROOT
from gen.nbt import Structure

DATA = json.loads((ROOT / 'common/src/main/resources/atomworks/fusion.json').read_text())
LAYERS, COIL_PATH = DATA['layers'], DATA['coil']
KINDS = {'V': 'fusion_vessel', 'G': 'fusion_glass', 'C': 'fusion_coil', 'K': 'fusion_controller'}
FACINGS = {'north': (0, -1), 'east': (1, 0), 'south': (0, 1), 'west': (-1, 0)}


def quarter(x, z):
    """Turns a position relative to the center into facing, distance outward and distance clockwise."""
    if not x and not z:
        return 'north', 0, 0
    for facing, (fx, fz) in FACINGS.items():
        out, side = x * fx + z * fz, -x * fz + z * fx
        if out > 0 and -out < side <= out:
            return facing, out, side
    raise ValueError((x, z))


def pattern():
    """Yields x, y, z relative to the center on the ground, the key and its place in the quarter."""
    for y, layer in enumerate(LAYERS):
        for z, row in enumerate(layer):
            for x, key in enumerate(row):
                if key != '.':
                    yield (x - 4, y, z - 4), key, quarter(x - 4, z - 4)


def numbering():
    """Maps key to a list of (up, out, side), the index plus one is the blockstate property part."""
    spots = {}
    for (_, y, _), key, (_, out, side) in pattern():
        spots.setdefault(key, set()).add((y, out, side))
    return {key: sorted(cells) for key, cells in spots.items()}


PARTS = numbering()
# Top of the base plate, everything on it needs no underside.
DECK = 13


class Ring(Part):
    """Boxes around the center of the reactor, x east, y up from the ground, z south. Every box belongs to one block."""

    def __init__(self, machine):
        super().__init__(machine, 'ring', moving=False)
        self.cell = None

    def at(self, up, out, side):
        self.cell = (up, out, side)
        return self

    def box(self, *args, **options):
        box = super().box(*args, **options)
        box.cell = self.cell
        return box

    def decal(self, *args, **options):
        box = super().decal(*args, **options)
        box.cell = self.cell
        return box

    def seg(self, angle, r, t, y, paint, **options):
        """Box at an angle clockwise from north. R is the distance from the center, t runs clockwise, y is the height."""
        turn = rotation_matrix('y', -angle)
        middle = turn @ np.array([(t[0] + t[1]) / 2, (y[0] + y[1]) / 2, -(r[0] + r[1]) / 2])
        half = np.array([t[1] - t[0], y[1] - y[0], r[1] - r[0]]) / 2
        if y[0] == DECK:
            options.setdefault('down', None)
        return self.box(middle - half, middle + half, paint, rot=('y', -angle, middle) if angle else None, **options)

    def settle(self, only=None):
        """Adds the other three quarters as neighbours and bakes the visible faces of the northern one."""
        own = list(self.boxes)
        self.air = lambda points: np.ones(points.shape[:-1], dtype=bool)
        self.boxes = own + [box.turned(k, (0, 0, 0)) for k in (1, 2, 3) for box in own if box.cell[1]]
        solids = [box for box in self.boxes if box.solid]
        self.lows = {}
        faces = {}
        for box in own:
            if only and box.cell not in only:
                continue
            for name in FACES:
                paint = box.paints.get(name)
                face = self._bake(box, name, paint, solids) if paint is not None else None
                if face:
                    face.cull = None
                    faces.setdefault(box.cell, []).append(face)
        self.boxes = own
        return faces

    def _near(self, points, boxes):
        low, high = points.min(axis=0) - 2.6, points.max(axis=0) + 2.6
        lows = np.array([b.low for b in boxes]) if len(boxes) < 40 else self._cached(boxes)[0]
        highs = np.array([b.high for b in boxes]) if len(boxes) < 40 else self._cached(boxes)[1]
        if not len(boxes):
            return []
        hit = np.all(highs > low, axis=1) & np.all(lows < high, axis=1)
        return [boxes[i] for i in np.nonzero(hit)[0]]

    def _cached(self, boxes):
        key = (len(boxes), id(boxes[0]), id(boxes[-1]))
        if key not in self.lows:
            self.lows[key] = (np.array([b.low for b in boxes]), np.array([b.high for b in boxes]))
        return self.lows[key]


ROUND = math.tan(math.radians(11.25))
WINDOWS = (-22.5, 22.5)
COILS = (0, 45)
OUTER = {0: (1, 4, 0), 45: (1, 3, 3), 22.5: (1, 4, 2), -22.5: (1, 4, -2)}
TOP = {0: (2, 3, 0), 45: (2, 2, 2), 22.5: (2, 3, 1), -22.5: (2, 3, -1)}
INNER = {0: (1, 2, 0), 45: (1, 2, 1), 22.5: (1, 2, 1), -22.5: (1, 2, -1)}


def strands():
    """Copper conductors that run along the path of a coil, the same on every side."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        for x in range(w):
            k = min(x, w - 1 - x)
            for y in range(h):
                out.set(x, y, copper.shade((-2, 1, -1, 2, -2)[k % 5]))
        return out
    return Paint('strands', fn, material=copper)


def tape():
    """Superconducting tape in the middle of a coil. The renderer lets it glow when the magnets work."""
    shades = GLOW['blue']

    def fn(w, h, rnd, edges):
        out = Canvas(w, h, shades[2])
        for i in range(max(w, h)):
            x, y = (0, i) if h >= w else (i, 0)
            out.set(x, y, shades[3] if i % 4 else shades[4])
        return out
    return Paint('tape', fn)


def pane(kind='wall', border=0):
    """Thick window that is almost all clear. Wall has a rim and a small glint, flat only a rear edge, loose gets the usual streaks."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        x0, y0, x1, y1 = border, border, w - 1 - border, h - 1 - border
        for x in range(x0, x1 + 1):
            if kind != 'flat':
                out.set(x, y0, GLASS[4 if x < w * 0.6 else 3])
            out.set(x, y1, GLASS[1])
        for y in range(y0, y1):
            if kind != 'flat':
                out.set(x0, y, GLASS[4 if y < h * 0.6 else 2])
                out.set(x1, y + 1, GLASS[1])
        if kind == 'wall':
            for x, y in ((2, 2), (3, 2), (2, 3), (4, 2), (2, 4)):
                out.set(x, y, GLASS[5 if x + y < 6 else 4])
        if kind == 'loose':
            for i in range(5):
                out.set(x0 + 6 - i, y0 + 1 + i, GLASS[5])
                out.set(x0 + 7 - i, y0 + 1 + i, GLASS[4])
            for i in range(2):
                out.set(x1 - 2 - i, y1 - 3 + i, GLASS[4])
        return out
    return Paint('pane%s%s' % (kind, border), fn, clear=True, ao=False)


def armor(seams=(), marks=()):
    """White heat shield plate with dark joints."""
    paint = ceramic.plate(bevel=1)
    for axis, at in seams:
        paint = paint + seam(at, axis)
    return paint + list(marks)


def base(r):
    cells = {(out, side) for up, out, side in PARTS['V'] if up == 0}
    for out, side in sorted(cells):
        r.at(0, out, side)
        x0, z0 = side * 16 - 8, -out * 16 - 8
        channel = out == 3 and side < 3 or (out, side) == (2, 2)
        north, east, west = free(out + 1, side), free(out, side + 1), free(out, side - 1)
        wall = dark_steel.plate(-1)
        front = wall + [vent(3, 3, 10, 5)] if side == 0 else (wall + pipe_end(None, 0, 8, titanium) if abs(side) == 1 else wall.__add__(rivets(1)))
        r.box((x0, 2, z0), (x0 + 16, 11, z0 + 16), wall, north=front, up=None, down=None)
        r.box((x0, 11, z0), (x0 + 16, 13, z0 + 16), titanium, up=graphite.panel(1, 0) if channel else dark_steel.panel(1, 0), down=None)
        r.box((x0 + west, 0, z0 + north), (x0 + 16 - east, 2, z0 + 16), dark_steel.plate(-2), up=None)


def free(out, side):
    x, z = side + 4, 4 - out
    return int(not (0 <= x < 9 and 0 <= z < 9) or LAYERS[0][z][x] == '.')


def torus(r, front=False):
    for a in COILS + WINDOWS:
        coil = a in COILS
        up = 0.02 if coil else 0
        r.at(*OUTER[a])
        if coil:
            r.seg(a, (58, 64), (-64 * ROUND, 64 * ROUND), (13, 33), armor([('h', 6), ('h', 13)]), south=graphite.panel(1))
            for s in (-1, 1) if a or not front else ():
                r.seg(a, (64, 66), tuple(sorted((s * 8.5, s * 10.5))), (13, 32), rubber.round() if s < 0 else copper.round(), south=None)
                for y in (17, 27):
                    r.seg(a, (64, 66.5), tuple(sorted((s * 8, s * 11))), (y, y + 1.5), brass, south=None)
        else:
            for s in (-1, 1):
                r.seg(a, (58, 65), tuple(sorted((s * 9.5, s * 65 * ROUND))), (13, 33), titanium + rivets(1, 6, sides='lr'), south=graphite)
            r.seg(a, (58, 65), (-9.5, 9.5), (13, 16), armor(), south=graphite, up=dark_steel)
            r.seg(a, (61, 61.5), (-9.5, 9.5), (16, 33), None, north=pane(), solid=False, ao=False)
        r.seg(a, (58, 63), (-63 * ROUND, 63 * ROUND), (33 - up, 37 + up), armor([('v', None)] if not coil else []), south=graphite, down=dark_steel)
        r.at(*TOP[a])
        if coil:
            r.seg(a, (36, 59), (-8.5, 8.5), (34, 38.5), armor([('h', 7), ('h', 15)]), down=graphite)
            for rr in ((39, 43), (50, 54)):
                r.seg(a, rr, (-4, 4), (38.5, 43.6), titanium + rivets(1))
        else:
            r.seg(a, (37, 58), (-15, 15), (35.5, 36), None, up=pane('flat'), solid=False, ao=False)
        r.seg(a, (32, 37), (-37 * ROUND, 37 * ROUND), (33 - up, 37 + up), titanium, north=graphite, down=graphite)
        r.at(*INNER[a])
        r.seg(a, (30, 35), (-35 * ROUND, 35 * ROUND), (13, 33 + up), titanium.panel(1), north=graphite.panel(1))


def straps(r, front=False):
    top = max(range(len(COIL_PATH)), key=lambda i: COIL_PATH[i][3])
    for a in COILS:
        for i, (r0, r1, y0, y1) in enumerate(COIL_PATH):
            if front and not a and i < 4:
                continue
            r.at(*(OUTER if i < 4 else TOP if i < 9 else INNER)[a])
            outside = {'north': 1, 'south': 0} if i < top else {'north': 0, 'south': 1} if i > top else {'north': 0, 'south': 0}
            hide = {'west': None, 'east': None}
            r.seg(a, (r0, r1), (-5, 5), (y0, y1), strands(), **hide)
            # Neighbours overlap, so every second plate is a hair wider and the tape a hair higher.
            step = 0.05 * (i % 2)
            low, high = 0.6 * outside['south'], 0.6 * outside['north']
            lift = 0.6 if 0 < i < len(COIL_PATH) - 1 and i != top else 0
            for s in (-1, 1):
                r.seg(a, (r0 - low, r1 + high), tuple(sorted((s * (5 - step), s * (6.5 + step)))), (y0, y1 + lift), titanium)
            faces = {face: None for face, seen in outside.items() if not seen}
            r.seg(a, (r0 - low / 2, r1 + high / 2), (-1, 1), (y0, y1 + (0.3 if lift else 0.25)), tape(), down=None, **faces, **hide)
        for cell, rr, yy in ((OUTER[a], (65.5, 73), (13, 16)), (OUTER[a], (65.5, 73), (23, 26)), (TOP[a], (43.5, 46.5), (43, 48.7)), (INNER[a], (24, 31), (24, 27))):
            if front and not a and cell == OUTER[a]:
                continue
            r.at(*cell)
            r.seg(a, rr, (-7.5, 7.5), yy, dark_steel + rivets(1, material=brass))


def console(r):
    """Takes the place of the outer coil in front. The shaft goes in at the middle, the renderer writes on the screen."""
    r.at(*OUTER[0])
    r.seg(0, (62, 71), (-13, 13), (13, 15), titanium)
    left = r.box((-11, 15, -69), (-6, 32.8, -62), dark_steel.panel(1, 0) + gauge(None, 2, 5) + gauge(None, 9, 5, 70))
    right = r.box((6, 15, -69), (11, 32.8, -62), dark_steel.panel(1, 0) + hazard(1, 13, 3, 3, 2))
    r.box((-6, 15, -68), (6, 32.8, -62), steel + rivets(1, material=brass))
    for s in (-1, 1):
        r.box(*zip(*(sorted((s * 11, s * 12.95)), (15, 35), (-70, -62))), titanium + rivets(0, 6, sides='l'))
    for y in (2, 5, 8):
        r.decal(right, 'north', 1, y, 1, 2, lamps('green' if y < 8 else 'yellow'), depth=0.5)
        r.decal(right, 'north', 3, y, 1, 2, brass, depth=0.8)
    r.ring(12, 3, -72, -68, brass.plate(), axis='z', center=(0, 24), inner=dark_steel.dark(-3), close=(True, False))
    r.box((-3.5, 20.5, -68.05), (3.5, 27.5, -68.05), None, solid=False, ao=False, north=void())
    hinge = (0, 35, -62)
    lean = ('x', 22.5, hinge)
    r.box((-11.9, 34, -68), (11.9, 46, -63), dark_steel, rot=lean, west=None, east=None, north=dark_steel + inset(1, 1, 22, 10, screen_glass(), None))
    for s in (-1, 1):
        r.box(*zip(*(sorted((s * 12, s * 13)), (33.5, 46.5), (-68.6, -62.5))), titanium, rot=lean)
    r.box((-12, 45.5, -68.6), (12, 46.6, -62.6), titanium, rot=lean)
    r.box((-12, 33.4, -68.6), (12, 34.4, -62.6), titanium, rot=lean)
    r.box((-4, 37, -62.9), (4, 44, -57), dark_steel)


def screen_glass():
    """Dark display without a picture, the renderer draws the picture."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h, '#081018')
        for y in range(1, h, 2):
            out.hline(0, y, w, '#0b1622')
        for i in range(3):
            out.set(1 + i, 1, '#23384a')
        out.set(1, 2, '#23384a')
        return out
    return Paint('screenglass', fn, ao=False)


def solenoid(r):
    r.at(0, 0, 0)
    r.octagon(28, 0, 4, dark_steel, center=(0, 0))
    r.octagon(24, 4, 6, titanium, center=(0, 0))
    y = 6
    for i in range(5):
        r.at(0 if y < 16 else (1 if y < 32 else 2), 0, 0)
        r.octagon(20, y, y + 5, windings(), center=(0, 0), close=(False, False))
        r.octagon(23, y + 5, y + 6, titanium, center=(0, 0))
        y += 6
    r.at(2, 0, 0)
    r.octagon(26, 36, 39, titanium, center=(0, 0))
    r.octagon(12, 39, 41, brass, center=(0, 0))
    for a in COILS:
        before = len(r.boxes)
        r.seg(a, (12, 24), (-1.5, 1.5), (32, 35), copper.round('h'))
        r.seg(a, (16, 18), (-2, 2), (31.5, 35.5), brass)
        for box in r.boxes[before:]:
            for k in (1, 2, 3):
                twin = box.turned(k, (0, 0, 0))
                twin.cell = box.cell
                r.boxes.append(twin)


class Shell(Machine):
    """Models of the finished ring. Light is taken from the block itself, so smooth lighting is off."""

    def adopt(self, name, cell, faces):
        up, out, side = cell
        shift = (-(side * 16 - 8), -up * 16, out * 16 + 8)
        part = self.part(name, moving=False)
        part.faces, moved = [], {}
        for face in faces:
            if id(face.box) not in moved:
                moved[id(face.box)] = face.box.moved(shift)
                part.boxes.append(moved[id(face.box)])
                low, high = part.boxes[-1].a.min(), part.boxes[-1].b.max()
                if low < -16 or high > 32:
                    raise ValueError('%s %s: a box leaves the allowed range, %s %s' % (name, cell, part.boxes[-1].a, part.boxes[-1].b))
            fresh = copy(face)
            fresh.box = moved[id(face.box)]
            part.faces.append(fresh)

    def _model(self, faces, size, render_type):
        model = super()._model(faces, size, render_type)
        return {'parent': model.pop('parent'), 'ambientocclusion': False, **model}


def rotor(m):
    """Generator wheel on the output shaft above the solenoid. The renderer turns it."""
    p = m.part('rotor')
    p.octagon(10, 9, 12, brass)
    p.octagon(7, 12, 13.5, brass)
    p.ring(40, 3, 9, 12, titanium.facet(), inner=dark_steel, ends=titanium.lip())
    for axis, angle in ((0, 0), (1, 0), (0, 45), (1, 45)):
        a, b = ((-9.5, 9.6, 7), (25.5, 11.4, 9)) if axis == 0 else ((7, 9.6, -9.5), (9, 11.4, 25.5))
        p.box(a, b, steel, rot=('y', angle, (8, 10.5, 8)) if angle else None)

    def poles(q):
        q.box((5, 8.4, -10.5), (11, 12.6, -5.5), windings(axis='h'), up=copper.panel(1), down=copper)
    p.around(poles)
    before = len(p.boxes)
    p.around(poles)
    for i, box in enumerate(p.boxes[before:]):
        middle = (box.a + box.b) / 2 - 8
        c = math.cos(math.radians(45))
        spun = np.array([c * middle[0] + c * middle[2], middle[1], -c * middle[0] + c * middle[2]]) + 8
        flat = i % 2 == 0
        size = np.array([6, 4.2, 5]) / 2 if flat else np.array([5, 4.2, 6]) / 2
        p.boxes[before + i] = box._copy(spun - size, spun + size, box.paints, {'axis': 'y', 'angle': 45, 'origin': [float(v) for v in spun]}, box.turns)


def hatch(inset=3):
    """Cut corner groove in the middle of a plate."""
    def fn(c, rnd, px, py):
        x0, y0, x1, y1 = inset, inset, c.w - 1 - inset, c.h - 1 - inset
        for x in range(x0 + 1, x1):
            shift(c, x, y0, -2)
            shift(c, x, y1, 1)
        for y in range(y0 + 1, y1):
            shift(c, x0, y, -2)
            shift(c, x1, y, 1)
        for x, y, k in ((x0 + 1, y0 + 1, -2), (x1 - 1, y0 + 1, -1), (x0 + 1, y1 - 1, -1), (x1 - 1, y1 - 1, 1)):
            shift(c, x, y, k)
    return Deco(fn)


def shield(b, faces=FACES, low=(0, 0, 0), high=(16, 16, 16)):
    """Titanium frame flush with the block and white plates one pixel deeper, so walls get real joints."""
    b.frame(low, high, 1, titanium.plate(1, bevel=0))
    tile = ceramic.plate(bevel=1) + [hatch()]
    b.box([v + 1 for v in low], [v - 1 for v in high], None, **{f: tile for f in faces})
    for x in (low[0], high[0] - 2):
        for y in (low[1], high[1] - 2):
            for z in (low[2], high[2] - 2):
                b.box((x - 0.02, y - 0.02, z - 0.02), (x + 2.02, y + 2.02, z + 2.02), titanium.plate(bevel=1))


def joints(part, depth):
    """Lets the game skip faces inside a joint together with the side they are seen through."""
    sides = {'west': (0, 0), 'east': (0, 16), 'down': (1, 0), 'up': (1, 16), 'north': (2, 0), 'south': (2, 16)}
    for face in part.bake():
        middle = (face.box.a + face.box.b) / 2
        axis, level = sides[face.name]
        own = (face.box.b if level else face.box.a)[axis]
        middle[axis] = own
        if abs(own - level) <= depth:
            face.cull = face.name
            continue
        near = [(abs(middle[k] - at), name) for name, (k, at) in sides.items() if k != axis]
        if min(near)[0] <= depth:
            face.cull = min(near)[1]


def vessel(g):
    m = Machine(g, 'fusion_vessel', particle=ceramic.plate(bevel=0))
    b = m.part('block')
    shield(b)
    joints(b, 1.1)
    m.item('block')
    m.save()


def window(g):
    m = Machine(g, 'fusion_glass', particle=titanium.plate(bevel=0))
    b = m.part('block')
    b.frame((0, 0, 0), (16, 16, 16), 1.5, titanium.plate(1, bevel=0))
    for x in (0, 13):
        for y in (0, 13):
            for z in (0, 13):
                b.box((x - 0.02, y - 0.02, z - 0.02), (x + 3.02, y + 3.02, z + 3.02), titanium.plate(bevel=1))
    b.box((0.5, 0.5, 0.5), (15.5, 15.5, 15.5), pane('loose', 1), solid=False, ao=False)
    m.item('block')
    m.save()


def magnet(g):
    m = Machine(g, 'fusion_coil', particle=copper.plate(bevel=0))
    b = m.part('block')
    for y in (0, 13):
        b.box((0, y, 0), (16, y + 3, 16), titanium, up=titanium.panel(2), down=titanium.panel(2))
    b.box((1, 3, 1), (15, 13, 15), windings())
    b.box((0.7, 7, 0.7), (15.3, 9, 15.3), tape())
    b.legs((0, 3, 0), (16, 13, 16), 3, dark_steel)
    for y, lift, side in ((16, 0.02, 'up'), (0, -0.02, 'down')):
        b.disc(10, y + lift, copper.lathe(1, step=2), side=side)
        b.disc(6, y + lift * 2, dark_steel.lathe(1), side=side)
    m.item('block')
    m.save()


def controller(g):
    m = Machine(g, 'fusion_controller', particle=titanium.plate(bevel=0))
    b = m.part('block')
    shield(b, ('up', 'down', 'south', 'west', 'east'), (0, 0, 2))
    b.box((1, 1, 1), (15, 15, 3), dark_steel.panel(1, 0) + rivets(2, material=brass))
    for x in (0, 15):
        b.box((x, 0, 0), (x + 1, 16, 2), titanium.plate(1, bevel=0))
    for y in (0, 15):
        b.box((1, y, 0), (15, y + 1, 2), titanium.plate(1, bevel=0))
    b.ring(12, 3, 0, 2, brass.plate(), axis='z', inner=dark_steel.dark(-3), close=(True, False))
    b.box((4.5, 4.5, 0.95), (11.5, 11.5, 0.95), None, solid=False, ao=False, north=void())
    lean = ('x', 22.5, (8, 16, 9))
    b.box((1, 15.5, 4), (15, 25, 8), dark_steel, rot=lean, north=dark_steel + inset(0, 1, 14, 8, screen_glass(), None))
    for x in (0, 15):
        b.box((x, 15.5, 3.4), (x + 1, 25.4, 8.4), titanium, rot=lean)
    for y in (15.4, 24.6):
        b.box((1, y, 3.4), (15, y + 0.8, 8.4), titanium, rot=lean)
    picture = ['...bbbbbb...', '.bbwwwwwwbb.', 'bbww....wwbb', 'aabb....bbaa', '.aabbbbbbaa.', '...aaaaaa...']
    colors = {'a': GLOW['cyan'][1], 'b': GLOW['cyan'][2], 'w': GLOW['cyan'][4]}

    def lit(i):
        i.box((2, 17, 3.95), (14, 23, 3.95), None, rot=lean, solid=False, ao=False, north=Paint('ringpicture', lambda w, h, rnd, edges: Canvas(w, h).stamp(picture, 0, 0, colors), glow=True, ao=False))
    m.item('block', extra=lit)
    m.save()


def _wrapped(rnd, w, h, sx, sy):
    """Smooth noise from minus one to one that repeats in both directions."""
    gw, gh = w // sx, h // sy
    grid = np.array([[rnd.uniform(-1, 1) for _ in range(gw)] for _ in range(gh)])
    x, y = (np.arange(w) + 0.5) / sx, (np.arange(h) + 0.5) / sy
    x0, y0 = np.floor(x).astype(int), np.floor(y).astype(int)
    fx, fy = x - x0, y - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    pick = lambda yy, xx: grid[np.ix_(yy % gh, xx % gw)]
    top = pick(y0, x0) * (1 - fx) + pick(y0, x0 + 1) * fx
    low = pick(y0 + 1, x0) * (1 - fx) + pick(y0 + 1, x0 + 1) * fx
    return top * (1 - fy[:, None]) + low * fy[:, None]


def plasma_texture():
    """Bands along the field lines, grey because the renderer adds the colour. It repeats in both directions."""
    rnd = random.Random(1951)
    w, h = 64, 32
    value = 0.62 * _wrapped(rnd, w, h, 16, 4) + 0.38 * _wrapped(rnd, w, h, 8, 2) + 0.2 * _wrapped(rnd, w, h, 32, 8)
    value = (value - value.min()) / (value.max() - value.min())
    value = np.clip(0.16 + 0.9 * value ** 1.5, 0, 1)
    out = Canvas(w, h)
    steps = np.round(value * 9) / 9
    out.px[..., :3] = (steps[..., None] * 255).astype(np.uint8)
    out.px[..., 3] = 255
    return out


def glow_texture():
    """Left half a round glow, right half a beam that is bright in the middle of its width."""
    out = Canvas(32, 16)
    yy, xx = np.mgrid[0:16, 0:16]
    d = np.sqrt((xx - 7.5) ** 2 + (yy - 7.5) ** 2) / 8
    out.px[:, :16, :3] = (np.clip(1 - d, 0, 1)[..., None] ** 1.8 * 255).astype(np.uint8)
    beam = np.clip(1 - np.abs(np.arange(16) - 7.5) / 8, 0, 1)
    out.px[:, 16:, :3] = (np.clip(beam ** 3 * 1.15, 0, 1)[None, :, None] * 255).astype(np.uint8)
    out.px[..., 3] = 255
    return out


def scene(front=False):
    ring = Ring(None)
    base(ring)
    torus(ring, front)
    straps(ring, front)
    solenoid(ring)
    if front:
        console(ring)
    return ring.settle({OUTER[0]} if front else None)


TOOLTIPS = {
    'fusion_controller': ('The heart of the _fusion reactor_. Click it with an _empty hand_ to see which blocks are missing.',
                          ('When the ring is complete', 'An _empty hand_ builds the reactor. Give it fuel, _Liquid Helium_ and _128 RPM_ to heat the plasma. After the ignition the plasma burns on its own.')),
    'fusion_vessel': ('_Heat shield_ of the fusion reactor.', ('In the finished reactor', 'Pipes can bring _fuel_ and _coolant_ to every vessel block and take the _exhaust_ out again.')),
    'fusion_coil': ('_Magnet_ that holds the plasma of the fusion reactor.', ('In the finished reactor', 'The top of the _middle column_ gives rotation while the plasma burns.')),
    'fusion_glass': ('_Window_ of the fusion reactor. It shines with the plasma behind it.', None),
}
GOGGLES = {
    'reactor': 'Fusion Reactor',
    'complete': 'Complete, click with an empty hand to build it',
    'incomplete': '%s of %s blocks are in place',
    'missing': 'Still missing:',
    'wrong': '%s blocks are in the wrong place',
    'blocked': '%s blocks are in the way inside the ring',
    'show': 'Click with an empty hand to see where',
    'needs_coolant': 'Needs %s to cool the magnets',
    'needs_fuel': 'Needs fuel, such as Deuterium and Tritium',
    'needs_rotation': 'Needs %s RPM to heat the plasma',
    'heating': 'Heating the plasma',
    'burning': 'The plasma burns on its own',
    'unstable': 'The plasma is failing!',
    'cooldown': 'Plasma lost, cooling down',
    'temperature': '%s million \u00b0C',
    'temperature_short': '%s M\u00b0C',
    'fuel': 'Fuel: ',
    'coolant': 'Coolant: ',
    'exhaust': 'Exhaust: ',
    'output': 'Middle column: %s su',
    'screen_blocks': 'BLOCKS',
    'screen_cold': 'STANDBY',
    'screen_heating': 'HEATING',
    'screen_burning': 'FUSION',
    'screen_cooldown': 'COOLDOWN',
}


def words(g):
    for id, (summary, more) in TOOLTIPS.items():
        g.lang('block.atomworks.%s.tooltip.summary' % id, summary)
        if more:
            g.lang('block.atomworks.%s.tooltip.condition1' % id, more[0])
            g.lang('block.atomworks.%s.tooltip.behaviour1' % id, more[1])
    for key, text in GOGGLES.items():
        g.lang('goggles.atomworks.fusion_' + key, text)


def structures(g):
    """Empty room for the game tests and a loose reactor for /place template atomworks:fusion_reactor."""
    size = 13
    room = Structure(size, 8, size).fill(0, 0, 0, size - 1, 0, size - 1, 'minecraft:smooth_stone').fill(0, 1, 0, size - 1, 7, size - 1, 'minecraft:air')
    g.binary('data/atomworks/structures/fusion_room.nbt', room.bytes())
    kit = Structure(9, 3, 9)
    for (x, y, z), key, _ in pattern():
        state = {'K': ('atomworks:fusion_controller', {'facing': 'north', 'formed': 'false'}), ' ': 'minecraft:air'}.get(key) or 'atomworks:' + KINDS[key]
        kit.set(x + 4, y, z + 4, state)
    g.binary('data/atomworks/structures/fusion_reactor.nbt', kit.bytes())


def build(g):
    g.texture('effect/fusion_plasma', plasma_texture())
    g.texture('effect/fusion_glow', glow_texture())
    vessel(g)
    window(g)
    magnet(g)
    controller(g)
    ring, face = scene(), scene(True)
    shells = {}
    for key, id in KINDS.items():
        loose = {'model': 'atomworks:block/%s/block' % id}
        rules = {}
        if key == 'C':
            rules.update({'part=0,facing=' + f: dict(loose, **turn) for f, turn in {
                'up': {}, 'down': {}, 'north': {'x': 90}, 'south': {'x': 90}, 'east': {'x': 90, 'y': 90}, 'west': {'x': 90, 'y': 90}}.items()})
        elif key != 'K':
            rules['part=0'] = loose
        for index, cell in enumerate(PARTS[key]):
            sheet = 'solenoid' if not cell[1] else id.split('_')[1]
            shell = shells.setdefault(sheet, Shell(g, 'fusion_reactor/' + sheet))
            shell.adopt('part_%d' % (index + 1), cell, (face if key == 'K' else ring).get(cell, []))
            model = {'model': shell.model_id('part_%d' % (index + 1))}
            for step, facing in enumerate(FACINGS):
                turn = {'y': step * 90} if step else {}
                if key == 'K':
                    rules['formed=false,facing=' + facing] = dict(loose, **turn)
                    rules['formed=true,facing=' + facing] = dict(model, **turn)
                else:
                    rules['part=%d,facing=%s' % (index + 1, facing)] = dict(model, **turn)
            if key == 'C':
                rules.update({'part=%d,facing=%s' % (index + 1, f): model for f in ('up', 'down')})
        g.blockstate(id, rules)
        g.drop_self(id)
    rotor(shells['solenoid'])
    for shell in shells.values():
        shell.save()
    words(g)
    structures(g)
