"""Cryocooler, one block. Cold head with a copper coil in front, twin finned cylinders behind it, shaft at the back.

Seen from the front the left sight glass shows the input and the right one, with the frosted caps, shows the output.
"""
from art.materials import *
from art.model import Machine

ICE = Material('ice', ['#3f6f9e', '#5e95c2', '#86b8dc', '#abd5ee', '#cbe8f7', '#e2f4fb', '#f3fbfe', '#ffffff'], 5, 'd', 0.9, 0.8, 0.6, 1)
COLD = (8, 4.5)
CYLINDERS = ((4.75, 10.5), (11.25, 10.5))
INPUT, OUTPUT = (13.5, 2.5), (2.5, 2.5)


def housing(b):
    base = b.box((0, 0, 0), (16, 2, 16), dark_steel, down=dark_steel.panel(2))
    b.studs([(1.5, 14.5), (14.5, 14.5)], 2, brass, size=2)
    b.decal(base, 'north', None, 0, 5, 1, lamps('cyan', dim=(4,)))
    b.box((1.5, 2, 6), (14.5, 7, 14), steel.plate(streak=0.35))
    back = b.box((3, 2, 13), (13, 13, 16), dark_steel + rivets())
    b.bore(back, 'south', depth=3)
    for side, start in (('west', 1.5), ('east', 14.5)):
        b.stub(side, start, w=5, collar=7, length=1)


def cylinders(b):
    for x, z in CYLINDERS:
        b.octagon(4.4, 6.9, 11.5, dark_steel.dark(-2), center=(x, z))
        for y in (7.4, 8.8, 10.2):
            b.octagon(6, y, y + 0.9, steel.plate(1), center=(x, z))
        b.octagon(5, 11.4, 12.2, dark_steel.plate(1), center=(x, z))


def cold_head(b):
    b.octagon(7, 2, 3, dark_steel.plate(1), center=COLD)
    b.octagon(4.4, 3, 10, ceramic.facet(), center=COLD)
    for y in (3.8, 5.6, 7.4):
        b.octagon(6, y, y + 1, copper.plate(1), center=COLD)
    b.octagon(7, 9.4, 12, ICE.facet(), ends=ICE.lid(), center=COLD)
    b.octagon(5, 12, 12.8, ICE.plate(1), center=COLD)
    x, z = COLD
    for dx, dz, drop in ((-1.1, -3.25, 2.2), (0.1, -3.25, 1.2), (1.1, -3.25, 1.7), (-3.25, -0.8, 1.6), (-3.25, 0.6, 2.3), (3.25, 0.5, 1.4), (3.25, -0.9, 2.1)):
        b.box((x + dx - 0.25, 9.4 - drop, z + dz - 0.25), (x + dx + 0.25, 9.6, z + dz + 0.25), ICE.plate(1, bevel=0), ao=False)


def gauges(b, panes):
    for (x, z), caps in ((INPUT, copper), (OUTPUT, ICE)):
        b.octagon(4, 2, 3.2, caps, center=(x, z))
        b.octagon(4, 9, 10, caps, center=(x, z))
        panes.box((x - 1.4, 3.2, z - 1.4), (x + 1.4, 9, z + 1.4), glass(rim='post'), up=None, down=None)


def piston(p, x, z):
    p.box((x - 1, 9, z - 1), (x + 1, 13.5, z + 1), steel.round())
    p.octagon(4, 13.4, 14.9, brass, center=(x, z))


def crystals(f):
    """Grows on the cold head while the machine runs, the renderer scales it from the top of the head."""
    x, z = COLD
    shards = ((-0.2, 0.3, 1.3, 3.2, 'z', 0), (1.2, -0.3, 1, 2.6, 'z', -22.5), (-1.4, -0.4, 1, 2.3, 'z', 22.5), (0.1, -1.4, 0.9, 1.9, 'x', -22.5), (0.4, 1.5, 0.9, 2, 'x', 22.5))
    for dx, dz, w, h, axis, angle in shards:
        turn = (axis, angle, (x + dx, 12.6, z + dz)) if angle else None
        for width, y0, y1, tone in ((w, 12.4, 12.6 + h * 0.62, -1), (w * 0.5, 12.6 + h * 0.62, 12.6 + h, 0)):
            f.box((x + dx - width / 2, y0, z + dz - width / 2), (x + dx + width / 2, y1, z + dz + width / 2), ICE.plate(tone, bevel=1), up=ICE.plate(2, bevel=0), rot=turn, ao=False)


def build(g):
    m = Machine(g, 'cryocooler')
    b = m.part('block')
    housing(b)
    cylinders(b)
    cold_head(b)
    gauges(b, m.part('glass', moving=True))
    piston(m.part('piston'), 8, 8)
    crystals(m.part('frost'))

    (lx, lz), (rx, rz) = CYLINDERS
    m.item('block', ('piston', (lx - 8, 1, lz - 8)), ('piston', (rx - 8, -1, rz - 8)), 'frost', 'glass', extra=lambda i: i.shaft('z', 13, 16))
    m.state('horizontal')
    m.save()
    g.drop_self('cryocooler')
    g.name('block', 'cryocooler', 'Cryocooler')
    tip = 'block.atomworks.cryocooler.tooltip.'
    g.lang(tip + 'summary', 'Cools _gas_ until it turns into a _cold liquid_.')
    g.lang(tip + 'condition1', 'When powered from the back')
    g.lang(tip + 'behaviour1', 'Fills the _frosted glass_ with liquid from the _copper glass_. Colder liquids need _more speed_.')
    g.lang('goggles.atomworks.hint_speed', 'Needs %s RPM')
    g.lang('goggles.atomworks.hint_heat', 'Needs heat: %s')
    g.lang('goggles.atomworks.hint_output', 'The output is full')
