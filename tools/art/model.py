"""Builds block models from painted boxes.

    m = Machine(g, 'pump')
    b = m.part('block')
    b.box((0, 0, 0), (16, 4, 16), steel + rivets())
    b.octagon(12, 4, 12, copper.round())
    m.item('block')
    m.state()
    m.save()

Units are pixels, 16 are one block. North is the front. Every visible face gets its own texture island,
faces that touch other boxes lose their bevel and get a contact shadow, covered faces are left out.
"""
import math
import sys

import numpy as np

from .core import Canvas
from .materials import Edges, Material, Paint, brass, copper, cut, dark_steel, rounded, shifted, steel, void, windings, wood
from .preview import CORNERS, NORMAL, bounds, camera, element_transform, rotation_matrix

FACES = ('down', 'up', 'north', 'south', 'west', 'east')
SIDES = ('north', 'south', 'west', 'east')
AXES = 'xyz'
GLOW_DATA = {'block_light': 15, 'sky_light': 15}
OCT = math.sqrt(2) - 1


class Ref:
    """Texture from another mod or from Minecraft, used by id. Uv is in the usual 0 to 16 range."""

    def __init__(self, texture, uv=None, rotation=0):
        self.texture, self.uv, self.rotation = texture, uv, rotation


def as_paint(value):
    if value is None or isinstance(value, (Paint, Ref)):
        return value
    if isinstance(value, Material):
        return value.plate()
    if isinstance(value, str):
        return Ref(value)
    raise TypeError('not a paint: %r' % (value,))


def _spread(paint, axis='y', faces=None):
    """Resolves sides, ends and single faces to one paint per face."""
    faces = faces or {}
    ends = {'x': ('west', 'east'), 'y': ('down', 'up'), 'z': ('north', 'south')}[axis]
    result = {f: paint for f in FACES}
    if 'sides' in faces:
        result.update({f: faces['sides'] for f in FACES if f not in ends})
    if 'ends' in faces:
        result.update({f: faces['ends'] for f in ends})
    for f in FACES:
        if f in faces:
            result[f] = faces[f]
    unknown = set(faces) - set(FACES) - {'sides', 'ends'}
    if unknown:
        raise TypeError('unknown face %s' % sorted(unknown))
    return {f: as_paint(p) for f, p in result.items()}


