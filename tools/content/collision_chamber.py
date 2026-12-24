"""Collision chamber, the target vessel of the ring: a glass sphere in a cage with four detectors. The beam runs along z."""
from art.materials import *
from art.model import Machine
from content.beam_pipe import flange

EDGE = 5.7
REACH = EDGE * (1 + 2 ** 0.5) / 2
WINDOWS = [('x', 1, None), ('x', -1, None), ('y', 1, None), ('x', 1, ('z', 45)), ('x', -1, ('z', -45)), ('y', 1, ('x', 45)), ('y', 1, ('x', -45))]
SHOULDERS = [('x', 1, ('y', 45)), ('x', 1, ('y', -45)), ('x', -1, ('y', 45)), ('x', -1, ('y', -45))]
BOTTOM = [('y', -1, None), ('x', 1, ('z', -45)), ('x', -1, ('z', 45)), ('y', -1, ('x', 45)), ('y', -1, ('x', -45))]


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


def vessel(b, frame):
    for side in WINDOWS:
        facet(b, *side, lattice(frame))
    for side in SHOULDERS:
        facet(b, *side, steel)
    for side in BOTTOM:
        facet(b, *side, steel.plate(-1))
    for x in (4.3, 11.7):
        for z in (4.3, 11.7):
            b.box((x - 1.3, 3, z - 1.3), (x + 1.3, 5.6, z + 1.3), steel.plate(-1))


def detectors(b):
    """Four counters that look into the vessel along the diagonals, each with a cable to the base."""
    for angle in (45, -45):
        for sign in (1, -1):
            for size, near, far, paint in ((3.8, 6.6, 7.4, brass), (3, 7.4, 9.4, dark_steel), (2, 9.4, 9.9, rubber)):
                a, c = [8, 8 - size / 2, 8 - size / 2], [8, 8 + size / 2, 8 + size / 2]
                a[0], c[0] = sorted((8 + sign * near, 8 + sign * far))
                b.box(a, c, paint, rot=('y', angle, (8, 8, 8)))


def cables(b):
    red = Material('red_cable', RED + ['#ffc2a0'], 2, 'v', 0.3, 0.4, 0.0, 0)
    for x, dx in ((1.5, 1), (14.5, -1)):
        for z, dz in ((1.5, 1), (14.5, -1)):
            b.box((x - 1, 1.4, z - 0.4), (x, 7, z + 0.6), red)
            b.box((x, 1.4, z - 0.4), (x + 1, 7, z + 0.6), rubber)


def ends(b):
    for far in (False, True):
        at = lambda p, q: (16 - q, 16 - p) if far else (p, q)
        flange(b, 'z', far)
        b.octagon(8.4, *at(1.5, 3.5), windings(), 'z')
        b.octagon(9, *at(3.5, 4), dark_steel.facet(0), 'z')


def base(b):
    slab = b.box((0, 0, 0), (16, 1.4, 16), dark_steel, down=dark_steel.panel(2))
    b.box((3, 1.4, 3), (13, 2, 13), steel.plate(-1))
    b.studs([(3, 1.2), (13, 1.2), (3, 14.8), (13, 14.8)], 1.4, brass, size=1)
    for side in ('west', 'east'):
        b.decal(slab, side, None, None, 5, 1, lamps('cyan', dim=(1, 3)))


def holder(b):
    b.octagon(3, 2, 2.8, brass.facet(0))
    b.box((7.5, 2.8, 7.5), (8.5, 5, 8.5), brass)
    b.box((6, 5, 7.5), (10, 5.5, 8.5), brass)
    b.box((7.5, 5.02, 6), (8.5, 5.48, 10), brass)


def panes(g):
    for side in WINDOWS:
        facet(g, *side, glass(rim=False, alpha=36), reach=REACH - 0.25, thick=0.05, size=EDGE - 1.6)


def build(g):
    m = Machine(g, 'collision_chamber', particle=steel.plate(bevel=0))
    b = m.part('block')
    base(b)
    holder(b)
    vessel(b, brass)
    detectors(b)
    cables(b)
    ends(b)
    panes(m.part('glass', moving=True))
    m.item('block', 'glass')
    m.state('horizontal_axis')
    m.save()
    g.drop_self('collision_chamber')
    g.name('block', 'collision_chamber', 'Collision Chamber')
    tip = lambda key, value: g.lang('block.atomworks.collision_chamber.tooltip.' + key, value)
    tip('summary', 'Part of an accelerator ring where _new elements_ are made, atom by atom. Holds the _target_ and _Empty Ion Traps_.')
    tip('condition1', 'When the beam hits')
    tip('behaviour1', 'Uses one _target_. With some luck a trap catches the _new element_, otherwise the trap stays empty and can be used again.')
    tip('condition2', 'When read by a Comparator')
    tip('behaviour2', 'Shows how far the beam is.')
