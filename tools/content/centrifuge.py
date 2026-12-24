"""Centrifuge, one block. Shaft from below, glass dome on top, fluid pipes on all four sides."""
from art.materials import *
from art.model import Machine

SAMPLES = ('#d8432f', '#3b8ee0', '#f0b52a', '#4fb84a', '#a65ad6', '#2fc4b8')


def base(p):
    p.box((0, 0, 0), (11, 2, 5), dark_steel, down=dark_steel.plate(-1))


def build(g):
    m = Machine(g, 'centrifuge')

    b = m.part('block')
    b.around(base)
    b.octagon(15, 2, 3, steel.plate(), ends=steel.lid(groove=0), close=(True, True))
    b.octagon(12, 3, 7, steel.plate(), close=(False, True))
    b.ring(12, 1, 7, 9, steel.plate(), inner=dark_steel.dark())
    b.ring(14, 2, 9, 11, brass.plate(), inner=dark_steel.dark(), ends=brass.plate())
    for side, start in (('north', 3), ('south', 13), ('west', 3), ('east', 13)):
        b.stub(side, start)

    glass_part = m.part('glass', 'translucent')
    glass_part.ring(11, 1, 11, 15, glass(alpha=40), inner=None, ends=glass(), close=(False, True))

    r = m.part('rotor')
    r.column(4, 7, 13, steel.round())
    r.octagon(8, 7.5, 9, titanium.plate())
    spots = (('z', 22.5, 3.7, 0), ('z', -22.5, -3.7, 0), ('x', -22.5, -2.1, 3.3), ('x', -22.5, 2.1, 3.3), ('x', 22.5, -2.1, -3.3), ('x', 22.5, 2.1, -3.3))
    for color, (axis, angle, dx, dz) in zip(SAMPLES, spots):
        x, z = 8 + dx, 8 + dz
        r.box((x - 1, 8, z - 1), (x + 1, 11, z + 1), liquid(color), rot=(axis, angle, (x, 10, z)))
        r.box((x - 1, 11, z - 1), (x + 1, 13, z + 1), ceramic, rot=(axis, angle, (x, 10, z)))

    m.item('block', 'rotor', 'glass')
    m.state()
    m.save()
    g.drop_self('centrifuge')
    g.name('block', 'centrifuge', 'Centrifuge')
