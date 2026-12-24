"""Crystal puller, two blocks tall. Furnace drum with a heater window below, glass growth chamber with a turning rod above."""
from art.materials import *
from art.model import Machine, Ref

from .arc_furnace import pane

CRYSTAL = Material('crystal', ['#33343c', '#4b4d58', '#666977', '#858997', '#a7abb8', '#c8ccd6', '#e6e9ef', '#ffffff'], 3, 'v', 0.9, 0.4, 0.0, 0, 7.0)
TUBE = (2.2, 3.1)
HOT = Material('hot_coil', ['#5c1710', '#a5300f', '#d9480c', '#f47414', '#ff9d2b', '#ffc451', '#ffe38a', '#fff6cf'], 4, 'h', 0.7, 0.6, 0.0, 1)
GARNET = Material('garnet', ['#2c1450', '#50267f', '#7c43b0', '#a968d6', '#cd94ee', '#e8c2fb', '#fbedff', '#ffffff'], 3, 'v', 0.9, 0.4, 0.0, 0, 7.0)


def drum(b):
    b.box((0, 0, 0), (16, 2, 16), dark_steel, down=dark_steel.panel(2))
    walls = b.ring(13, 1, 2, 12, steel.facet(2), inner=dark_steel.dark())
    b.boxes.remove(walls[2])
    walls[5].paints['north'], walls[6].paints['east'] = dark_steel.dark(), dark_steel.dark()
    b.studs([(1.5, 1.5), (14.5, 1.5), (1.5, 14.5), (14.5, 14.5)], 2, brass, size=2)
    b.decal(walls[5], 'east', None, 1, 4, 7, steel.plate(1) + sight_glass(None, 0, 2, 7, '#e0452f', 0.6), depth=0.4)
    for y in (3, 10.5):
        b.column(2.25, y, y + 1, brass, at=TUBE, rot=('y', 45))
    b.box((5.3, 2, 1.6), (10.7, 4.5, 2.5), steel.plate())
    b.box((5.3, 10.5, 1.6), (10.7, 12, 2.5), steel.plate())
    for y in (3.75, 10.25):
        b.box((4, y, 0.5), (12, y + 1, 2.6), brass)
    for x in (4, 11):
        b.box((x, 4.75, 0.5), (x + 1, 10.25, 2.6), brass)
    for y in (6.25, 8.25):
        b.box((5, y, 1), (11, y + 0.5, 1.75), dark_steel)
    b.octagon(11.4, 2, 3, dark_steel.dark(), close=(False, True))
    b.ring(8, 1, 3, 14, ceramic.facet(1), inner=ceramic.dark(-2))
    for side, start in (('west', 1.5), ('east', 14.5)):
        b.stub(side, start, w=4, collar=6, length=1)


def shoulder(b):
    b.ring(15, 3.5, 12, 13.25, dark_steel.plate(1), ends=dark_steel.lid())
    b.ring(12, 2.1, 13.25, 14.5, steel.facet(1))
    for x, z in ((1.15, 8), (14.85, 8), (8, 1.15), (3.15, 3.15), (12.85, 3.15), (3.15, 12.85), (12.85, 12.85)):
        b.column(1, 13.25, 13.75, brass, at=(x, z))
    b.ring(10.5, 1.1, 14.5, 15.5, brass.facet(0))


def head(b):
    b.ring(10.5, 1.1, 24.5, 25.5, brass.facet(0))
    b.octagon(12, 25.5, 26.5, dark_steel.plate(1))
    b.octagon(9, 26.5, 30, steel.facet(1))
    b.octagon(5, 30, 30.5, dark_steel)


def drive(b):
    b.octagon(10, 13.6, 14.75, windings(), 'z', ends=dark_steel.lid())
    b.octagon(9.5, 14.75, 15.75, dark_steel, 'z')
    b.octagon(6, 15.5, 15.85, dark_steel.dark(-3), 'z', ends=dark_steel.dark(-3), close=(False, True))
    b.box((6, 11.5, 13), (10, 26.5, 15.65), dark_steel, south=dark_steel.panel(1) + band(1, 1, brass) + band(-2, 1, brass))
    b.box((7, 13, 12.5), (9, 25.5, 13), brass + vent(0, 0, 2, 12))
    b.box((5.5, 26, 10.5), (10.5, 30, 15.75), dark_steel.panel(1), south=dark_steel.plate() + vent(1, 1, 3, 3))


