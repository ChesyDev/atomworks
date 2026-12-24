"""Collision chamber, the target vessel of the ring: a glass sphere in a steel cage between two big coils. The beam runs along z."""
from art.materials import *
from art.model import Machine
from content.beam_pipe import flange, glass_tube

EDGE = 5.7
REACH = EDGE * (1 + 2 ** 0.5) / 2


def lattice(material, wide=1):
    """Frame with a see through middle."""
    def fn(w, h, rnd, edges):
        out = material.plate()(w, h)
        for y in range(wide, h - wide):
            for x in range(wide, w - wide):
                out.px[y, x] = 0
        return out
    return Paint('lattice%s%s' % (material.name, wide), fn, ao=False, material=material)


def facet(b, axis, sign, turn=None, paint=None, thick=0.6, reach=REACH, size=EDGE, **faces):
    """One of the eighteen square sides of the sphere. Turn is an axis and 45 or minus 45 degrees."""
    a, c = [8 - size / 2] * 3, [8 + size / 2] * 3
    i = 'xyz'.index(axis)
    a[i], c[i] = sorted((8 + sign * reach, 8 + sign * (reach - thick)))
    return b.box(a, c, paint, rot=(turn[0], turn[1], (8, 8, 8)) if turn else None, **faces)


WINDOWS = [('x', 1, None), ('x', -1, None), ('y', 1, None), ('x', 1, ('z', 45)), ('x', -1, ('z', -45)), ('y', 1, ('x', 45)), ('y', 1, ('x', -45))]
WALLS = [('x', 1, ('y', 45)), ('x', 1, ('y', -45)), ('x', -1, ('y', 45)), ('x', -1, ('y', -45)),
         ('y', -1, None), ('x', 1, ('z', -45)), ('x', -1, ('z', 45)), ('y', -1, ('x', 45)), ('y', -1, ('x', -45))]


def vessel(b):
    for side in WINDOWS:
        facet(b, *side, lattice(steel))
    for side in WALLS:
        facet(b, *side, steel)
    for x in (-1, 1):
        for y in (-1, 1):
            for z in (-1, 1):
                p = [8 + s * 3.6 for s in (x, y, z)]
                b.box([v - 1 for v in p], [v + 1 for v in p], steel)


def detectors(b):
    """Four counters that look into the vessel along the diagonals."""
    for angle in (45, -45):
        for sign in (1, -1):
            for size, near, far, paint in ((3.6, 6.6, 7.4, brass), (2.8, 7.4, 9.6, dark_steel)):
                a, c = [8, 8 - size / 2, 8 - size / 2], [8, 8 + size / 2, 8 + size / 2]
                a[0], c[0] = sorted((8 + sign * near, 8 + sign * far))
                b.box(a, c, paint, rot=('y', angle, (8, 8, 8)))


def coils(b):
    for far in (False, True):
        at = lambda p, q: (16 - q, 16 - p) if far else (p, q)
        flange(b, 'z', far)
        b.octagon(9, *at(1.5, 3.5), windings(), 'z')
        b.octagon(9.6, *at(3.5, 4), dark_steel.facet(0), 'z')


def base(b):
    b.box((0, 0, 1.6), (16, 1.4, 14.4), dark_steel, down=dark_steel.panel(2))


def panes(g):
    for side in WINDOWS:
        facet(g, *side, glass(rim=False, alpha=36), reach=REACH - 0.25, thick=0.05, size=EDGE - 1.6)


def build(g):
    m = Machine(g, 'collision_chamber')
    b = m.part('block')
    base(b)
    vessel(b)
    detectors(b)
    coils(b)
    panes(m.part('glass', moving=True))
    m.item('block', 'glass')
    m.state('horizontal_axis')
    m.save()
    g.drop_self('collision_chamber')
    g.name('block', 'collision_chamber', 'Collision Chamber')
