"""Fission core, one block. A steel frame with a thick lead shield bolted to every side. One fuel rod stands behind each corner and shines
through the glass slits next to the shields. The round channel in the middle holds the sample, the brass ring around it is for the crane.

Parts for the renderer: rod_* is the rod in the north west corner, pool and glow are additive light, needle turns on the dials,
heat is a translucent layer that lets the lead glow.
"""
from art.core import Canvas, mix
from art.materials import *
from art.model import Machine

TREFOIL = ('oy...yo', 'yyy.yyy', 'yyo.oyy', '...y...', '..o.o..', '..yyy..', '.oyyyo.')
DIAL = ('..aaab..', '.awwwwb.', 'awgwwywb', 'awwwwwwb', 'awwkkwrc', 'bwwkkwrc', '.bvvvvc.', '..bccc..')
SLIT, SHIELD = 2, 3.5
FUEL = {'uranium': '#7fd04a', 'mox': '#e8923c', 'thorium': '#4fc4c0', 'spent': '#6a5c50'}


def plain(name, color):
    return Paint(name, lambda w, h, rnd, edges: Canvas(w, h, color), ao=False)


def dial(x=None, y=None):
    return art(DIAL, {'a': brass.shade(3), 'b': brass.shade(0), 'c': brass.shade(-2), 'w': PAPER[4], 'v': PAPER[2], 'k': PAPER[1],
                      'g': GLOW['green'][2], 'y': YELLOW[2], 'r': RED[3]}, x, y)


def trefoil(x=None, y=None):
    """Stencil in worn yellow paint."""
    return art(TREFOIL, {'y': YELLOW[3], 'o': YELLOW[1]}, x, y)


CHERENKOV = ('#0b1c86', '#1a44e6', '#3f74ff')
POOL = (GLOW['blue'][1], GLOW['blue'][2], GLOW['blue'][3])


def light(shape, shades=CHERENKOV):
    """Paint for additive drawing. Shape gives the brightness from 0 to 1 at a point, both coordinates go from -1 to 1.

    It is added to pale steel in the slits, so the colour has to be deeper there than on the dark floor of the channel.
    """

    def fn(w, h, rnd, edges):
        out = Canvas(w, h, '#000000')
        for y in range(h):
            for x in range(w):
                k = max(0.0, min(1.0, shape((x + 0.5) / w * 2 - 1, (y + 0.5) / h * 2 - 1)))
                k = round(k * 6) / 6
                tone = mix(shades[0], shades[1], min(1, k * 1.5)) if k < 0.7 else mix(shades[1], shades[2], (k - 0.7) * 3)
                out.set(x, y, mix('#000000', tone, k))
        return out
    return Paint('light%s%s' % (shape.__name__, shades), fn, glow=True, ao=False)


def slit_light(x, y):
    return 1 - 0.25 * x * x - 0.75 * abs(y) ** 3


def spill_light(x, y):
    return 0.75 - 0.6 * y * y


def pool_light(x, y):
    return 1.15 - 0.75 * (x * x + y * y)


def channel_light(x, y):
    return 0.12 + 0.42 * (y + 1)


def hot_metal():
    """Glowing lead, brightest at the edges where the shield is thin. Holes in the alpha keep some dark crust."""
    ramp = ['#3a0606', '#6e0d08', '#a81f0a', '#e0480e', '#ff8a1f', '#ffc45a']

    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        noise = [[rnd.random() for _ in range(w)] for _ in range(h)]
        for y in range(h):
            for x in range(w):
                near = 1 - min(x, w - 1 - x) / (w / 2)
                soft = (noise[y][x] + noise[y][(x + 1) % w] + noise[(y + 1) % h][x]) / 3
                k = 0.25 + 0.55 * near + 0.5 * (soft - 0.5) + 0.12 * (y / h)
                out.set(x, y, ramp[max(0, min(5, int(k * 6)))], 235)
        return out
    return Paint('hotmetal', fn, ao=False, glow=True)


def off_lamp():
    return Paint('alarmoff', lambda w, h, rnd, edges: Canvas(w, h, RED[1]).stamp(['0' + '.' * (w - 2) + '0'], 0, 0, {'0': RED[0]}), ao=False)


def sockets(material=dark_steel, open=True):
    """Collars for the four corner rods, with holes unless something else cuts them."""
    def fn(c, rnd):
        for x in (2, 12):
            for y in (2, 12):
                for dx in range(-1, 3):
                    for dy in range(-1, 3):
                        if not (0 <= dx < 2 and 0 <= dy < 2):
                            c.set(x + dx, y + dy, material.shade(1 if dx + dy < 1 else -1))
                        elif open:
                            c.px[y + dy, x + dx] = 0
    return fn


def chassis(b, lid):
    """Base plate, corner posts and lid, shared by the core and the control rod drive."""
    base = b.box((0, 0, 0), (16, 3, 16), dark_steel + rivets(1, 0), down=dark_steel.panel(2), up=dark_steel.dark())
    b.bore(base, 'down', 6, 2, round=True)
    b.legs((0, 3, 0), (16, 13, 16), 2, steel.plate(-1))
    top = b.box((0, 13, 0), (16, 15, 16), steel.plate() + rivets(1, 0), up=lid, down=dark_steel.dark())
    return base, top


