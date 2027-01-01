"""Atmospheric intake, one block. Fan cowl in front, finned compressor on top, shaft at the back, fluid ports on all other sides."""
from art.materials import *
from art.model import Machine

FAN = (8, 7)
GAUGE = (13, 13)
DIAL = [
    'kkwkk',
    'kwwwr',
    'wwwwr',
    'vwwwv',
    'vvvvv',
]


def dial():
    return ceramic.plate(bevel=0) + art(DIAL, {'k': BLACK[3], 'w': PAPER[4], 'v': PAPER[3], 'r': RED[3]}, 0, 0)


def needle_paint():
    def fn(w, h, rnd, edges):
        canvas = Canvas(w, h, RED[2])
        canvas.set(0, 0, RED[4])
        return canvas
    return Paint('needle', fn, ao=False)


def spin(quarter, t0, t1, r0, r1, center):
    """Corners of a strip that points away from the center. T runs sideways and r outwards, quarter turns it by 90 degrees."""
    corners = []
    for t, r in ((t0, r0), (t1, r1)):
        x, y = ((t, r), (r, -t), (-t, -r), (-r, t))[quarter]
        corners.append((center[0] + x, center[1] + y))
    return corners


def fan(part, center=(8, 8)):
    """Eight blades, each has a light leading edge in front and a darker half behind it."""
    strips = ((-1.5, 0, 2.4, 5.6, brass.plate(1, bevel=1)), (0, 1.5, 2.2, 5.5, brass.plate(-2, bevel=0)))
    for diagonal in (0, 1):
        for quarter in range(4):
            for step, (t0, t1, r0, r1, paint) in enumerate(strips):
                (x0, y0), (x1, y1) = spin(quarter, t0, t1, r0, r1, center)
                z = 2.6 + step * 0.5 + diagonal * 0.03
                part.box((x0, y0, z), (x1, y1, z + 0.7), paint, rot=('z', 45, (*center, z)) if diagonal else None, seed=quarter)
    part.octagon(5, 2, 4.4, dark_steel, 'z', center)
    part.octagon(3, 1.5, 2, steel.plate(1), 'z', center, close=(True, False))


def housing(b):
    base = b.box((0, 0, 5), (16, 2, 16), dark_steel, down=dark_steel.panel(2))
    b.bore(base, 'down', depth=1.5, wall=copper.dark(-1))
    b.studs([(1.5, 14.5), (14.5, 14.5)], 2, brass, size=2)
    for face in ('west', 'east'):
        b.decal(base, face, None, 0, 5, 1, lamps('green', dim=(4,)))
    b.box((2, 2, 5), (14, 11, 13), steel + rivets(1, 5))
    back = b.box((3, 3, 13), (13, 13, 16), dark_steel + rivets())
    b.bore(back, 'south', depth=3)
    for side, start in (('west', 2), ('east', 14)):
        b.stub(side, start, w=5, collar=7, length=1)


def cowl(b):
    b.ring(14, 1, 1.2, 5, steel.facet(2), 'z', FAN, inner=dark_steel.dark(-3), close=(False, True))
    b.ring(14, 1.8, 0.6, 1.2, steel.plate(1), 'z', FAN, inner=steel.dark(-2))
    b.disc(12, 4.8, dark_steel.dark(-3), 'z', FAN, side='north')
    wire = dark_steel.plate(-2, bevel=1)
    b.ring(5, 0.6, 1.3, 1.9, wire, 'z', FAN)
    for turn in (45, -45):
        for r0, r1 in ((-6, -2.2), (2.2, 6)):
            b.box((7.7, FAN[1] + r0, 1.35), (8.3, FAN[1] + r1, 1.85), wire, rot=('z', turn, (*FAN, 1.6)))


def compressor(b):
    line = (11, 8)
    b.octagon(5.4, 4, 12, dark_steel.dark(-2), 'x', line, close=(False, False))
    for x in (4.5, 6.5, 8.5, 10.5):
        b.octagon(7, x, x + 1, steel.plate(1), 'x', line)
    for x in (2, 12):
        b.octagon(7.6, x, x + 2, brass, 'x', line)
    for x in (1.5, 14):
        b.octagon(5, x, x + 0.5, steel, 'x', line)
    b.stub('up', 14, w=4, collar=6, length=1)


def gauge_case(b):
    b.ring(6, 0.9, 0, 2, brass, 'z', GAUGE)
    x, y = GAUGE
    b.box((x - 2.1, y - 2.1, 0.4), (x + 2.1, y + 2.1, 1.5), brass.plate(-1), north=dial(), ao=False)
    b.rod('z', GAUGE, 1.5, 1.5, 5, copper.round())


def build(g):
    m = Machine(g, 'atmospheric_intake')
    b = m.part('block')
    housing(b)
    cowl(b)
    compressor(b)
    gauge_case(b)
    fan(m.part('fan'))
    m.part('needle').box((7.7, 7.7, 0.15), (8.3, 9.7, 0.35), needle_paint())

    m.item('block', ('fan', (0, FAN[1] - 8, 0)), ('needle', (GAUGE[0] - 8, GAUGE[1] - 8, 0)), extra=lambda i: i.shaft('z', 13, 16))
    m.state('horizontal')
    m.save()
    g.drop_self('atmospheric_intake')
    g.name('block', 'atmospheric_intake', 'Atmospheric Intake')
    tip = 'block.atomworks.atmospheric_intake.tooltip.'
    g.lang(tip + 'summary', 'Sucks in what is _in front of the fan_ and stores it for pipes. Every _dimension_ has its own air.')
    g.lang(tip + 'condition1', 'When the front is free')
    g.lang(tip + 'behaviour1', 'Collects _air_. More speed means more air. Pushes it through _short pipes_ without a pump.')
    g.lang(tip + 'condition2', 'When a gas vent is close')
    g.lang(tip + 'behaviour2', 'Takes the _gas of the vent_, up to _3 blocks_ in front. The vent may lie in the ground.')
    g.lang(tip + 'condition3', 'When facing a water source')
    g.lang(tip + 'behaviour3', 'Pumps _water_, or _seawater_ at oceans and beaches.')
    g.lang('goggles.atomworks.intake_product', 'Takes in %s')
    g.lang('goggles.atomworks.intake_rate', '%s mB per tick')
    g.lang('goggles.atomworks.intake_reach', 'Pushes through up to %s pipes')
    g.lang('goggles.atomworks.intake_blocked', 'The front is blocked')
    g.lang('goggles.atomworks.intake_other', 'Empty the tank first')
