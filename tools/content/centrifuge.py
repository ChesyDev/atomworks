"""Centrifuge, one block. Shaft from below, glass dome on top, fluid pipes on all four sides."""
from art.materials import *
from art.model import Machine

SIDES = ('north', 'south', 'west', 'east')
SAMPLES = ('#d8432f', '#3b8ee0', '#f0b52a', '#4fb84a', '#a65ad6', '#2fc4b8')


def housing(b):
    base = b.box((0, 0, 0), (16, 3, 16), dark_steel, down=dark_steel.panel(2))
    b.bore(base, 'down', depth=3)
    b.studs([(1.5, 1.5), (14.5, 1.5), (1.5, 14.5), (14.5, 14.5)], 3, brass, size=2)
    for face in SIDES:
        b.decal(base, face, None, 1, 5, 1, lamp_off())

    b.octagon(15, 3, 4, steel.plate(-1), ends=steel.lid(groove=0, tone=-1))
    body = b.ring(13, 1.25, 4, 9, steel, inner=dark_steel.dark())
    b.octagon(10.5, 6, 7, dark_steel)
    b.ring(13.8, 1.4, 9, 11, brass.plate() + rivet(None, 0), inner=brass.dark(-2))
    for side, start in (('north', 2.2), ('south', 13.8), ('west', 2.2), ('east', 13.8)):
        b.stub(side, start, w=5, collar=7, length=1)
    for side in ('ne', 'sw'):
        b.decal(*b.facet(body, side), None, None, 4, 5, steel.plate(1) + sight_glass(None, 0, 2, 5, '#3b8ee0', 0.7), depth=0.4)
    for side in ('nw', 'se'):
        b.decal(*b.facet(body, side), None, None, 4, 5, steel.plate(1) + vent(1, 1, 2, 3), depth=0.4)
    b.octagon(3, 15.5, 16, brass)
    return base


def dome(d):
    d.ring(12, 0.75, 11, 13.5, glass(rim='post'), inner=None, ends=glass_edge(150), close=(False, True))
    d.ring(10.5, 1, 13.5, 14.75, glass(alpha=60, rim=False, streaks=False), inner=None, ends=glass_edge(120), close=(False, True))
    d.octagon(8.5, 14.75, 15.5, glass(alpha=90, rim=False, streaks=False), close=(False, False))
    d.disc(9, 15.5, glass_lid())


def rotor(r):
    r.octagon(6, 7, 7.5, dark_steel)
    r.octagon(8, 7.5, 9, titanium)
    r.column(4, 9, 12, steel.round())
    r.octagon(5, 12, 13, brass)
    tubes = (('z', 22.5, 3.25, 0), ('z', -22.5, -3.25, 0), ('x', -22.5, -1.75, 2.45), ('x', -22.5, 1.75, 2.45), ('x', 22.5, -1.75, -2.45), ('x', 22.5, 1.75, -2.45))
    for color, (axis, angle, dx, dz) in zip(SAMPLES, tubes):
        x, z = 8 + dx, 8 + dz
        tilt = (axis, angle, (x, 10.5, z))
        r.box((x - 1, 8.5, z - 1), (x + 1, 12.5, z + 1), liquid(color), rot=tilt)
        r.box((x - 1, 12.5, z - 1), (x + 1, 13.5, z + 1), ceramic, rot=tilt)


def build(g):
    """The lamp is the first of five on the north side in white, the renderer tints it and repeats it on all sides. The item shows them lit."""
    m = Machine(g, 'centrifuge')
    base = housing(m.part('block'))
    dome(m.part('glass'))
    rotor(m.part('rotor'))
    m.part('lamp').box((9.62, 1, -0.06), (10.38, 2, 0.5), glow('white'), south=None, solid=False)
    m.item('block', 'rotor', 'glass', extra=lambda i: [i.decal(base, face, None, 1, 5, 1, lamps('green', dim=(4,)), lift=0.06) for face in SIDES])
    m.state()
    m.save()
    g.drop_self('centrifuge')
    g.name('block', 'centrifuge', 'Centrifuge')
    g.lang('block.atomworks.centrifuge.tooltip.summary', 'Spins _items_ and _slurries_ and splits them _by weight_.')
    g.lang('block.atomworks.centrifuge.tooltip.condition1', 'When powered from below')
    g.lang('block.atomworks.centrifuge.tooltip.behaviour1', 'Turns one input into up to _six items_ and _two fluids_. More speed means faster work.')
