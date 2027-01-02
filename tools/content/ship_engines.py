"""Engines and balloon gas for ships. The blocks only exist together with Sable or Create Aeronautics."""
import math

from art.core import Canvas, mix
from art.materials import *
from art.model import Machine, Ref
from gen import ids

from .fission_core import trefoil

FRAMES = 12
FIRE = ('#1a2f8c', '#4f7cf0', '#f0e2c0', '#ffb04a', '#e0561c', '#7a1c08')
PLASMA = ('#3c48c0', '#8fa4ff', '#e0e6ff', '#9a8cf0', '#4b3aa8', '#1c1450')


def jet(shades):
    """Frames for additive drawing, black is invisible. The bottom row sits in the nozzle."""
    frames = []
    for t in range(FRAMES):
        c = Canvas(16, 16, '#000000')
        for x in range(16):
            wave = lambda k, m, p: math.sin(math.tau * (k * x / 16 + m * t / FRAMES + p))
            length = 12 + 1.6 * wave(3, 2, 0) + 1.3 * wave(5, -1, 0.3)
            for y in range(16):
                f = (y + 0.5) / length
                if f < 1:
                    at = f * (len(shades) - 1)
                    i = int(at)
                    tone = mix(shades[i], shades[min(i + 1, len(shades) - 1)], round((at - i) * 2) / 2)
                    c.set(x, 15 - y, mix('#000000', tone, min(1, 1.15 - 0.9 * f)))
        frames.append(c)
    return frames


def flame(m, texture, sizes):
    """Square shells from the mouth of the nozzle, y goes away from the engine."""
    part = m.part('flame')
    ref = lambda w: Ref(texture, [8 - w / 2, 0, 8 + w / 2, 16])
    for w, start, end in sizes:
        r = w / 2
        for side, a, b in (('north', (8 - r, start, 8 - r), (8 + r, end, 8 - r)), ('south', (8 - r, start, 8 + r), (8 + r, end, 8 + r)),
                           ('west', (8 - r, start, 8 - r), (8 - r, end, 8 + r)), ('east', (8 + r, start, 8 - r), (8 + r, end, 8 + r))):
            back = {'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west'}[side]
            part.box(a, b, None, solid=False, ao=False, **{side: ref(w), back: ref(w)})


def bell(b, material, widths, z0, step):
    """Nozzle that gets wider toward the front, in rings."""
    for i, w in enumerate(widths):
        b.ring(w, 1.2, z0 + i * -step - step, z0 - i * step, material, 'z', inner=graphite.dark(-2))


def states(g, m, id):
    turns = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}
    g.blockstate(id, {'facing=' + f: dict(model=m.model_id('block'), **t) for f, t in turns.items()})
    g.drop_self(id)


def rocket(g):
    g.animated('block/rocket_flame', jet(FIRE), 1, True)
    m = Machine(g, 'rocket_engine')
    b = m.part('block')
    back = b.box((1, 1, 13), (15, 15, 16), dark_steel + rivets(1, 3), south=dark_steel.panel(2) + pipe_end(None, None, 8, copper))
    b.octagon(11, 9, 13, steel.facet(1), 'z')
    for side in (-1, 1):
        x = 8 + side * 5.5
        b.octagon(3.6, 6.5, 13, copper.facet(1) if side < 0 else ceramic.facet(1), 'z', center=(x, 8))
        b.box((min(x, 8 + side * 3), 7.4, 7), (max(x, 8 + side * 3), 8.6, 8.2), brass)
    b.octagon(5.5, 7.5, 9, brass, 'z')
    bell(b, copper.facet(0), (7, 9, 11, 13), 8, 2)
    b.ring(14, 1, -0.2, 0.8, dark_steel, 'z', inner=graphite.dark(-2))
    b.disc(5, 7.4, graphite.dark(-3), 'z', side='north')
    for y in (3.2, 12.8):
        b.box((7.25, y - 0.75, 4), (8.75, y + 0.75, 13), steel.round('h'))
    flame(m, 'atomworks:block/rocket_flame', ((9, 14, 31), (5, 10, 28)))
    m.item('block')
    m.save()
    states(g, m, 'rocket_engine')


