"""Beam pipe, the vacuum tube of the accelerator ring. Straight and corner pieces, with legs when it stands on something solid.

The other ring blocks import the flange and the glass from here, so all of them fit together.
"""
from art.materials import *
from art.model import Machine

SHAPES = {
    'north_south': ('straight', 0), 'east_west': ('straight', 90),
    'north_east': ('corner', 0), 'south_east': ('corner', 90), 'south_west': ('corner', 180), 'north_west': ('corner', 270),
}
BEND = 8 * (2 ** 0.5 - 1)
MIDDLE = 8 * (2 - 0.5 ** 0.5)


def turned(model, turn):
    return {'model': model, 'y': turn} if turn else {'model': model}


def glass_tube(color='cyan', axis='v'):
    """Glass of the inspection window, it glows a little when the ring is off. The renderer lights it up."""
    shades = GLOW[color]

    def fn(w, h, rnd, edges):
        across, along = (w, h) if axis == 'v' else (h, w)
        out = Canvas(w, h)
        for j in range(across):
            for i in range(along):
                k = 1 if abs(j + 0.5 - across / 2) < 0.6 else 0
                k += k and i % 3 == 1
                out.set(*((j, i) if axis == 'v' else (i, j)), shades[k])
        return out
    return Paint('beamglass%s%s' % (color, axis), fn, glow=True, ao=False)


def flange(b, axis, far=False, center=(8, 8)):
    """Vacuum flange at a border of the block with half of the copper gasket. The hole is five pixels wide."""
    at = lambda p, q: (16 - q, 16 - p) if far else (p, q)
    b.ring(9, 2, *at(0, 0.5), copper.facet(0), axis, center, inner=copper.dark(-2), ends=copper.lip())
    b.ring(10, 2.5, *at(0.5, 1.5), titanium.facet(0), axis, center, inner=dark_steel.dark(), ends=titanium.plate(bevel=0) + rivet(None, 1))
    side = {'x': ('west', 'east'), 'y': ('down', 'up'), 'z': ('north', 'south')}[axis][far]
    b.disc(5, 15 if far else 1, void(), axis, center, side=side)


def cage(b, axis, w, start, end, paint, wall=1, wide=2.5, center=(8, 8)):
    """Four bars around a tube, the gaps between them are the windows."""
    middle = [0, 0, 0]
    i = 'xyz'.index(axis)
    others = [k for k in range(3) if k != i]
    for k, c in zip(others, center):
        middle[k] = c
    middle[i] = (start + end) / 2
    for u, v in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        size = (wall, wide) if u else (wide, wall)
        b.rod(axis, (center[0] + u * (w - wall) / 2, center[1] + v * (w - wall) / 2), size, start, end, paint, rot=(axis, 45, middle))


def straight(b, coil=8.4):
    for far in (False, True):
        flange(b, 'z', far)
        at = lambda p, q: (16 - q, 16 - p) if far else (p, q)
        b.octagon(coil, *at(1.5, 4.5), windings(), 'z')
        b.octagon(7.5, *at(4.5, 5), dark_steel.facet(0), 'z')
    b.octagon(4.6, 5, 11, glass_tube(), 'z')
    cage(b, 'z', 6.4, 5, 11, steel.facet(0))


def bend(b, x0, x1, y0, y1, z0, z1, paint=None, angle=45, at=None, **faces):
    """Box in the frame of the bend: x points to the inner corner of the ring, z along the beam, both relative to the middle of the bend."""
    cx, cz = at or (16 - 4 * 2 ** 0.5, 4 * 2 ** 0.5)
    return b.box((cx + x0, y0, cz + z0), (cx + x1, y1, cz + z1), paint, rot=('y', angle, (cx, 8, cz)), **faces)


def knuckle(b, r, t, paint, at, turned=False):
    """Round collar where two tubes meet at an angle."""
    for n, (u, v) in enumerate(((r, r * 0.45), (r * 0.45, r), (r * 0.76, r * 0.76))):
        k = t - n * 0.05
        if turned:
            bend(b, -k, k, 8 - v, 8 + v, -u, u, paint, -22.5, at)
        else:
            bend(b, -u, u, 8 - v, 8 + v, -k, k, paint, 22.5, at)


def corner(b):
    half = 8 * (2 ** 0.5 - 1)
    flange(b, 'z')
    flange(b, 'x', True)
    b.octagon(7, 1.5, half, steel.facet(0), 'z')
    b.octagon(7, 16 - half, 14.5, steel.facet(0), 'x')
    knuckle(b, 3.9, 0.6, dark_steel, (8, half))
    knuckle(b, 3.9, 0.6, dark_steel, (16 - half, 8), True)
    bend(b, -1.8, 1.8, 6.2, 9.8, -half, half, glass_tube(axis='h'))
    for x in (-3, 1.4):
        for y in (5, 9.4):
            bend(b, x, x + 1.6, y, y + 1.6, -half - 0.5, half + 0.5, steel.round('h'))
    for top in (False, True):
        at = lambda p, q: (p, q) if top else (16 - q, 16 - p)
        bend(b, -3.6, 3.3, *at(11, 12.4), -3.2, 3.2, windings(), ends=copper)
        bend(b, -2.6, 4.9, *at(12.4, 13.3), -2.2, 2.2, titanium.plate())
    bend(b, 3.3, 4.8, 3.6, 12.4, -1.7, 1.7, titanium.plate(-1))


def legs(b):
    b.box((3, 0, 6), (13, 1, 10), dark_steel)
    b.box((6, 1, 7), (10, 5, 9), dark_steel)


def corner_legs(b):
    bend(b, -4, 4, 0, 1, -3, 3, dark_steel)
    bend(b, -2, 2, 1, 2.8, -1.5, 1.5, dark_steel)


def build(g):
    m = Machine(g, 'beam_pipe', particle=steel.plate(bevel=0))
    straight(m.part('straight', moving=False))
    corner(m.part('corner', moving=False))
    legs(m.part('legs', moving=False))
    corner_legs(m.part('corner_legs', moving=False))
    m.item('straight')
    m.save()
    rules = []
    for shape, (kind, turn) in SHAPES.items():
        legs_model = 'legs' if kind == 'straight' else 'corner_legs'
        rules.append({'when': {'shape': shape}, 'apply': turned(m.model_id(kind), turn)})
        rules.append({'when': {'shape': shape, 'legs': 'true'}, 'apply': turned(m.model_id(legs_model), turn)})
    g.multipart('beam_pipe', rules)
    g.drop_self('beam_pipe')
    g.name('block', 'beam_pipe', 'Beam Pipe')
    tip = lambda key, value: g.lang('block.atomworks.beam_pipe.tooltip.' + key, value)
    tip('summary', 'Vacuum tube for fast particles. It connects _by itself_ and goes around corners. An accelerator ring needs at least _12 blocks_ on one level.')
    tip('condition1', 'When wrenched')
    tip('behaviour1', 'Changes its _shape_.')