class Box:
    def __init__(self, a, b, paints, rot=None, seed=0, glow=None, shade=None, solid=True, turns=None, ao=True, edges=None):
        a, b = np.array(a, dtype=float), np.array(b, dtype=float)
        self.a, self.b = np.minimum(a, b), np.maximum(a, b)
        self.paints = paints
        self.rot = rot
        self.seed = seed
        self.turns = turns or {}
        self.ao = ao
        self.edges = edges
        used = [p for p in paints.values() if isinstance(p, Paint)]
        self.glow = glow if glow is not None else bool(used) and all(p.glow for p in used)
        self.shade = shade if shade is not None else not self.glow
        self.clear = bool(used) and all(p.clear for p in used)
        self.solid = solid and not self.clear
        self.keep = False
        self.link()

    def link(self):
        self.matrix, self.origin = element_transform(self.rot)
        self.inverse = np.linalg.inv(self.matrix)
        corners = np.array([[(self.a, self.b)[i][0], (self.a, self.b)[j][1], (self.a, self.b)[k][2]] for i in (0, 1) for j in (0, 1) for k in (0, 1)])
        world = self.world(corners)
        self.low, self.high = world.min(axis=0), world.max(axis=0)

    def world(self, points):
        return (points - self.origin) @ self.matrix.T + self.origin

    def holds(self, points):
        local = (points - self.origin) @ self.inverse.T + self.origin
        return np.all((local > self.a + 1e-4) & (local < self.b - 1e-4), axis=-1)

    def ring(self, face):
        return np.array([[self.b[i] if c[i] else self.a[i] for i in range(3)] for c in CORNERS[face]])

    def moved(self, offset):
        offset = np.array(offset, dtype=float)
        rot = dict(self.rot, origin=[float(v) for v in np.array(self.rot['origin']) + offset]) if self.rot else None
        return self._copy(self.a + offset, self.b + offset, self.paints, rot, self.turns)

    def _copy(self, a, b, paints, rot, turns):
        other = Box(a, b, paints, rot, self.seed, self.glow, self.shade, True, turns, self.ao, self.edges)
        other.solid, other.clear, other.keep = self.solid, self.clear, self.keep
        return other

    def turned(self, steps, center=(8, 8, 8)):
        """Copy turned around the vertical axis in steps of 90 degrees, seen from above counter clockwise."""
        steps %= 4
        if not steps:
            return self
        m = np.round(rotation_matrix('y', 90 * steps))
        c = np.array(center, dtype=float)
        spin = lambda p: (np.array(p, dtype=float) - c) @ m.T + c
        rot = None
        if self.rot:
            axis = m @ np.array([1.0 if self.rot['axis'] == n else 0 for n in AXES])
            i = int(np.argmax(np.abs(axis)))
            rot = dict(self.rot, axis=AXES[i], angle=self.rot['angle'] * (1 if axis[i] > 0 else -1), origin=[float(v) for v in spin(self.rot['origin'])])
        a, b = spin(self.a), spin(self.b)
        paints, turns = {}, {}
        target = Box(a, b, {}, rot)
        for face, paint in self.paints.items():
            n = m @ np.array(NORMAL[face], dtype=float)
            new = next(f for f in FACES if np.allclose(NORMAL[f], n))
            paints[new] = paint
            start = spin(self.ring(face)[(4 - self.turns.get(face, 0) // 90) % 4])
            ring = target.ring(new)
            k = int(np.argmin([np.linalg.norm(p - start) for p in ring]))
            turns[new] = ((4 - k) % 4) * 90
        return self._copy(a, b, paints, rot, turns)


class Face:
    """One visible face with its painted island."""

    def __init__(self, box, name, paint):
        self.box, self.name, self.paint = box, name, paint
        self.canvas = None
        self.uv = None
        self.cull = None
        self.turn = box.turns.get(name, 0)


def _rot(value, center):
    """Accepts ('y', 45), ('y', 45, origin) or a full rotation."""
    if not value:
        return None
    if isinstance(value, dict):
        rot = dict(value)
    else:
        rot = {'angle': value[1], 'axis': value[0], 'origin': list(value[2]) if len(value) > 2 else [float(v) for v in center]}
    if rot['angle'] not in (-45, -22.5, 0, 22.5, 45):
        raise ValueError('Minecraft only allows element angles of 22.5 and 45 degrees, not %s' % rot['angle'])
    return rot if rot['angle'] else None


class Part:
    """One model file. Static parts go into the blockstate, moving parts are drawn by a renderer."""

    def __init__(self, machine, name, render_type=None, moving=False, ao=True):
        self.machine, self.name, self.render_type, self.moving, self.ao = machine, name, render_type, moving, ao
        self.boxes = []
        self.faces = None

    def box(self, a, b, paint=None, rot=None, seed=0, glow=None, shade=None, solid=True, turns=None, ao=True, axis='y', edges=None, **faces):
        """Box from corner a to corner b. Override faces by name, or with sides and ends. None leaves a face out.

        rot is (axis, angle) or (axis, angle, origin), without origin it turns around the middle of the box.
        """
        a, b = [float(v) for v in a], [float(v) for v in b]
        rot = _rot(rot, [(p + q) / 2 for p, q in zip(a, b)])
        box = Box(a, b, _spread(as_paint(paint), axis, faces), rot, seed, glow, shade, solid, turns, ao, edges)
        self.boxes.append(box)
        return box

    def column(self, w, y0, y1, paint, d=None, at=(8, 8), **options):
        """Upright box with a centered footprint."""
        d = w if d is None else d
        return self.box((at[0] - w / 2, y0, at[1] - d / 2), (at[0] + w / 2, y1, at[1] + d / 2), paint, **options)

    def _rod(self, axis, center, u, v, start, end):
        """Corners of a box along an axis. Center holds the two other coordinates in x y z order, u and v are sizes."""
        a, b = [0, 0, 0], [0, 0, 0]
        i = AXES.index(axis)
        others = [k for k in range(3) if k != i]
        a[i], b[i] = start, end
        for k, c, size in zip(others, center, (u, v)):
            a[k], b[k] = c - size / 2, c + size / 2
        return a, b

    def _turns(self, axis):
        """Turns the paint so its rows run along the axis in the same direction on all four long faces."""
        if axis == 'y':
            return {}
        if axis == 'x':
            return {'north': 270, 'south': 90, 'up': 90, 'down': 90}
        return {'west': 270, 'east': 90, 'up': 0, 'down': 180}

    def rod(self, axis, center, size, start, end, paint, ends=None, **options):
        """Square bar along x, y or z. The paint is made for a standing bar and gets turned with the axis."""
        u, v = size if isinstance(size, (tuple, list)) else (size, size)
        a, b = self._rod(axis, center, u, v, start, end)
        faces = {k: options.pop(k) for k in list(options) if k in FACES}
        return self.box(a, b, paint, turns=self._turns(axis), axis=axis, ends=paint if ends is None else ends, **faces, **options)

    def octagon(self, w, start, end, paint, axis='y', center=(8, 8), ends=None, close=(True, True), seed=0, **options):
        """Solid eight sided body. W is the distance between two flat sides."""
        paint = as_paint(paint)
        material = getattr(paint, 'material', None) or steel
        ends = as_paint(ends) if ends is not None else material.lid()
        side = w * OCT
        i = AXES.index(axis)
        names = {'x': ('west', 'east'), 'y': ('down', 'up'), 'z': ('north', 'south')}[axis]
        middle = [0, 0, 0]
        others = [k for k in range(3) if k != i]
        for k, c in zip(others, center):
            middle[k] = c
        middle[i] = (start + end) / 2
        result = []
        for n, (u, v, angle) in enumerate(((side, w, 0), (w, side, 0), (side, w, 45), (w, side, 45))):
            step = 0.012 * (3 - n)
            a, b = self._rod(axis, center, u, v, start - (step if close[0] else 0), end + (step if close[1] else 0))
            narrow = AXES[others[0]] if u < v else AXES[others[1]]
            hide = {'x': ('west', 'east'), 'y': ('down', 'up'), 'z': ('north', 'south')}[narrow]
            faces = {names[0]: ends if close[0] else None, names[1]: ends if close[1] else None, hide[0]: None, hide[1]: None}
            turns = dict(self._turns(axis))
            for name in names:
                turns[name] = self._cap_turn(name, AXES[others[1]] if u < v else AXES[others[0]])
            result.append(self.box(a, b, paint, rot=(axis, angle, middle) if angle else None, turns=turns, seed=seed, edges='tb', **faces, **options))
        return result

    def _cap_turn(self, face, along, sign=0):
        """Picks the turn that makes the paint of a cap run along the given axis, with a sign from top to bottom."""
        ring = Box((0, 0, 0), (1, 1, 1), {}).ring(face)
        for turn in (0, 90, 180, 270):
            i = (4 - turn // 90) % 4
            step = (ring[(i + 1) % 4] - ring[i])[AXES.index(along)]
            if step * sign > 0.5 or (not sign and abs(step) > 0.5):
                return turn
        return 0

    def ring(self, w, wall, start, end, paint, axis='y', center=(8, 8), inner=None, ends=None, close=(True, True), seed=0, **options):
        """Hollow eight sided wall. W is the outer width, wall the thickness."""
        paint = as_paint(paint)
        inner = as_paint(inner) if inner is not None else paint
        material = getattr(paint, 'material', None)
        ends = as_paint(ends) if ends is not None else (material.lip() if material else paint)
        side = w * OCT
        i = AXES.index(axis)
        others = [k for k in range(3) if k != i]
        names = {'x': ('west', 'east'), 'y': ('down', 'up'), 'z': ('north', 'south')}
        middle = [0, 0, 0]
        for k, c in zip(others, center):
            middle[k] = c
        middle[i] = (start + end) / 2
        result = []
        for angle in (0, 45):
            for k, sign in ((0, -1), (0, 1), (1, -1), (1, 1)):
                shift = [0, 0]
                shift[k] = sign * (w - wall) / 2
                size = [wall, side] if k == 0 else [side, wall]
                lift = 0.012 if angle else 0
                a, b = self._rod(axis, (center[0] + shift[0], center[1] + shift[1]), size[0], size[1], start - (lift if close[0] else 0), end + (lift if close[1] else 0))
                out = names[AXES[others[k]]][0 if sign < 0 else 1]
                back = names[AXES[others[k]]][1 if sign < 0 else 0]
                flat = names[AXES[others[1 - k]]]
                faces = {out: paint, back: inner, flat[0]: None, flat[1]: None, names[axis][0]: ends if close[0] else None, names[axis][1]: ends if close[1] else None}
                turns = dict(self._turns(axis))
                for name in names[axis]:
                    turns[name] = self._cap_turn(name, AXES[others[k]], -sign)
                result.append(self.box(a, b, None, rot=(axis, angle, middle) if angle else None, turns=turns, seed=seed, edges=options.get('edges', 'tb'), **faces,
                                       **{n: v for n, v in options.items() if n != 'edges'}))
        return result

    def disc(self, w, at, paint, axis='y', center=(8, 8), side=None, rim=0, seed=0):
        """Flat round face, one quad with cut corners. Side is the direction it looks, up by default."""
        side = side or {'x': 'east', 'y': 'up', 'z': 'south'}[axis]
        a, b = self._rod(axis, center, w, w, at, at)
        return self.box(a, b, None, seed=seed, solid=False, ao=False, **{side: rounded(as_paint(paint), rim)})

    def bore(self, box, face='down', size=6, depth=2, x=None, y=None, wall=None, floor=None, round=False):
        """Real hole in a face of an unrotated box, by default 6 by 6 pixels on the center line of the block for a Create shaft."""
        ring = box.ring(face)
        p0, du, dv = ring[0], ring[3] - ring[0], ring[1] - ring[0]
        fw, fh = np.linalg.norm(du), np.linalg.norm(dv)
        du, dv, n = du / fw, dv / fh, np.array(NORMAL[face], dtype=float)
        middle = np.array([8.0, 8.0, 8.0]) - p0
        x = float(middle @ du) - size / 2 if x is None else (fw - size + x + 1 if x < 0 else x)
        y = float(middle @ dv) - size / 2 if y is None else (fh - size + y + 1 if y < 0 else y)
        if x != int(x) or y != int(y) or x < 0 or y < 0 or x + size > fw or y + size > fh:
            raise ValueError('hole at %s, %s with size %s does not fit on whole pixels of a %s by %s face' % (x, y, size, fw, fh))
        box.paints[face] = box.paints[face] + cut(size, int(x), int(y), round)
        wall, floor = as_paint(wall or dark_steel.dark(-3)), as_paint(floor or void())
        corner = p0 + du * x + dv * y
        name = lambda v: next(f for f in FACES if np.allclose(NORMAL[f], v))
        deep = -n * depth
        quads = [(corner + deep, corner + deep + du * size + dv * size, n, floor)]
        quads += [(corner, corner + deep + dv * size, du, wall), (corner + du * size, corner + du * size + deep + dv * size, -du, wall)]
        quads += [(corner, corner + deep + du * size, dv, wall), (corner + dv * size, corner + dv * size + deep + du * size, -dv, wall)]
        for a, b, look, paint in quads:
            new = self.box(a, b, None, solid=False, ao=False, **{name(look): paint})
            new.keep = True

    def facet(self, boxes, direction):
        """Box and face of one side of an upright octagon or ring, for decals. Directions are n ne e se s sw w nw."""
        solid = {'n': (0, 'north'), 's': (0, 'south'), 'w': (1, 'west'), 'e': (1, 'east'), 'nw': (2, 'north'), 'se': (2, 'south'), 'ne': (3, 'east'), 'sw': (3, 'west')}
        hollow = {'w': (0, 'west'), 'e': (1, 'east'), 'n': (2, 'north'), 's': (3, 'south'), 'sw': (4, 'west'), 'ne': (5, 'east'), 'nw': (6, 'north'), 'se': (7, 'south')}
        index, face = (solid if len(boxes) == 4 else hollow)[direction]
        return boxes[index], face

    def shaft(self, axis='y', start=0, end=16, center=(8, 8)):
        """Create shaft, 4 by 4 pixels, textured by id. Use it in item models and for fixed shaft stubs."""
        a, b = self._rod(axis, center, 4, 4, start, end)
        low, high = start % 16, start % 16 + (end - start)
        if high > 16:
            low, high = 0, min(16, end - start)
        turns = {'x': {'north': 90, 'south': 90, 'up': 90, 'down': 90}, 'z': {'west': 90, 'east': 90}}.get(axis, {})
        ends = {'x': ('west', 'east'), 'y': ('down', 'up'), 'z': ('north', 'south')}[axis]
        faces = {f: Ref('create:block/axis_top', [6, 6, 10, 10]) if f in ends else Ref('create:block/axis', [6, low, 10, high], turns.get(f, 0)) for f in FACES}
        return self.box(a, b, None, **faces)

    def cog(self, center=(8, 8, 8), axis='y', w=18, teeth=8, thickness=3, paint=None, hub=None):
        """Cogwheel with eight or sixteen teeth around a shaft."""
        paint = as_paint(paint or wood)
        hub = as_paint(hub or (paint.material.cap() if getattr(paint, 'material', None) else paint))
        i = AXES.index(axis)
        side = [c for k, c in enumerate(center) if k != i]
        mid = center[i]
        angles = (0, 45) if teeth == 8 else (0, 22.5, 45, -22.5)
        for n, angle in enumerate(angles):
            for u, v in ((w, 3), (3, w)):
                lift = 0.01 * (n * 2 + (u > v))
                a, b = self._rod(axis, side, u, v, mid - thickness / 2 + lift, mid + thickness / 2 - lift)
                self.box(a, b, paint, rot=(axis, angle, center) if angle else None, turns=self._turns(axis))
        self.rod(axis, side, w * 0.66, mid - thickness / 2 - 0.06, mid + thickness / 2 + 0.06, paint, ends=hub)
        self.rod(axis, side, 8, mid - thickness / 2 - 0.5, mid + thickness / 2 + 0.5, paint, ends=hub)

    def flange(self, axis, center, w, at, thickness, paint=None, round=False, **options):
        """Square or eight sided plate across an axis, starting at a position."""
        paint = as_paint(paint or brass)
        if round:
            return self.octagon(w, at, at + thickness, paint, axis, center, **options)
        return [self.rod(axis, center, w, at, at + thickness, paint, **options)]

    def stub(self, side, start, w=6, collar=8, paint=None, center=(8, 8), length=1.5, end=None, inside=None):
        """Open pipe stub from start to the block border on one side. Create pipes are 8 wide and leave the middle of a side."""
        material = paint or copper
        axis = {'west': 'x', 'east': 'x', 'down': 'y', 'up': 'y', 'north': 'z', 'south': 'z'}[side]
        far = side in ('east', 'up', 'south')
        end = end if end is not None else (16 if far else 0)
        lip = end - length if far else end + length
        wall = 1.5
        self.octagon(w, min(start, lip), max(start, lip), material.facet(0), axis, center, close=(far, not far))
        self.ring(collar, wall, min(lip, end), max(lip, end), material.plate(), axis, center, inner=material.dark(-2))
        a, b = self._rod(axis, center, collar - wall * 2, collar - wall * 2, lip, lip)
        self.box(a, b, None, solid=False, ao=False, **{side: inside or void()})

    def coil(self, axis, center, w, start, end, paint=None, plate=None, plate_w=None, plate_t=1, round=True):
        """Winding between two end plates."""
        paint = as_paint(paint or windings())
        plate = as_paint(plate or dark_steel)
        plate_w = plate_w or w + 2
        a, b = start + plate_t, end - plate_t
        if round:
            self.octagon(w, a, b, paint, axis, center, ends=plate, close=(False, False))
            self.octagon(plate_w, start, a, plate, axis, center)
            self.octagon(plate_w, b, end, plate, axis, center)
        else:
            self.rod(axis, center, w, a, b, paint, ends=plate)
            self.rod(axis, center, plate_w, start, a, plate)
            self.rod(axis, center, plate_w, b, end, plate)

    def piston(self, axis, center, start, end, rod_w=3, head_w=8, head=3, rod=None, paint=None, flip=False):
        """Rod with a head at the far end, or at the near end with flip."""
        rod = as_paint(rod or steel.round())
        paint = as_paint(paint or brass)
        if flip:
            self.rod(axis, center, head_w, start, start + head, paint)
            self.rod(axis, center, rod_w, start + head, end, rod)
        else:
            self.rod(axis, center, rod_w, start, end - head, rod)
            self.rod(axis, center, head_w, end - head, end, paint)

    def frame(self, a, b, t, paint, seed=0):
        """Hollow frame of twelve beams with thickness t."""
        (x0, y0, z0), (x1, y1, z1) = a, b
        for x in (x0, x1 - t):
            for z in (z0, z1 - t):
                self.box((x, y0, z), (x + t, y1, z + t), paint, seed=seed)
        for y in (y0, y1 - t):
            for z in (z0, z1 - t):
                self.box((x0 + t, y, z), (x1 - t, y + t, z + t), paint, seed=seed)
            for x in (x0, x1 - t):
                self.box((x, y, z0 + t), (x + t, y + t, z1 - t), paint, seed=seed)

    def legs(self, a, b, t, paint, seed=0):
        """Four posts in the corners of a box."""
        (x0, y0, z0), (x1, y1, z1) = a, b
        for x in (x0, x1 - t):
            for z in (z0, z1 - t):
                self.box((x, y0, z), (x + t, y1, z + t), paint, seed=seed)

    def studs(self, points, y, paint=None, size=1, height=0.5):
        """Raised bolt heads on a horizontal surface at (x, z) points."""
        paint = as_paint(paint or brass)
        for x, z in points:
            self.box((x - size / 2, y, z - size / 2), (x + size / 2, y + height, z + size / 2), paint, down=None, ao=False)

    def decal(self, box, face, x, y, w, h, paint, lift=0.03, glow=None, depth=None):
        """Thin plate on the face of an unrotated or rotated box. X and y are pixels from the upper left corner.

        With depth the plate becomes a small raised box, for buttons, lamps and nameplates.
        """
        ring = box.ring(face)
        i = (4 - box.turns.get(face, 0) // 90) % 4
        p0 = ring[i]
        du, dv = ring[(i + 3) % 4] - p0, ring[(i + 1) % 4] - p0
        fw, fh = np.linalg.norm(du), np.linalg.norm(dv)
        du, dv = du / fw, dv / fh
        x = (fw - w) / 2 if x is None else (fw - w + x + 1 if x < 0 else x)
        y = (fh - h) / 2 if y is None else (fh - h + y + 1 if y < 0 else y)
        n = np.array(NORMAL[face], dtype=float)
        a = p0 + du * x + dv * y
        b = a + du * w + dv * h + n * (depth or 0)
        a = a + n * (0 if depth else lift)
        b = b + n * (0 if depth else lift)
        back = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east', 'up': 'down', 'down': 'up'}[face]
        paints = {f: None for f in FACES} if not depth else {f: paint for f in FACES if f != back}
        paints[face] = paint
        paints[back] = None
        new = Box(a, b, {f: as_paint(p) for f, p in paints.items()}, box.rot, 0, glow, None, bool(depth), {face: box.turns.get(face, 0)}, bool(depth))
        self.boxes.append(new)
        return new

    def around(self, build, times=4, start=0):
        """Calls build(part) once and repeats the new boxes around the block center in steps of 90 degrees."""
        before = len(self.boxes)
        build(self)
        fresh = self.boxes[before:]
        del self.boxes[before:]
        for k in range(times):
            step = start + k * (4 // times if times in (1, 2, 4) else 1)
            self.boxes += [box.turned(step) for box in fresh]

    def move(self, offset, since=0):
        """Moves all boxes, or only those added after an index from len(part.boxes)."""
        self.boxes[since:] = [box.moved(offset) for box in self.boxes[since:]]

    def radius(self, axis='y', center=(8, 8)):
        """Largest distance of any corner from a spin axis. A spinning part must fit into its housing at every angle."""
        i = AXES.index(axis)
        others = [k for k in range(3) if k != i]
        reach = 0
        for box in self.boxes:
            corners = np.array([[(box.a, box.b)[p][0], (box.a, box.b)[q][1], (box.a, box.b)[r][2]] for p in (0, 1) for q in (0, 1) for r in (0, 1)])
            flat = box.world(corners)[:, others] - np.array(center, dtype=float)
            reach = max(reach, float(np.sqrt((flat ** 2).sum(axis=1)).max()))
        return reach

    def _near(self, points, boxes):
        low, high = points.min(axis=0) - 2.6, points.max(axis=0) + 2.6
        return [o for o in boxes if np.all(o.high > low) and np.all(o.low < high)]

    @staticmethod
    def _any(points, boxes):
        flat = points.reshape(-1, 3)
        hit = np.zeros(len(flat), dtype=bool)
        for o in boxes:
            hit |= o.holds(flat)
        return hit.reshape(points.shape[:-1])

    def bake(self):
        if self.faces is not None:
            return self.faces
        self.faces = []
        solids = [b for b in self.boxes if b.solid]
        self.air = self._air(solids)
        for box in self.boxes:
            for name in FACES:
                paint = box.paints.get(name)
                if paint is None:
                    continue
                face = self._bake(box, name, paint, solids)
                if face:
                    self.faces.append(face)
        self._lint()
        self._leaks(solids)
        return self.faces

    def _air(self, solids, cell=0.5):
        """Flood fill from outside. Returns a test for points that can be seen, closed cavities are not."""
        if not solids:
            return lambda points: np.ones(points.shape[:-1], dtype=bool)
        low = np.floor(np.min([b.low for b in solids], axis=0)) - 1.5 - np.array([0.137, 0.113, 0.159])
        size = np.ceil((np.max([b.high for b in solids], axis=0) + 1.8 - low) / cell).astype(int)
        full = np.zeros(size, dtype=bool)
        for box in solids:
            a = np.clip(np.floor((box.low - low) / cell).astype(int), 0, size)
            b = np.clip(np.ceil((box.high - low) / cell).astype(int), 0, size)
            axes = [low[k] + (np.arange(a[k], b[k]) + 0.5) * cell for k in range(3)]
            spots = np.stack(np.meshgrid(*axes, indexing='ij'), axis=-1)
            full[a[0]:b[0], a[1]:b[1], a[2]:b[2]] |= box.holds(spots)
        free = np.zeros(size, dtype=bool)
        free[0], free[-1], free[:, 0], free[:, -1], free[:, :, 0], free[:, :, -1] = (True,) * 6
        count = 0
        while free.sum() != count:
            count = free.sum()
            for _ in range(6):
                free = self._grow(free) & ~full
        free = self._grow(free, True)

        def seen(points):
            index = np.floor((points - low) / cell).astype(int)
            inside = np.all((index >= 0) & (index < size), axis=-1)
            index = np.clip(index, 0, size - 1)
            return ~inside | free[index[..., 0], index[..., 1], index[..., 2]]
        return seen

    @staticmethod
    def _grow(grid, corners=False):
        out = grid.copy()
        for axis in range(3):
            source = out.copy() if corners else grid
            first, last = [slice(None)] * 3, [slice(None)] * 3
            first[axis], last[axis] = slice(1, None), slice(None, -1)
            first, last = tuple(first), tuple(last)
            out[first] |= source[last]
            out[last] |= source[first]
        return out

    def _leaks(self, solids):
        """Finds left out faces that are still visible, you would look into the box through them."""
        patches = [Box(o.a - 0.04, o.b + 0.04, {}, o.rot) for o in self.boxes if not o.solid and not o.clear]
        for i, box in enumerate(self.boxes):
            if not box.solid or box.keep:
                continue
            for name in FACES:
                if box.paints.get(name) is not None:
                    continue
                ring = box.ring(name)
                p0, pu, pv = ring[0], ring[3], ring[1]
                w, h = float(np.linalg.norm(pu - p0)), float(np.linalg.norm(pv - p0))
                if w < 0.05 or h < 0.05:
                    continue
                us, vs = (np.linspace(0.06, n - 0.06, max(2, int(n / 0.45))) if n > 0.12 else np.array([n / 2]) for n in (w, h))
                uu, vv = np.meshgrid(us, vs)
                spots = box.world(p0 + uu[..., None] * (pu - p0) / w + vv[..., None] * (pv - p0) / h)
                n = box.matrix @ np.array(NORMAL[name], dtype=float)
                spots = spots + n / np.linalg.norm(n) * 0.03
                others = [o for o in solids if o is not box] + patches
                open_spots = ~self._any(spots, self._near(spots.reshape(-1, 3), others)) & self.air(spots)
                if name == 'down' and box.rot is None and abs(box.a[1]) < 1e-6 and not self.moving:
                    continue
                if open_spots.sum() >= max(1, 0.02 * open_spots.size):
                    print('WARNING %s/%s: %s of box %d at %s is left out but visible, let the builder hide faces for you'
                          % (self.machine.id, self.name, name, i, [round(float(v), 1) for v in np.concatenate([box.a, box.b])]), file=sys.stderr)

    def _bake(self, box, name, paint, solids):
        face = Face(box, name, paint)
        turn = paint.rotation if isinstance(paint, Ref) else face.turn
        ring = box.ring(name)
        i = (4 - turn // 90) % 4
        p0, pu, pv = ring[i], ring[(i + 3) % 4], ring[(i + 1) % 4]
        w, h = float(np.linalg.norm(pu - p0)), float(np.linalg.norm(pv - p0))
        if w < 1e-4 or h < 1e-4:
            return None
        cw, ch = max(1, math.ceil(w - 1e-6)), max(1, math.ceil(h - 1e-6))
        ox, oy = (cw - w) / 2, (ch - h) / 2
        us = np.clip(np.arange(cw) + 0.5 - ox, min(0.05, w / 2), max(w - 0.05, w / 2))
        vs = np.clip(np.arange(ch) + 0.5 - oy, min(0.05, h / 2), max(h - 0.05, h / 2))
        du, dv = (pu - p0) / w, (pv - p0) / h
        point = lambda u, v: box.world(p0 + np.asarray(u)[..., None] * du + np.asarray(v)[..., None] * dv)
        unit = lambda v: v / np.linalg.norm(v)
        n = unit(box.matrix @ np.array(NORMAL[name], dtype=float))
        tu, tv = unit(box.matrix @ du), unit(box.matrix @ dv)
        uu, vv = np.meshgrid(us, vs)
        grid = point(uu, vv)
        others = [o for o in (self.boxes if box.clear else solids) if o is not box and (o.solid or o.clear)]
        near = self._near(grid.reshape(-1, 3), others)
        covered = np.ones(grid.shape[:2], dtype=bool)
        for su in (-0.3, 0.3):
            for sv in (-0.3, 0.3):
                spot = point(np.clip(uu + su, 0.02, max(0.02, w - 0.02)), np.clip(vv + sv, 0.02, max(0.02, h - 0.02)))
                covered &= self._any(spot + n * 0.03, near)
        covered |= ~self.air(grid + n * 0.3)
        if box.keep:
            covered[:] = False
        if covered.all():
            return None
        face.normal, face.grid, face.covered = n, grid, covered
        if box.rot is None:
            axis = int(np.argmax(np.abs(NORMAL[name])))
            sign = NORMAL[name][axis]
            level = (box.b if sign > 0 else box.a)[axis]
            flat = [k for k in range(3) if k != axis]
            if abs(level - (16 if sign > 0 else 0)) < 1e-6 and all(box.a[k] >= -1e-6 and box.b[k] <= 16 + 1e-6 for k in flat):
                face.cull = name
        if isinstance(paint, Ref):
            return face
        if paint.picture is not None:
            face.canvas = paint.picture
            face.offset = (0, 0, paint.picture.w, paint.picture.h)
            return face
        face.offset = (ox, oy, w, h)
        solid = [o for o in near if o.solid]
        edges = Edges(cw, ch, 'tblr' if box.edges is None else box.edges)
        if box.ao:
            same = [o for o in solid if self._same(o, name, paint)]
            rims = {
                't': (edges.t, point(us, np.zeros(cw)) - tv * 0.6), 'b': (edges.b, point(us, np.full(cw, h)) + tv * 0.6),
                'l': (edges.l, point(np.zeros(ch), vs) - tu * 0.6), 'r': (edges.r, point(np.full(ch, w), vs) + tu * 0.6),
            }
            for mask, points in rims.values():
                mask &= ~(self._any(points - n * 0.5, same) | self._any(points + n * 0.5, solid))
        canvas = paint(cw, ch, box.seed, edges, mirror=tu[1] > 0.6)
        if box.ao and self.ao and paint.ao and solid:
            self._contact(canvas, grid, covered, n, tu, tv, solid)
        face.canvas = canvas
        return face

    @staticmethod
    def _same(other, name, paint):
        mine = getattr(paint, 'material', None)
        for p in other.paints.values():
            theirs = getattr(p, 'material', None)
            if p is paint or (mine is not None and mine is theirs):
                return True
        return False

    def _contact(self, canvas, grid, covered, n, tu, tv, solid):
        """Darkens pixels next to other boxes by one or two shades, more below an overhang."""
        up = self._any(grid + n * 0.6 - tv, solid)
        down = self._any(grid + n * 0.6 + tv, solid)
        left = self._any(grid + n * 0.6 - tu, solid)
        right = self._any(grid + n * 0.6 + tu, solid)
        steps = (up | down | left | right).astype(int)
        if abs(n[1]) < 0.7:
            steps += up
            wide = self._any(grid + n * 1.6 - tv * 2, solid) & ~up
            steps = np.maximum(steps, wide.astype(int))
        steps[covered] = 0
        for y, x in zip(*np.nonzero(steps)):
            if canvas.px[y, x, 3]:
                canvas.px[y, x, :3] = shifted(canvas.px[y, x, :3], -int(steps[y, x]))

    def _lint(self):
        faces = [f for f in self.faces if f.normal is not None]
        for i, f in enumerate(faces):
            for g in faces[i + 1:]:
                if f.box is g.box or float(np.dot(f.normal, g.normal)) < 0.9999:
                    continue
                if abs(float(np.dot(f.grid[0, 0] - g.grid[0, 0], f.normal))) > 0.004:
                    continue
                probe = Box(g.box.a - 0.02, g.box.b + 0.02, {}, g.box.rot)
                inner = f.grid[~f.covered]
                hits = int(probe.holds(inner).sum()) if len(inner) else 0
                if hits > 2 and not (f.canvas is not None and g.canvas is not None and f.paint.name == g.paint.name and f.box.clear):
                    print('WARNING %s/%s: %s of box %d and box %d share a plane on %d pixels, they will flicker'
                          % (self.machine.id, self.name, f.name, self.boxes.index(f.box), self.boxes.index(g.box), hits), file=sys.stderr)
        for i, box in enumerate(self.boxes):
            if box.a.min() < -16 or box.b.max() > 32:
                raise ValueError('%s/%s: box %d leaves the allowed range of -16 to 32: %s %s' % (self.machine.id, self.name, i, box.a, box.b))


def _number(value):
    value = round(float(value), 4)
    return int(value) if value == int(value) else value


class Machine:
    """All models of one block that share a texture sheet."""

    def __init__(self, g, id, sheet=16, particle=None, folder=None):
        self.g, self.id, self.min_sheet = g, id, sheet
        self.folder = folder or 'block/' + id
        self.parts = {}
        self.items = None
        self.item_shape = None
        self.states = None
        self.texture = 'atomworks:' + self.folder
        self.particle = particle

    def part(self, name='block', render_type=None, moving=None, ao=True):
        """New model file. Render_type is cutout or translucent. Everything except block and glass counts as moving."""
        if moving is None:
            moving = name not in ('block', 'glass')
        if name in self.parts:
            raise ValueError('part %s exists' % name)
        self.parts[name] = Part(self, name, render_type, moving, ao)
        return self.parts[name]

    def model_id(self, name):
        return 'atomworks:block/%s/%s' % (self.id, name)

    def item(self, *parts, extra=None, scale=1.0, rotation=(30, 225, 0)):
        """Item model from parts. Use a name or (name, (dx, dy, dz)). Extra is a function that adds boxes, for example a shaft."""
        self.items = [(p, (0, 0, 0)) if isinstance(p, str) else p for p in parts]
        self.item_shape = (extra, scale, rotation)

    def state(self, kind='single', parts=None, name=None):
        """Writes the blockstate with all static parts. Kinds: single, horizontal, facing, axis, horizontal_axis."""
        self.states = (kind, parts, name)

    def save(self):
        everything = list(self.parts.values())
        merged = None
        if self.items:
            extra, scale, rotation = self.item_shape
            merged = Part(self, 'item', moving=True)
            if extra:
                extra(merged)
                everything.append(merged)
        faces = [f for p in everything for f in p.bake()]
        size = self._pack(faces)
        self._crumbs()
        for p in self.parts.values():
            self.g.asset('models/%s/%s' % (self.folder, p.name), self._model(p.bake(), size, p.render_type))
        if self.items:
            self._item(merged, extra, size, scale, rotation)
        if self.states:
            self._state()
        print('  %s: sheet %d, %d%% used' % (self.id, size, math.ceil(self.used * 100)))
        for p in self.parts.values():
            layer = self.layer(p.bake(), p.render_type) or 'solid'
            swing = ', swing radius x %.1f y %.1f z %.1f' % (p.radius('x'), p.radius('y'), p.radius('z')) if p.moving else ''
            print('    %s: %d boxes, %d faces, %s%s' % (p.name, len({id(f.box) for f in p.bake()}), len(p.bake()), layer, swing))
        return size

    def _crumbs(self):
        """Tile for the particles of a broken block, taken from the first material."""
        if self.particle is None:
            paints = [p for part in self.parts.values() for box in part.boxes for p in box.paints.values() if p is not None]
            first = next((p for p in paints if isinstance(p, Ref) or p.material), None)
            self.particle = first.material.plate(bevel=0) if isinstance(first, Paint) else first
        paint = as_paint(self.particle)
        if isinstance(paint, Ref):
            return
        if paint is None:
            paint = steel.plate(bevel=0)
        self.g.texture(self.folder + '_particle', paint(16, 16))

    def _crumb_id(self):
        paint = as_paint(self.particle)
        return paint.texture if isinstance(paint, Ref) else self.texture + '_particle'

    def _textures(self):
        return {'particle': self._crumb_id(), **({'0': self.texture} if self.painted else {})}

    def _pack(self, faces):
        islands = {}
        for f in faces:
            if f.canvas is None:
                continue
            key = (f.canvas.w, f.canvas.h, f.canvas.px.tobytes())
            islands.setdefault(key, []).append(f)
        order = sorted(islands, key=lambda k: (-max(k[0], k[1]), -k[0] * k[1], k[2]))
        area = sum(k[0] * k[1] for k in order)
        for size in (16, 32, 64, 128):
            if size < self.min_sheet or area > size * size:
                continue
            spots = self._fit(order, size)
            if spots is not None:
                break
        else:
            raise ValueError('%s needs more than one sheet of 128 pixels, use fewer unique faces' % self.id)
        sheet = Canvas(size, size)
        for key, (x, y) in spots.items():
            first = islands[key][0].canvas
            sheet.px[y:y + first.h, x:x + first.w] = first.px
            for f in islands[key]:
                ox, oy, w, h = f.offset
                k = 16 / size
                f.uv = [_number((x + ox) * k), _number((y + oy) * k), _number((x + ox + w) * k), _number((y + oy + h) * k)]
        self.used = area / (size * size)
        self._bleed(sheet, spots)
        self.sheet, self.painted = sheet, bool(islands)
        if islands:
            self.g.texture(self.folder, sheet)
        return size

    @staticmethod
    def _fit(order, size):
        taken = np.zeros((size, size), dtype=np.int32)
        spots = {}
        for key in order:
            w, h = key[0], key[1]
            if w > size or h > size:
                return None
            total = np.zeros((size + 1, size + 1), dtype=np.int32)
            total[1:, 1:] = taken.cumsum(axis=0).cumsum(axis=1)
            free = total[h:, w:] - total[:-h, w:] - total[h:, :-w] + total[:-h, :-w] == 0
            ys, xs = np.nonzero(free)
            if not len(ys):
                return None
            best = int(np.argmin(np.maximum(ys + h, xs + w) * 1000 + ys + xs))
            y, x = int(ys[best]), int(xs[best])
            taken[y:y + h, x:x + w] = 1
            spots[key] = (x, y)
        return spots

    @staticmethod
    def _bleed(sheet, spots):
        """Repeats island borders into two unused pixels, so mipmaps stay clean at a distance."""
        used = np.zeros((sheet.h, sheet.w), dtype=bool)
        for key, (x, y) in spots.items():
            used[y:y + key[1], x:x + key[0]] = True
        filled = used & (sheet.px[..., 3] == 255)
        blocked = used & ~filled
        for _ in range(2):
            before = filled.copy()
            for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
                source = np.roll(before, (dy, dx), axis=(0, 1))
                if dy == 1:
                    source[0] = False
                elif dy == -1:
                    source[-1] = False
                elif dx == 1:
                    source[:, 0] = False
                else:
                    source[:, -1] = False
                fresh = source & ~filled & ~blocked
                sheet.px[fresh] = np.roll(sheet.px, (dy, dx), axis=(0, 1))[fresh]
                filled = filled | fresh

    def _elements(self, faces, textures, offset=(0, 0, 0)):
        elements, index = [], {}
        for f in faces:
            box = f.box
            if id(box) not in index:
                e = {'from': [_number(v + o) for v, o in zip(box.a, offset)], 'to': [_number(v + o) for v, o in zip(box.b, offset)]}
                if box.rot:
                    rot = {'angle': box.rot['angle'], 'axis': box.rot['axis'], 'origin': [_number(v + o) for v, o in zip(box.rot['origin'], offset)]}
                    if box.rot.get('rescale'):
                        rot['rescale'] = True
                    e['rotation'] = rot
                if not box.shade:
                    e['shade'] = False
                if box.glow:
                    e['neoforge_data'] = dict(GLOW_DATA)
                e['faces'] = {}
                index[id(box)] = e
                elements.append(e)
            e = index[id(box)]
            if isinstance(f.paint, Ref):
                key = next((k for k, v in textures.items() if v == f.paint.texture and k != 'particle'), None)
                if key is None:
                    key = str(len(textures))
                    textures[key] = f.paint.texture
                face = {'uv': f.paint.uv, 'texture': '#' + key} if f.paint.uv else {'texture': '#' + key}
                turn = f.paint.rotation
            else:
                face = {'uv': f.uv, 'texture': '#0'}
                turn = f.turn
            if turn:
                face['rotation'] = turn
            if f.cull and not any(offset):
                face['cullface'] = f.cull
            if isinstance(f.paint, Paint) and f.paint.glow and not box.glow:
                face['neoforge_data'] = dict(GLOW_DATA)
            e['faces'][f.name] = face
        return elements

    @staticmethod
    def layer(faces, render_type=None):
        """Picks cutout or translucent from the alpha of the painted faces."""
        if render_type:
            return render_type
        found = None
        for f in faces:
            if f.canvas is None:
                continue
            alpha = f.canvas.px[..., 3]
            if ((alpha > 0) & (alpha < 255)).any():
                return 'translucent'
            if (alpha == 0).any():
                found = 'cutout_mipped'
        return found

    def _model(self, faces, size, render_type):
        textures = self._textures()
        elements = self._elements(faces, textures)
        render_type = self.layer(faces, render_type)
        model = {'parent': 'minecraft:block/block'}
        if render_type:
            model['render_type'] = 'minecraft:' + render_type
        model.update({'textures': textures, 'elements': elements})
        return model

    def _item(self, merged, extra, size, scale, rotation):
        textures = self._textures()
        elements, kind = [], None
        for name, offset in self.items:
            part = self.parts[name]
            elements += [e for e in self._elements(part.bake(), textures, offset)]
            layer = self.layer(part.bake(), part.render_type)
            if layer and kind != 'translucent':
                kind = layer
        if extra:
            elements = self._elements(merged.bake(), textures) + elements
        for e in elements:
            for face in e['faces'].values():
                face.pop('cullface', None)
        elements.sort(key=lambda e: 1 if self._see_through(e, size) else 0)
        model = {'parent': 'minecraft:block/block'}
        if kind:
            model['render_type'] = 'minecraft:' + kind
        model.update({'textures': textures, 'elements': elements})
        display = self._display(elements, scale, rotation)
        if display:
            model['display'] = display
        self.g.asset('models/%s/item' % self.folder, model)
        self.g.block_item(self.id, '%s/item' % self.folder)

    def _see_through(self, element, size):
        for face in element['faces'].values():
            if face['texture'] != '#0':
                continue
            u0, v0, u1, v1 = [int(round(v * size / 16)) for v in face['uv']]
            alpha = self.sheet.px[v0:max(v1, v0 + 1), u0:max(u1, u0 + 1), 3]
            return bool(((alpha > 0) & (alpha < 255)).any())
        return False

    def _display(self, elements, scale, rotation):
        """Centers and shrinks tall or wide models, the same angles as block/block."""
        points = []
        for e in elements:
            box = Box(e['from'], e['to'], {}, e.get('rotation'))
            points += [box.low, box.high]
        low, high = np.min(points, axis=0), np.max(points, axis=0)
        if low.min() >= -1.01 and high.max() <= 17.01 and scale == 1.0 and tuple(rotation) == (30, 225, 0):
            return None
        middle = (low + high) / 2 - 8
        view = rotation_matrix('x', rotation[0]) @ rotation_matrix('y', rotation[1]) @ rotation_matrix('z', rotation[2])
        corners = np.array([[x, y, z] for x in (low[0], high[0]) for y in (low[1], high[1]) for z in (low[2], high[2])]) - 8
        seen = corners @ view.T
        span = max(seen[:, 0].max() - seen[:, 0].min(), seen[:, 1].max() - seen[:, 1].min())
        fit = min(0.625, 15.4 / span) * scale
        factor = min(1.0, 16 / max(high - low)) * scale
        center = (seen.min(axis=0) + seen.max(axis=0)) / 2
        entry = lambda r, t, s: {'rotation': [_number(v) for v in r], 'translation': [_number(v) for v in t], 'scale': [_number(s)] * 3}

        def held(r, t, s):
            m = rotation_matrix('x', r[0]) @ rotation_matrix('y', r[1]) @ rotation_matrix('z', r[2])
            return entry(r, np.array(t, dtype=float) - m @ (middle * s * factor), s * factor)
        return {
            'gui': entry(rotation, (-center[0] * fit, -center[1] * fit, 0), fit),
            'ground': held((0, 0, 0), (0, 3, 0), 0.25),
            'fixed': held((0, 0, 0), (0, 0, 0), 0.5),
            'thirdperson_righthand': held((75, 45, 0), (0, 2.5, 0), 0.375),
            'firstperson_righthand': held((0, 45, 0), (0, 0, 0), 0.4),
            'firstperson_lefthand': held((0, 225, 0), (0, 0, 0), 0.4),
        }

    def _state(self):
        kind, parts, name = self.states
        id = name or self.id
        parts = parts or [n for n, p in self.parts.items() if not p.moving]
        turns = {
            'single': {'': {}},
            'horizontal': {'facing=north': {}, 'facing=east': {'y': 90}, 'facing=south': {'y': 180}, 'facing=west': {'y': 270}},
            'facing': {'facing=north': {}, 'facing=east': {'y': 90}, 'facing=south': {'y': 180}, 'facing=west': {'y': 270},
                       'facing=up': {'x': 270}, 'facing=down': {'x': 90}},
            'axis': {'axis=y': {}, 'axis=z': {'x': 90}, 'axis=x': {'x': 90, 'y': 90}},
            'horizontal_axis': {'axis=z': {}, 'axis=x': {'y': 90}},
        }[kind]
        if len(parts) == 1:
            self.g.blockstate(id, {when: dict(model=self.model_id(parts[0]), **turn) for when, turn in turns.items()})
            return
        rules = []
        for part in parts:
            for when, turn in turns.items():
                rule = {'apply': dict(model=self.model_id(part), **turn)}
                if when:
                    key, value = when.split('=')
                    rule = {'when': {key: value}, **rule}
                rules.append(rule)
        self.g.multipart(id, rules)