def fuel_rod(fuel, color):
    """Side and top paint of a rod. Every fuel has its own colour ring and plug."""
    shades = register([mix(color, '#000000', 0.4), color, mix(color, '#ffffff', 0.4)])

    def mark(c, rnd):
        for x in range(c.w):
            for y in (0, 3, 4):
                c.set(x, y, shades[2 if x == 0 and y != 4 else 1 if x == 0 else 0])
    side = (dark_steel if fuel == 'spent' else steel).round() + mark
    plug = Paint('plug' + fuel, lambda w, h, rnd, edges: Canvas(w, h, shades[1]).stamp(['2.', '.0'], 0, 0, {'2': shades[2], '0': shades[0]}))
    return side, plug


def build(g):
    m = Machine(g, 'fission_core', particle=lead)

    b = m.part('block')
    base, top = chassis(b, steel.plate(-1, streak=0.45, sheen=0) + cut(8, None, None, True) + sockets())

    def shield(p, front):
        p.box((SHIELD, 3, 0.3), (16 - SHIELD, 13, 2), lead, north=front)
        for x in (4.5, 11.5):
            for y in (4, 12):
                p.box((x - 0.5, y - 0.5, 0), (x + 0.5, y + 0.5, 0.3), brass, ao=False)
    b.around(lambda p: shield(p, lead.plate() + trefoil()), 2)
    b.around(lambda p: shield(p, lead.plate() + dial()), 2, start=1)
    b.ring(9, 0.5, 3, 15, dark_steel, inner=dark_steel.dark(), close=(False, False))
    b.ring(11, 1.5, 15, 16, brass)
    b.around(lambda p: p.box((7, 15, 1.4), (9, 15.7, 3.2), dark_steel))
    b.around(lambda p: p.decal(top, 'north', None, None, 4, 1, off_lamp()))

    for fuel, color in FUEL.items():
        side, plug = fuel_rod(fuel, color)
        m.part('rod_' + fuel).column(2, 3, 15.8, side, at=(3, 3), up=plug)

    pool = m.part('pool')
    pool.disc(8, 4, light(pool_light, POOL))
    pool.ring(7.9, 0.02, 4, 14.5, None, inner=light(channel_light, POOL), close=(False, False), ao=False, solid=False)

    def rays(p):
        for x in (SLIT, 16 - SHIELD):
            p.box((x, 3, 1.1), (x + SHIELD - SLIT, 13, 1.1), None, north=light(slit_light), solid=False, ao=False)
        for x, z0, z1, face in ((SHIELD - 0.06, 0.35, 1, 'west'), (16 - SHIELD + 0.06, 0.35, 1, 'east'), (SLIT + 0.06, 0, 1, 'east'), (16 - SLIT - 0.06, 0, 1, 'west')):
            p.box((x, 3, z0), (x, 13, z1), None, solid=False, ao=False, **{face: light(spill_light)})
    m.part('glow').around(rays)

    m.part('window').around(lambda p: [p.box((x, 3, 1), (x + SHIELD - SLIT, 13, 1), None, north=glass(rim=False), solid=False) for x in (SLIT, 16 - SHIELD)])
    m.part('alarm').around(lambda p: p.decal(top, 'north', None, None, 4, 1, glow('red'), lift=0.05))
    m.part('needle').box((7.75, 8.1, 0.05), (8.25, 11.1, 0.15), plain('needle', RED[2]), ao=False)
    m.part('heat').around(lambda p: p.box((SHIELD, 3, 0.21), (16 - SHIELD, 13, 0.21), None, north=hot_metal(), solid=False, ao=False))

    def lit(i):
        """The item shows a running core. At its angle the walls of the slits are what catches the eye."""
        def slits(p):
            for x in (SLIT, 16 - SHIELD):
                p.box((x, 3, 0.9), (x + SHIELD - SLIT, 13, 0.9), None, north=glow('blue', 'plasma', 1), solid=False, ao=False)
            for x, face in ((SHIELD - 0.02, 'west'), (16 - SHIELD + 0.02, 'east'), (SLIT + 0.02, 'east'), (16 - SLIT - 0.02, 'west')):
                p.box((x, 3, 0.05), (x, 13, 0.9), None, solid=False, ao=False, **{face: glow('blue', 'plasma')})
        i.around(slits)
        i.around(lambda p: p.box((7.5, 8, -0.1), (8.5, 10.8, 0.05), plain('needle', RED[2]), ao=False), 2, start=1)
        i.disc(8, 12, glow('blue', 'core'))

    m.item('block', *(('rod_uranium', (x, 0, z)) for x in (0, 10) for z in (0, 10)), extra=lit)
    m.state()
    m.save()
    g.drop_self('fission_core')
    g.name('block', 'fission_core', 'Fission Core')