def nuclear(g):
    g.animated('block/nuclear_flame', jet(PLASMA), 1, True)
    m = Machine(g, 'nuclear_thermal_engine')
    b = m.part('block')
    b.box((0, 0, 13), (16, 16, 16), lead.plate() + rivets(1, 3), south=lead.panel(2))
    shield = b.box((2, 2, 10), (14, 14, 13), lead.plate())
    for side in ('up', 'down'):
        b.decal(shield, side, None, None, 4, 1, YELLOW_STRIPE)
    b.octagon(8, 8.5, 10, titanium.facet(1), 'z')
    b.ring(11, 1.5, 8.6, 9.8, brass, 'z', inner=brass.dark())
    bell(b, titanium.facet(0), (7, 9.5, 12, 14.5), 8.5, 2.1)
    for angle in (0, 45):
        for x, y in ((8, 14.2), (8, 1.8), (1.8, 8), (14.2, 8)):
            b.box((x - 0.5, y - 0.5, 1.5), (x + 0.5, y + 0.5, 10), copper.round('h'), rot=('z', angle, (8, 8, 5)) if angle else None, ao=False)
    b.ring(15.5, 1.2, 0, 1.5, dark_steel.plate(1), 'z', inner=graphite.dark(-2))
    b.disc(5, 8, graphite.dark(-3), 'z', side='north')
    flame(m, 'atomworks:block/nuclear_flame', ((10, 14, 31), (6, 9, 29)))
    m.item('block')
    m.save()
    states(g, m, 'nuclear_thermal_engine')


YELLOW_STRIPE = Paint('yellowstripe', lambda w, h, rnd, edges: Canvas(w, h, YELLOW[2]), ao=False)


def valve(g):
    m = Machine(g, 'lifting_gas_valve', particle=steel)
    b = m.part('block')
    base = b.box((1, 0, 1), (15, 2, 15), dark_steel + rivets(1, 3), down=dark_steel.panel(2) + pipe_end(None, None, 8, copper))
    b.box((2, 2, 2), (14, 8, 14), steel.panel(2), up=steel.plate(1))
    for side in ('west', 'east', 'north', 'south'):
        b.stub(side, 2 if side in ('west', 'north') else 14, center=(8, 5) if side in ('north', 'south') else (5, 8), length=1)
    b.octagon(8, 8, 10, brass)
    b.ring(6.5, 1.25, 10, 13, copper.facet(0), inner=copper.dark(-2))
    b.ring(8, 1.5, 12.6, 14, brass, inner=brass.dark(-2))
    b.disc(4, 10.2, void())
    b.box((11.2, 8, 7.25), (12.8, 11, 8.75), dark_steel)
    b.octagon(4, 11, 11.8, RED_WHEEL, center=(12, 8))
    m.item('block')
    m.save()
    g.blockstate('lifting_gas_valve', {'': {'model': m.model_id('block')}})
    g.drop_self('lifting_gas_valve')


RED_WHEEL = Paint('redwheel', lambda w, h, rnd, edges: Canvas(w, h, RED[2]).stamp(['3' * w], 0, 0, {'3': RED[3]}), ao=False)


TOOLTIPS = {
    'rocket_engine': {
        'summary': 'Burns _hydrogen_, _methane_ or _natural gas_ with _oxygen_ and pushes a ship of _Sable_. Liquid hydrogen and liquid oxygen last _four times_ as long.',
        'condition1': 'With redstone',
        'behaviour1': 'The stronger the _signal_, the stronger the thrust.',
    },
    'nuclear_thermal_engine': {
        'summary': 'Blows _hydrogen_ through a hot _Fission Core_ and pushes a ship of _Sable_. Needs no oxygen and very little hydrogen.',
        'condition1': 'With a hot Fission Core at its back',
        'behaviour1': 'Starts at _400 °C_ and has full power at _1000 °C_. It also _cools_ the core.',
        'condition2': 'With redstone',
        'behaviour2': 'The stronger the _signal_, the stronger the thrust.',
    },
    'lifting_gas_valve': {
        'summary': 'Fills a balloon of _Create Aeronautics_ above it with _helium_ or _hydrogen_. They lift more than hot air.',
        'condition1': 'With redstone',
        'behaviour1': 'The stronger the _signal_, the more gas goes into the balloon.',
    },
}


HEAVY = ('reactor_casing', 'reactor_controller', 'reactor_port', 'breeding_blanket', 'fission_core', 'lead_lined_casing', 'graphite_moderator', 'control_rod_drive')


def build(g):
    g.tag('block', 'heavy_on_ships', *HEAVY, *('?' + id for id in ('rocket_engine', 'nuclear_thermal_engine')))
    g.data('physics_block_properties/heavy', {'selector': '#atomworks:heavy_on_ships', 'priority': 1000, 'properties': {'sable:mass': 3.0}}, loader='neoforge')
    for id, name in ids.SHIP_MACHINES.items():
        g.name('block', id, name)
    for id, lines in TOOLTIPS.items():
        for key, text in lines.items():
            g.lang('block.atomworks.%s.tooltip.%s' % (id, key), text)
    g.needs = 'sable'
    rocket(g)
    nuclear(g)
    g.needs = 'aeronautics'
    valve(g)
    g.needs = None