def moving(m):
    rod = m.part('rod')
    rod.column(1.25, 0, 1, steel.round())
    chuck = m.part('chuck')
    chuck.octagon(3, 24.25, 25.5, brass.facet(0))
    chuck.octagon(2, 23.75, 24.25, dark_steel)
    boule(m.part('boule'), CRYSTAL)
    gear = m.part('gear')
    for angle in (0, 45):
        for u, v in ((7.5, 2), (2, 7.5)):
            gear.box((8 - u / 2, 30.5, 8 - v / 2), (8 + u / 2, 31.5, 8 + v / 2), brass, rot=('y', angle) if angle else None)
    gear.octagon(4.5, 30.45, 31.55, brass)
    gear.octagon(2, 31.5, 31.9, dark_steel)


def boule(p, crystal, dy=0):
    """Hangs below the seed: thin neck, round shoulder, long body and a short tail. The renderer knows this shape too."""
    p.column(1.5, 23 + dy, 23.75 + dy, crystal.facet(0, 1))
    for w, y in ((2.5, 22.5), (3.4, 22), (4.2, 21.5)):
        p.octagon(w, y + dy, y + 0.5 + dy, crystal.facet(0, 1))
    p.octagon(5, 15 + dy, 21.5 + dy, crystal.facet(0))
    p.octagon(3.5, 14.25 + dy, 15 + dy, crystal.facet(0, -1))


def build(g):
    m = Machine(g, 'crystal_puller')
    b = m.part('block')
    drum(b)
    shoulder(b)
    head(b)
    drive(b)
    window = m.part('window')
    panes = window.ring(9.5, 0.75, 14.5, 25.5, pane(), inner=None, close=(False, False))
    for i, side in ((0, 'west'), (2, 'north'), (6, 'north'), (5, 'east')):
        panes[i].paints[side] = pane(True)
    window.column(1.75, 4, 10.5, pane(True), at=TUBE, rot=('y', 45), up=None, down=None)
    moving(m)
    coils = m.part('coils')
    for y in (4.75, 6.75, 8.75):
        pieces = coils.ring(10.5, 1.25, y, y + 1.25, HOT.plate(), inner=HOT.dark(-1))
        for piece in pieces:
            for face in ('west', 'south', 'north', 'east'):
                if piece.paints.get(face) is None:
                    piece.paints[face] = HOT.dark(-1)
        for i in (4, 7, 3, 0, 1):
            coils.boxes.remove(pieces[i])
    melt = m.part('melt')
    melt.box((4.95, 0, 4.95), (11.05, 0, 11.05), None, solid=False, up=Ref('atomworks:block/arc_furnace_melt', [4.95, 4.95, 11.05, 11.05]))

    def extra(i):
        i.shaft('z', 14, 16)
        i.column(1.25, 24, 26, steel.round())
        boule(i, GARNET)
    m.item('block', 'coils', ('melt', (0, 13.5, 0)), 'chuck', 'gear', 'window', extra=extra)
    m.state('horizontal')
    m.save()
    g.drop_tall('crystal_puller')
    text(g)


def text(g):
    g.name('block', 'crystal_puller', 'Crystal Puller')
    g.lang('block.atomworks.crystal_puller.tooltip.summary', 'Grows large _crystals_ out of a melt, slow and very pure. Needed for _wafers_ and _lenses_.')
    g.lang('block.atomworks.crystal_puller.tooltip.condition1', 'When rotated from behind')
    g.lang('block.atomworks.crystal_puller.tooltip.behaviour1', 'Melts up to _three_ different items and pulls a crystal out of the melt while it turns. Most crystals grow in a _gas_, pipe it in from any side.')
    g.lang('block.atomworks.crystal_puller.tooltip.condition2', 'When the last crystal is not taken')
    g.lang('block.atomworks.crystal_puller.tooltip.behaviour2', 'Waits when there is no room for the next one. Take it with your hand or a funnel.')
